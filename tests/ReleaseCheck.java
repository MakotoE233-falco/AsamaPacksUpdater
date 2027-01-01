package asama;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static asama.Catalog.*;
import static asama.Check.*;

public class ReleaseCheck {
    static String sha(Path path) throws Exception {
        var md=MessageDigest.getInstance("SHA-256");
        try(var in=new DigestInputStream(Files.newInputStream(path),md)){
            in.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(md.digest());
    }

    public static void main(String[] args) throws Exception {
        Path game=Path.of(args[0]);
        Catalog base=new Catalog(game);
        check(base.cfg.getProperty("repo").equals("MakotoE233-falco/Asama-Packs"),"default");
        check(base.selected.isEmpty(),"fresh profile");
        if(Arrays.asList(args).contains("--network")){
            base.load(true);
            check(base.warning.isEmpty(),"real GitHub: "+base.warning);
            System.out.println("PASS: "+DEFAULT_REPO+" API, visible packs: "+base.available.size());
        }
        String train="MTR_Tobu_50000_series_v1.7.0.zip";
        String bus="MTR_Toei_Bus_MP38FK_v1.0.1.zip";
        Path src=game.resolve("sample");
        if(args.length>1&&!args[1].startsWith("--"))src=Path.of(args[1]);
        else {sample(src,train);sample(src,bus);}
        String root="https://github.com/"+DEFAULT_REPO+"/releases/download/packs-001/";
        JsonArray assets=new JsonArray();
        Map<String,Path> files=new HashMap<>();
        for(String name:List.of(train,bus)){
            Path p=src.resolve(name);
            check(Files.isRegularFile(p),name);
            assets.add(JSON.toJsonTree(Map.of("browser_download_url",root+name,"name",name,
                "state","uploaded","size",Files.size(p),"digest","sha256:"+sha(p))));
            files.put(root+name,p);
        }
        var data=JSON.toJsonTree(List.of(Map.of("draft",false,"prerelease",false,
            "body","初回配信","assets",assets))).getAsJsonArray();
        Path options=game.resolve("options.txt");
        Path old=sample(base.packs,"[MTR]Tobu_50000_series_v1.6.2.zip");
        String original="resourcePacks:[\"vanilla\",\"file/"+old.getFileName()+"\",\"file/Other.zip\"]\n";
        Files.writeString(options,original);
        base.selected.add(parse(train).id());
        base.save();
        var gets=new ArrayList<String>();
        Fetcher mock=(url,out,max,timeout)->{
            if(url.equals("https://api.github.com/repos/"+DEFAULT_REPO+"/releases?per_page=100&page=1")){
                out.write(JSON.toJson(data).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }else{
                gets.add(url);
                try(var in=Files.newInputStream(files.get(url))){copy(in,out,max);}
            }
        };
        Catalog trial=new Catalog(game,mock);
        var first=data.get(0).getAsJsonObject().getAsJsonArray("assets").get(0).getAsJsonObject();
        String digest=str(first,"digest");
        first.addProperty("digest","sha256:"+"0".repeat(64));
        trial.load(true);
        Update.run(new Catalog(game,mock));
        check(gets.size()==1&&Files.exists(old)&&Files.readString(options).equals(original)
            &&!Files.exists(base.packs.resolve(train)),"checksum failure rollback");
        first.addProperty("digest",digest);
        new Catalog(game,mock).load(true);
        Update.run(new Catalog(game,mock));
        check(!Files.exists(old)&&sha(base.packs.resolve(train)).equals(digest.substring(7)),"upgrade");
        check(!Files.exists(base.packs.resolve(bus))&&gets.size()==2,"opt-in");
        check(Files.readString(options).equals(original.replace(old.getFileName().toString(),train)),"pack order");
        try(var dirs=Files.list(base.home.resolve("backup"))){
            Path backup=dirs.findFirst().orElseThrow();
            check(Files.exists(backup.resolve(old.getFileName()))&&Files.readString(backup.resolve("options.txt")).equals(original),"backup");
        }
        base.selected.add(parse(bus).id());
        base.save();
        Update.run(new Catalog(game,mock));
        Update.run(new Catalog(game,mock));
        check(sha(base.packs.resolve(bus)).equals(sha(src.resolve(bus)))&&gets.size()==3,"bus or repeated download");
        check(Files.readString(options).contains("file/"+bus)&&Files.readString(base.home.resolve("update.log")).contains("初回配信"),"activation or notes");
        System.out.println("PASS: simulated Releases, SHA failure, upgrade, archive, opt-in, activation, notes, no re-download");
    }
}
