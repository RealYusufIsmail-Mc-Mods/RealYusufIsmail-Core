package @mod@;

import io.github.realyusufismail.yusufcore.registry.ForgeRegistration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Common.MOD_ID)
public class Entry {
    public Entry(FMLJavaModLoadingContext context) {
        Common.init();
        ForgeRegistration.register(Common.MOD_ID, context.getModEventBus());
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> Common.report(ModList.get()
                .getMods().stream().filter(core -> core.getModId().equals("yusufcore"))
                .map(core -> core.getVersion().toString()).toList()));
    }
}
