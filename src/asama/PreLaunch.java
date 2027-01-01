package asama;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
public final class PreLaunch implements PreLaunchEntrypoint {
    public void onPreLaunch(){
        try{Update.run(FabricLoader.getInstance().getGameDir());}
        catch(Exception | LinkageError e){System.err.println("[Asama Packs] "+e);}
    }
}
