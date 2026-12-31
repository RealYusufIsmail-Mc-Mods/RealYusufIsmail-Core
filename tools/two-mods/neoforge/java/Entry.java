package @mod@;

import io.github.realyusufismail.yusufcore.registry.NeoForgeRegistration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod(Common.MOD_ID)
public class Entry {
    public Entry(IEventBus modBus) {
        Common.init();
        NeoForgeRegistration.register(Common.MOD_ID, modBus);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> Common.report(ModList.get()
                .getMods().stream().filter(core -> core.getModId().equals("yusufcore"))
                .map(core -> core.getVersion().toString()).toList()));
    }
}
