package asama;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import com.google.gson.*;
import static asama.Catalog.*;

public class Check {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static Path sample(Path dir,String name) throws Exception{
        Files.createDirectories(dir);Path p=dir.resolve(name);
        try(var z=new ZipOutputStream(Files.newOutputStream(p))){
            z.putNextEntry(new ZipEntry("pack.mcmeta"));z.write("{\"pack\":{\"pack_format\":15}}".getBytes());
            z.putNextEntry(new ZipEntry("assets/test/data.json"));z.write("{}".getBytes());
        }
        return p;
    }
    public static void main(String[] args)throws Exception{
        Path game=Path.of(args[0]);
        Catalog c=new Catalog(game);
        c.cfg.setProperty("repo","");
        Path inbox=c.home.resolve("inbox");
        Path old=sample(c.packs,"[MTR]Demo_v1.9.zip");
        Path other=sample(c.packs,"[MTR]Other_v1.0.zip");
        Path broken=sample(c.packs,"[MTR]Bad_v1.0.zip");
        sample(inbox,"MTR_Demo_v1.10.zip");
        sample(inbox,"[MTR]Other_v2.0.zip");
        Files.writeString(inbox.resolve("[MTR]Bad_v2.0.zip"),"broken");
        String before="view:1\r\nresourcePacks:[\"vanilla\",\"file/[MTR]Demo_v1.9.zip\",\"file/[MTR]Other_v1.0.zip\",\"file/[MTR]Bad_v1.0.zip\"]\r\nincompatibleResourcePacks:[\"file/[MTR]Demo_v1.9.zip\",\"file/test.zip\"]\r\n中文:保持";
        Path options=game.resolve("options.txt");
        Files.writeString(options,before);
        c.selected.addAll(List.of("mtr_demo","mtr_bad"));
        c.save();Update.run(game);
        check(!Files.exists(old)&&Files.exists(other)&&Files.exists(broken),"retire");
        check(Files.readString(options).equals(before.replace("\"file/[MTR]Demo_v1.9.zip\",\"file/test.zip\"","\"file/test.zip\"").replace("[MTR]Demo_v1.9","MTR_Demo_v1.10")),"options");
        var json=JsonParser.parseString("[{\"draft\":false,\"prerelease\":false,\"body\":\"notes\",\"assets\":[{\"name\":\"MTR_test_v2.1.zip\",\"size\":200,\"state\":\"uploaded\",\"browser_download_url\":\"https://github.com/a/b/releases/download/v/MTR_test_v2.1.zip\",\"digest\":\"sha256:"+"a".repeat(64)+"\"}]}]").getAsJsonArray();
        c.readReleases("a/b",json);
        check(c.available.get("mtr_test").notes().equals("notes"),"catalog");
        check(normalize("https://github.com/a/b/releases/").equals("a/b"),"URL");
        System.out.println("PASS: local updates, subscription filters, corrupt file, order, metadata");
        if(args.length>1&&args[1].equals("network")){
            var out=new ByteArrayOutputStream();
            fetch("https://api.github.com/repos/cli/cli/releases?per_page=1",out,4<<20,10);
            var a=JsonParser.parseString(out.toString("UTF-8")).getAsJsonArray().get(0).getAsJsonObject().getAsJsonArray("assets");
            for(var elem:a){
                var asset=elem.getAsJsonObject();
                if(str(asset,"name").endsWith("checksums.txt")){
                    out.reset();fetch(str(asset,"browser_download_url"),out,1048576,10);
                    var sha=java.security.MessageDigest.getInstance("SHA-256").digest(out.toByteArray());
                    check(str(asset,"digest").equals("sha256:"+HexFormat.of().formatHex(sha)),"digest");
                    System.out.println("PASS: GitHub API, release asset redirect, SHA-256");return;
                }
            }
            throw new Exception("no checksum file");
        }
    }
}
