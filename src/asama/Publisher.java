package asama;

import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.zip.*;
import static asama.Catalog.*;

/** Called only from the standalone manager. No authentication from the Fabric entrypoint. */
final class Publisher {
    enum Phase { CHECK, ACCOUNT, DRAFT, TRANSFER, VERIFY, PUBLIC }
    static final String PREFIX="/repos/"+DEFAULT_REPO;
    static final String PAGE="https://github.com/"+DEFAULT_REPO+"/releases/tag/";
    static final Pattern SAFE=Pattern.compile("(?i)(?:\\[(?:mtr|jrt)]|(?:mtr|jrt)[_-])[a-z0-9][a-z0-9_-]*?[_-]v?\\d{1,8}(?:\\.\\d{1,8}){1,3}\\.zip");
    static final Pattern PRIVATE=Pattern.compile("(?i)(?:github_pat_|gh[pousr]_[a-z0-9]{12}|authorization:|[a-z]:[\\\\/](?!/)|/users/|/home/)");
    static final class Problem extends IOException {
        final String code;
        Problem(String code){super(code);this.code=code;}
    }
    static void need(boolean yes,String key)throws Problem{if(!yes)throw new Problem(key);}
    record Identity(String key,String version,String file,String tag){}
    static Identity identify(String name)throws Problem{
        Pack pack=parse(name);
        need(pack!=null && SAFE.matcher(name).matches(),"name");
        String family=name.substring(name.startsWith("[")?5:4)
                .replaceFirst("(?i)[_-]v?[0-9.]+\\.zip$","");
        String file=pack.id().substring(0,3).toUpperCase(Locale.ROOT)+"_"+family+"_v"+pack.version()+".zip";
        need(file.length()<=180 && parse(file)!=null && parse(file).id().equals(pack.id()) &&
            !family.isBlank(),"name");
        return new Identity(pack.id(),pack.version(),file,pack.id()+"-v"+pack.version());
    }
    record Item(Identity id,Path path,long size,String sha,String title,String notes) implements AutoCloseable {
        public void close()throws IOException{Files.deleteIfExists(path);}
    }
    static Item snapshot(Path src,String title,String notes)throws Exception{
        Identity id=identify(src.getFileName().toString());
        title=title.strip();
        notes=notes.replace("\r\n","\n").strip();
        need(!title.isBlank() && title.length()<=120 && notes.length()<=10000 &&
             !PRIVATE.matcher(title+"\n"+notes).find(),"text");
        long size=Files.size(src);
        need(Files.isRegularFile(src) && size>0 && size<=LIMIT,"size");
        Path tmp=Files.createTempFile("asama-upload-", ".zip");
        try{
            var digest=MessageDigest.getInstance("SHA-256");
            try(var in=Files.newInputStream(src);
                var out=new DigestOutputStream(Files.newOutputStream(tmp),digest)){
                copy(in,out,size);
            }
            need(Files.size(tmp)==size,"size");
            Update.validate(tmp);
            try(var zip=new ZipFile(tmp.toFile())){
                var names=zip.stream().map(ZipEntry::getName);
                need(names.noneMatch(n->n.matches("(?i).*(?:\\.(exe|jar|bat|cmd|ps1|lnk|py|class|private|pem|key)|\\.env|\\.git/.*)$")),"unsafe");
            }
            return new Item(id,tmp,size,"sha256:"+HexFormat.of().formatHex(digest.digest()),title,notes);
        }catch(Exception e){
            Files.deleteIfExists(tmp);
            if(e instanceof Problem)throw e;
            throw new Problem("zip");
        }
    }

    interface Api {
        JsonElement request(String method,String path,Object payload)throws Exception;
        default JsonObject get(String path)throws Exception{return request("GET",path,null).getAsJsonObject();}
    }

    // Invoke only an installed Git executable from an absolute PATH directory.
    // No shell, no repository-local hooks, no interactive login and no credential persistence here.
    static String gitToken()throws Exception{
        String exe=File.separatorChar=='\\'?"git.exe":"git";
        Path binary=null;
        for(String entry:Objects.toString(System.getenv("PATH"),"").split(Pattern.quote(File.pathSeparator))){
            if(entry.isBlank())continue;
            try{
                Path p=Path.of(entry.replace("\"","")).resolve(exe);
                if(p.isAbsolute() && Files.isRegularFile(p) && Files.isExecutable(p)){binary=p;break;}
            }catch(InvalidPathException ignored){}
        }
        need(binary!=null,"git");
        ProcessBuilder pb=new ProcessBuilder(binary.toString(),"credential","fill");
        pb.directory(Path.of(System.getProperty("user.home")).toFile());
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);
        pb.environment().put("GIT_TERMINAL_PROMPT","0");
        pb.environment().put("GCM_INTERACTIVE","never");
        pb.environment().remove("GIT_ASKPASS");
        pb.environment().remove("SSH_ASKPASS");
        Process p=pb.start();
        try{
            try(var out=p.getOutputStream()){
                out.write(("protocol=https\nhost=github.com\npath="+DEFAULT_REPO+".git\n\n").getBytes(StandardCharsets.UTF_8));
            }
            need(p.waitFor(20,TimeUnit.SECONDS) && p.exitValue()==0,"git");
            try(var input=p.inputReader(StandardCharsets.UTF_8)){
                for(String line;(line=input.readLine())!=null;){
                    if(line.startsWith("password="))return line.substring(9);
                }
            }
            throw new Problem("git");
        }finally{if(p.isAlive())p.destroyForcibly();}
    }

    static final class GitHub implements Api {
        private final String token;
        private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12))
            .followRedirects(HttpClient.Redirect.NEVER).build();
        GitHub(String token)throws Problem{
            need(token.matches("[A-Za-z0-9_.-]{12,500}"),"auth");
            this.token=token;
        }
        public JsonElement request(String method,String path,Object payload)throws Exception{
            boolean upload=payload instanceof Path;
            String host=upload?"https://uploads.github.com":"https://api.github.com";
            URI uri=URI.create(host+path);
            var body=upload?HttpRequest.BodyPublishers.ofFile((Path)payload):
                payload==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(JSON.toJson(payload));
            var request=HttpRequest.newBuilder(uri).method(method,body)
                .timeout(Duration.ofSeconds(upload?900:45))
                .header("Authorization","Bearer "+token)
                .header("User-Agent","AsamaPacks/1.2.0")
                .header("Accept","application/vnd.github+json")
                .header("Content-Type",upload?"application/zip":"application/json").build();
            var res=http.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code=res.statusCode();
            if(code==401)throw new Problem("auth");
            if(code==403 || code==404)throw new Problem("access");
            if(code==422||code==409)throw new Problem("conflict");
            if(code<200 || code>=300)throw new Problem("HTTP "+code);
            return JsonParser.parseString(res.body());
        }
    }

    record Plan(String login,String previous,JsonObject draft,String branch){}
    static Plan inspect(Api api,Item item)throws Exception{
        String login=str(api.get("/user"),"login");
        JsonObject info=api.get(PREFIX);
        need(!login.isBlank() && DEFAULT_REPO.equalsIgnoreCase(str(info,"full_name")) &&
            !info.get("private").getAsBoolean() && info.has("permissions") &&
            info.getAsJsonObject("permissions").get("push").getAsBoolean(),"access");
        String latest=null;
        JsonObject draft=null;
        for(int page=1;page<=100;page++){
            JsonArray batch=api.request("GET",PREFIX+"/releases?per_page=100&page="+page,null).getAsJsonArray();
            for(JsonElement el:batch){
                JsonObject r=el.getAsJsonObject();
                if(item.id.tag.equals(str(r,"tag_name"))){
                    need(r.get("draft").getAsBoolean() && draft==null,"conflict");
                    validateDraft(r,login,item);
                    draft=r;
                }
                if(r.get("draft").getAsBoolean() || r.get("prerelease").getAsBoolean())continue;
                for(var asset:r.getAsJsonArray("assets")){
                    Pack old=parse(str(asset.getAsJsonObject(),"name"));
                    if(old==null || !old.id().equals(item.id.key))continue;
                    if(latest==null || compare(old.version(),latest)>0)latest=old.version();
                }
            }
            if(batch.size()<100)break;
            need(page<100,"limit");
        }
        if(latest!=null)need(compare(item.id.version,latest)>0,"version");
        return new Plan(login,latest,draft,str(info,"default_branch"));
    }
    static void validateDraft(JsonObject r,String login,Item item)throws Problem{
        need(r.get("draft").getAsBoolean() && !r.get("prerelease").getAsBoolean() &&
             login.equals(str(r.getAsJsonObject("author"),"login")) && item.id.tag.equals(str(r,"tag_name")) &&
             item.title.equals(str(r,"name")) && item.notes.equals(str(r,"body").replace("\r\n","\n")),"draft");
        if(!r.getAsJsonArray("assets").isEmpty())verify(r,item);
    }
    static void verify(JsonObject r,Item item)throws Problem{
        JsonArray assets=r.getAsJsonArray("assets");
        need(assets.size()==1,"digest");
        var a=assets.get(0).getAsJsonObject();
        need(str(a,"name").equals(item.id.file) && str(a,"state").equals("uploaded") &&
            a.get("size").getAsLong()==item.size && str(a,"digest").equals(item.sha),"digest");
    }

    static String publish(Api api,Plan plan,Item item,Consumer<Phase> progress)throws Exception{
        progress.accept(Phase.DRAFT);
        JsonObject r=plan.draft;
        if(r==null){
            r=api.request("POST",PREFIX+"/releases",Map.of("tag_name",item.id.tag,
                "target_commitish",plan.branch,"name",item.title,"body",item.notes,
                "draft",true,"prerelease",false)).getAsJsonObject();
        }
        validateDraft(r,plan.login,item);
        long id=r.get("id").getAsLong();
        String endpoint=PREFIX+"/releases/"+id;
        if(r.getAsJsonArray("assets").isEmpty()){
            progress.accept(Phase.TRANSFER);
            api.request("POST",endpoint+"/assets?name="+item.id.file,item.path);
        }
        progress.accept(Phase.VERIFY);
        r=api.get(endpoint);
        validateDraft(r,plan.login,item);
        verify(r,item);
        Plan now=inspect(api,item);
        need(plan.login.equals(now.login) && Objects.equals(plan.previous,now.previous) &&
            now.draft!=null && now.draft.get("id").getAsLong()==id,"conflict");
        progress.accept(Phase.PUBLIC);
        api.request("PATCH",endpoint,Map.of("draft",false,"prerelease",false,"make_latest","true"));
        JsonObject result=api.get(endpoint);
        verify(result,item);
        need(!result.get("draft").getAsBoolean() && !result.get("prerelease").getAsBoolean() &&
             item.id.tag.equals(str(result,"tag_name")) && item.title.equals(str(result,"name")) &&
             item.notes.equals(str(result,"body").replace("\r\n","\n")),"verify");
        return PAGE+item.id.tag;
    }
}
