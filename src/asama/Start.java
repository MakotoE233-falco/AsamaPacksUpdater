package asama;
import java.net.*;
import java.nio.file.*;
import javax.swing.*;
public final class Start {
    public static void main(String[] args){
        try{
            Path jar=Path.of(Start.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path game=args.length==0?jar.getParent().getParent():Path.of(args[0]);
            if(!Files.isDirectory(game.resolve("mods")))throw new Exception("请将 JAR 放进游戏实例的 mods 文件夹再打开。\nOpen this JAR inside mods.\nmods に入れてから開いてください。");
            for(Path dir=game;dir!=null;dir=dir.getParent()){
                Path gson=dir.resolve("libraries/com/google/code/gson/gson/2.10/gson-2.10.jar");
                if(!Files.isRegularFile(gson))continue;
                var loader=new URLClassLoader(new URL[]{jar.toUri().toURL(),gson.toUri().toURL()},ClassLoader.getPlatformClassLoader());
                Thread.currentThread().setContextClassLoader(loader);
                loader.loadClass("asama.Manager").getMethod("open",Path.class).invoke(null,game);
                return;
            }
            throw new Exception("找不到 Minecraft 的 Gson 2.10 库。\nMinecraft Gson 2.10 not found.\nGson 2.10 が見つかりません。");
        }catch(Exception e){JOptionPane.showMessageDialog(null,e.toString(),"Asama Packs",JOptionPane.ERROR_MESSAGE);}
    }
}
