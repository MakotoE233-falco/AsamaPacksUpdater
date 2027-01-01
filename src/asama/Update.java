package asama;

import static asama.Catalog.*;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import java.time.*;
import com.google.gson.*;
import java.util.regex.*;

final class Update {
    static void validate(Path zip)throws Exception{
        try(ZipFile z=new ZipFile(zip.toFile())){
            ZipEntry meta=z.getEntry("pack.mcmeta");
            if(meta==null||meta.getSize()>1048576||z.size()>60000)throw new IOException("pack.mcmeta");
            try(InputStream in=z.getInputStream(meta)){
                String text=new String(in.readNBytes(1048577),java.nio.charset.StandardCharsets.UTF_8);
                if(!JsonParser.parseString(text.replaceFirst("^\uFEFF","")).getAsJsonObject().getAsJsonObject("pack").has("pack_format"))throw new IOException("pack_format");
            }
            long left=2L<<30;boolean assets=false;
            Set<String> paths=new HashSet<>();
            var entries=z.entries();
            while(entries.hasMoreElements()){
                ZipEntry e=entries.nextElement();
                String n=e.getName();
                if(!paths.add(n)||n.startsWith("/")||n.contains("\\")||n.contains(":")||("/"+n+"/").contains("/../")||e.getSize()<0||(left-=e.getSize())<0)throw new IOException("ZIP: "+n);
                if(e.isDirectory())continue;
                if(n.startsWith("assets/"))assets=true;
                CRC32 crc=new CRC32();
                try(var in=new CheckedInputStream(z.getInputStream(e),crc)){copy(in,OutputStream.nullOutputStream(),e.getSize());}
                if(crc.getValue()!=e.getCrc())throw new IOException("CRC: "+n);
            }
            if(!assets)throw new IOException("assets/");
        }
    }
    static void install(Pack p,Path dir,Fetcher transfer)throws Exception{
        if(p.size()>LIMIT||p.size()<1)throw new IOException("ZIP size");
        Path tmp=Files.createTempFile(dir,"asama-",".part");
        try{
            MessageDigest sha=MessageDigest.getInstance("SHA-256");
            try(OutputStream out=new DigestOutputStream(Files.newOutputStream(tmp),sha)){
                if(p.url()!=null)transfer.get(p.url(),out,p.size(),60);
                else try(InputStream in=Files.newInputStream(p.path())){copy(in,out,p.size());}
            }
            if(Files.size(tmp)!=p.size()||(p.hash()!=null&&!HexFormat.of().formatHex(sha.digest()).equals(p.hash())))throw new IOException("SHA-256 / size");
            validate(tmp);
            Files.move(tmp,dir.resolve(p.name()));
        }finally{Files.deleteIfExists(tmp);}
    }
    static final Pattern LINES=Pattern.compile("(?m)^(resourcePacks|incompatibleResourcePacks):([^\\r\\n]*)");
    static String patch(String old,Map<String,Pack> chosen)throws IOException{
        Matcher m=LINES.matcher(old);
        Set<String> fields=new HashSet<>();
        StringBuilder text=new StringBuilder();
        while(m.find()){
            String key=m.group(1);
            if(!fields.add(key))throw new IOException("Duplicate "+key);
            boolean enable=key.equals("resourcePacks");
            Set<String> pending=new LinkedHashSet<>(chosen.keySet());
            List<String> before=Arrays.asList(JSON.fromJson(m.group(2),String[].class));
            List<String> after=new ArrayList<>();
            for(String s:before){
                Pack b=s.startsWith("file/")?parse(s.substring(5)):null;
                if(b==null||!chosen.containsKey(b.id()))after.add(s);
                else if(enable && pending.remove(b.id()))after.add("file/"+chosen.get(b.id()).name());
            }
            if(enable)for(String id:pending)after.add("file/"+chosen.get(id).name());
            m.appendReplacement(text,Matcher.quoteReplacement(after.equals(before)?m.group():key+":"+JSON.toJson(after)));
        }
        m.appendTail(text);
        if(!fields.contains("resourcePacks"))throw new IOException("Missing resourcePacks");
        return text.toString();
    }
    static void log(Catalog c,String text){
        try{Files.writeString(c.home.resolve("update.log"),LocalDateTime.now()+"  "+text+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}
        catch(Exception e){System.err.println(e);}
    }
    static void run(Path dir)throws Exception{
        run(new Catalog(dir));
    }
    static void run(Catalog c)throws Exception{
        Path opt=c.game.resolve("options.txt");
        if(c.selected.isEmpty()||!Files.isRegularFile(opt,LinkOption.NOFOLLOW_LINKS))return;
        try(FileChannel channel=FileChannel.open(c.home.resolve("update.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
            var lock=channel.tryLock()){
            if(lock==null)return;
            Files.createDirectories(c.packs);
            c.load(false);
            if(!c.warning.isEmpty())log(c,c.warning);
            String old=Files.readString(opt);
            Map<String,Pack> chosen=new TreeMap<>();
            List<Path> retire=new ArrayList<>();
            for(String id:c.selected){
                Pack current=c.installed.get(id), next=c.available.get(id);
                if(next==null && current==null)continue;
                try{
                    if(current==null || next!=null&&compare(next.version(),current.version())>0){
                        install(next,c.packs,c.transfer);
                        log(c,"+ "+next.name()+"\n"+next.notes());
                    }else{
                        next=current;
                        if(c.allLocal.stream().anyMatch(p->p.id().equals(id)&&compare(p.version(),current.version())<0)
                           || !old.contains("\"file/"+next.name()+"\""))validate(next.path());
                    }
                    chosen.put(id,next);
                    for(Pack p:c.allLocal)if(p.id().equals(id)&&compare(p.version(),next.version())<0)retire.add(p.path());
                }catch(Exception e){log(c,id+" : "+e);}
            }
            if(chosen.isEmpty())return;
            String now=patch(old,chosen);
            if(old.equals(now)&&retire.isEmpty())return;
            if(!old.equals(Files.readString(opt)))throw new IOException("options.txt changed");
            Path archive=Files.createDirectories(c.home.resolve("backup").resolve(Long.toString(System.currentTimeMillis())));
            Files.copy(opt,archive.resolve("options.txt"));
            if(!old.equals(now))write(opt,now);
            for(Path path:retire){
                try{Files.move(path,archive.resolve(path.getFileName()));}
                catch(IOException e){log(c,e.toString());}
            }
            log(c,"options.txt -> "+archive+" / "+retire.size());
        }
    }
}
