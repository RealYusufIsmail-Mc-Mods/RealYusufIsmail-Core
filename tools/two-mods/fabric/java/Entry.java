package @mod@;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public class Entry implements ModInitializer {
    @Override
    public void onInitialize() {
        Common.init();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> Common.report(FabricLoader.getInstance()
                .getAllMods().stream().map(ModContainer::getMetadata).filter(core -> core.getId().equals("yusufcore"))
                .map(core -> core.getVersion().getFriendlyString()).toList()));
    }
}
