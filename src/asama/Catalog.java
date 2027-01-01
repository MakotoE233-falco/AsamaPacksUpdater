package asama;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import static java.nio.file.StandardCopyOption.*;

final class Catalog {
    static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    static final Pattern NAME = Pattern.compile("(?i)^(\\[(?:MTR|JRT)]|(?:MTR|JRT)[_-])([^\\\\/:*?\"<>|\\p{Cntrl}]+?)[ _-]v?([0-9]{1,8}(?:\\.[0-9]{1,8}){1,3})\\.zip$");
    static final long LIMIT=512L<<20;
    static final String DEFAULT_REPO="MakotoE233-falco/Asama-Packs";
    @FunctionalInterface
    interface Fetcher {void get(String url,OutputStream out,long limit,int timeout)throws Exception;}
    final Fetcher transfer;
    final Path game, home, packs, settings;
    final Properties cfg=new Properties();
    final Map<String,Pack> available=new TreeMap<>(), installed=new TreeMap<>();
    final List<Pack> allLocal=new ArrayList<>();
    final Set<String> selected=new TreeSet<>();
    String warning="";
    Catalog(Path dir) throws IOException {this(dir,Catalog::fetch);}
    Catalog(Path dir,Fetcher transfer) throws IOException {
        this.transfer=transfer;
        cfg.setProperty("repo",DEFAULT_REPO);
        game=dir.toAbsolutePath().normalize();
        home=Files.createDirectories(game.resolve("asama-packs"));
        packs=game.resolve("resourcepacks");
        settings=home.resolve("settings.properties");
        if(Files.exists(settings)) try(Reader r=Files.newBufferedReader(settings)){cfg.load(r);}
        for(String k:cfg.stringPropertyNames()) if(k.startsWith("track.") && Boolean.parseBoolean(cfg.getProperty(k)))selected.add(k.substring(6));
    }
    static void write(Path file,String text)throws IOException{
        Path tmp=Files.createTempFile(file.getParent(),"write-",".tmp");
        try {Files.writeString(tmp,text);Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING);}
        finally {Files.deleteIfExists(tmp);}
    }
    void save() throws IOException{
        cfg.keySet().removeIf(k->k.toString().startsWith("track."));
        selected.forEach(k->cfg.setProperty("track."+k,"true"));
        StringWriter w=new StringWriter();cfg.store(w,"Asama Packs");
        write(settings,w.toString());
    }
    record Pack(String id,String version,String name,Path path,String url,String hash,long size,String notes) {}
    static Pack parse(String name){
        Matcher m=NAME.matcher(name);
        if(!m.matches()||name.length()>180)return null;
        String id=(m.group(1).replaceAll("[^A-Za-z]","")+"_"+m.group(2)).toLowerCase(Locale.ROOT);
        return new Pack(id,m.group(3),name,null,null,null,0,"");
    }
    static int compare(String a,String b){
        var x=a.split("\\.");var y=b.split("\\.");
        for(int i=0;i<4;i++){
            int n=Integer.compare(i<x.length?Integer.parseInt(x[i]):0,i<y.length?Integer.parseInt(y[i]):0);
            if(n!=0)return n;
        }
        return 0;
    }
    static void add(Map<String,Pack> map,Pack p){
        map.merge(p.id,p,(a,b)->compare(a.version,b.version)>=0?a:b);
    }
    void scan(Path dir,boolean local,boolean project)throws IOException{
        if(!Files.isDirectory(dir))return;
        try(Stream<Path> stream=Files.list(dir)){
            for(Path path:stream.sorted().toList()){
                String file=path.getFileName().toString();
                Pack b=parse(file);
                if(b==null||!Files.isRegularFile(path)||(Files.isSymbolicLink(path)&&!project))continue;
                Path note=dir.resolve(file.substring(0,file.length()-4)+".release.txt");
                String notes="";
                if(!local && Files.isRegularFile(note)&&!Files.isSymbolicLink(note)&&Files.size(note)<65536)
                    try{notes=Files.readString(note).strip();}catch(IOException ignored){}
                Pack p=new Pack(b.id,b.version,file,path,null,null,Files.size(path),notes);
                if(local){allLocal.add(p);add(installed,p);}else add(available,p);
            }
        }
    }
    void load(boolean fresh)throws IOException{
        scan(packs,true,false);
        String project=cfg.getProperty("projects","").strip();
        if(!project.isEmpty() && Files.isDirectory(Path.of(project))){
            try(var dirs=Files.newDirectoryStream(Path.of(project),"CHATGPT_*")){
                for(Path folder:dirs)scan(folder,false,true);
            }
        }
        scan(home.resolve("inbox"),false,false);
        String repo=normalize(cfg.getProperty("repo",""));
        if(repo.isEmpty())return;
        Path cache=home.resolve(repo.replace('/','@')+".json");
        try{
            if(fresh||!Files.exists(cache)||System.currentTimeMillis()-Files.getLastModifiedTime(cache).toMillis()>300000){
                JsonArray releases=new JsonArray();
                for(int page=1;page<=5;page++){
                    String url="https://api.github.com/repos/"+repo+"/releases?per_page=100&page="+page;
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    transfer.get(url,out,12L<<20,7);
                    JsonArray batch=JsonParser.parseString(out.toString(java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray();
                    releases.addAll(batch);
                    if(batch.size()<100)break;
                }
                write(cache,JSON.toJson(releases));
            }
            readReleases(repo,JsonParser.parseString(Files.readString(cache)).getAsJsonArray());
        }catch(Exception ex){warning=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();}
    }
    static String normalize(String raw){
        String s=raw.strip().replaceFirst("(?i)^https://github.com/","").replaceFirst("/(?:releases/?)?$","").replaceFirst("\\.git$","");
        if(!s.isEmpty()&&!s.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_-][A-Za-z0-9_.-]{0,99}"))throw new IllegalArgumentException("owner/repo");
        return s;
    }
    static String str(JsonObject obj,String k){return obj.has(k)&&obj.get(k).isJsonPrimitive()?obj.get(k).getAsString():"";}
    void readReleases(String repo,JsonArray releases){
        for(JsonElement e:releases){
            JsonObject r=e.getAsJsonObject();
            if(r.get("prerelease").getAsBoolean()||r.get("draft").getAsBoolean())continue;
            for(JsonElement obj:r.getAsJsonArray("assets")){
                JsonObject a=obj.getAsJsonObject();
                Pack b=parse(str(a,"name"));
                if(b==null||!str(a,"state").equals("uploaded"))continue;
                String digest=str(a,"digest"),url=str(a,"browser_download_url");
                long size=a.get("size").getAsLong();
                if(!digest.matches("sha256:[a-f0-9]{64}")||size<=0||size>LIMIT||
                    !url.toLowerCase(Locale.ROOT).startsWith("https://github.com/"+repo.toLowerCase(Locale.ROOT)+"/releases/download/"))continue;
                add(available,new Pack(b.id,b.version,b.name,null,url,digest.substring(7),size,str(r,"body")));
            }
        }
    }
    private static final class Network {
        static final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Asama timeout");t.setDaemon(true);return t;});
    }
    static void fetch(String url,OutputStream dest,long limit,int timeout)throws Exception{
        URI uri=URI.create(url);
        for(int i=0;i<5;i++){
            String host=uri.getHost();
            if(!"https".equals(uri.getScheme())||host==null||!(host.equals("github.com")||host.equals("api.github.com")||host.endsWith(".githubusercontent.com")))throw new IOException("HTTPS");
            HttpRequest request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(Math.min(timeout,12))).header("User-Agent","AsamaPacks/1.1.0").build();
            var response=Network.client.send(request,HttpResponse.BodyHandlers.ofInputStream());
            try(InputStream in=response.body()){
                if(response.statusCode()/100==3){
                    uri=uri.resolve(response.headers().firstValue("location").orElseThrow());continue;
                }
                if(response.statusCode()!=200)throw new IOException("GitHub HTTP "+response.statusCode());
                var alarm=Network.timer.schedule(()->{try{in.close();}catch(IOException ignored){}},timeout,TimeUnit.SECONDS);
                try{copy(in,dest,limit);} finally{alarm.cancel(false);}
                return;
            }
        }
        throw new IOException("Redirects");
    }
    static void copy(InputStream in,OutputStream out,long max)throws IOException{
        byte[] buf=new byte[65536];int n;
        while((n=in.read(buf))!=-1){
            if((max-=n)<0)throw new IOException("Size limit");
            out.write(buf,0,n);
        }
    }
}
