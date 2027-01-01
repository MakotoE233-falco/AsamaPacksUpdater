package asama;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static asama.Catalog.*;
import static asama.Publisher.*;

public final class UploadCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    interface Case {void run()throws Exception;}
    static void rejects(String key,Case action)throws Exception{
        try{action.run();throw new AssertionError(key);}
        catch(Problem p){if(!p.code.equals(key))throw p;}
    }
    static JsonObject obj(Object data){return JSON.toJsonTree(data).getAsJsonObject();}
    static class Fake implements Api {
        JsonObject draft;
        boolean corrupt,interrupt,noPush;
        int uploads,writes;
        public JsonElement request(String method,String endpoint,Object data)throws Exception{
            if(!method.equals("GET"))writes++;
            if(endpoint.equals("/user"))return obj(Map.of("login","Contributor"));
            if(endpoint.equals(PREFIX))return obj(Map.of("full_name",DEFAULT_REPO,"default_branch","main","private",false,"permissions",Map.of("push",!noPush)));
            if(endpoint.contains("?per_page")){
                JsonArray releases=new JsonArray();
                releases.add(obj(Map.of("tag_name","first","draft",false,"prerelease",false,
                    "assets",List.of(Map.of("name","MTR_Demo_v1.9.zip")))));
                if(draft!=null)releases.add(draft);
                return releases;
            }
            if(method.equals("GET")&&endpoint.equals(PREFIX+"/releases/10"))return draft;
            if(method.equals("POST")&&endpoint.equals(PREFIX+"/releases")){
                check(draft==null);
                draft=obj(data);
                draft.addProperty("id",10);
                draft.add("author",obj(Map.of("login","Contributor")));
                draft.add("assets",new JsonArray());
                check(draft.get("draft").getAsBoolean());
                return draft;
            }
            if(method.equals("POST")&&endpoint.equals(PREFIX+"/releases/10/assets?name=MTR_Demo_v1.10.zip")){
                uploads++;
                Path file=(Path)data;
                var sha=java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
                var a=obj(Map.of("digest",corrupt?"wrong":"sha256:"+HexFormat.of().formatHex(sha),
                    "state","uploaded","name","MTR_Demo_v1.10.zip","size",Files.size(file)));
                draft.getAsJsonArray("assets").add(a);
                if(interrupt)throw new IOException("test interruption");
                return a;
            }
            if(method.equals("PATCH")&&endpoint.equals(PREFIX+"/releases/10")){
                check(!obj(data).get("draft").getAsBoolean() && !corrupt);
                draft.addProperty("draft",false);
                return draft;
            }
            throw new AssertionError(endpoint);
        }
    }
    public static void main(String[] args)throws Exception{
        Path root=Files.createDirectories(Path.of(args[0]));
        check(identify("[JRT]Friend_train_v2.1.0.zip").file().equals("JRT_Friend_train_v2.1.0.zip"));
        rejects("name",()->identify("test.zip"));
        rejects("name",()->identify("MTR_A_v1.0 (1).zip"));
        Path src=Check.sample(root,"[MTR]Demo_v1.10.zip");
        Path bad=root.resolve("MTR_Test_v1.0.zip");
        Files.writeString(bad,"not a zip");
        rejects("zip",()->snapshot(bad,"demo",""));
        rejects("text",()->snapshot(src,"demo","C:/Users/Example/private"));
        Path temp;
        try(Item item=snapshot(src,"列车 v1.10","更新：车门\n改善照明")){
            temp=item.path();
            Fake fake=new Fake();
            Plan plan=inspect(fake,item);
            check(plan.previous().equals("1.9")&&fake.writes==0);
            fake.noPush=true;
            rejects("access",()->inspect(fake,item));
            fake.noPush=false;
            try(Item old=snapshot(Check.sample(root,"MTR_Demo_v1.8.zip"),"older","")){
                rejects("version",()->inspect(fake,old));
            }
            String result=publish(fake,plan,item,phase->{});
            check(result.endsWith("mtr_demo-v1.10") && fake.uploads==1 && fake.writes==3);
            rejects("conflict",()->inspect(fake,item));
            Fake failed=new Fake();
            failed.corrupt=true;
            rejects("digest",()->publish(failed,inspect(failed,item),item,p->{}));
            check(failed.draft.get("draft").getAsBoolean());
            Fake retry=new Fake();
            retry.interrupt=true;
            try{publish(retry,inspect(retry,item),item,p->{});throw new AssertionError();}
            catch(IOException ex){check(ex.getMessage().equals("test interruption"));}
            retry.draft.getAsJsonObject("author").addProperty("login","another");
            rejects("draft",()->inspect(retry,item));
            retry.draft.getAsJsonObject("author").addProperty("login","Contributor");
            publish(retry,inspect(retry,item),item,p->{});
            check(retry.uploads==1);
            if(args.length>1&&args[1].equals("--read-only")){
                var gh=new GitHub(gitToken());
                var live=inspect(gh,item);
                check(live.login().equalsIgnoreCase("MakotoE233-falco"));
                System.out.println("PASS: real authenticated GET only, collaborator access and releases");
            }
        }
        check(!Files.exists(temp));
        System.out.println("PASS: naming, validation, preview, permissions, version, publish, digest, draft owner, resume, temp cleanup");
    }
}
