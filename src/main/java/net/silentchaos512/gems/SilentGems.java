package net.silentchaos512.gems;

import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.silentchaos512.gems.client.SilentGemsClient;
import net.silentchaos512.gems.gametest.GemsGameTests;
import net.silentchaos512.gems.setup.Registration;
import net.silentchaos512.gems.util.TextUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.Random;

@Mod(SilentGems.MOD_ID)
public class SilentGems {
    public static final String MOD_ID = "silentgems";

    public static final Random RANDOM = new Random();
    public static final RandomSource RANDOM_SOURCE = RandomSource.create();
    public static final Logger LOGGER = LogManager.getLogger("Silent's Gems");
    public static final TextUtil TEXT = new TextUtil(MOD_ID);

    public SilentGems(IEventBus modEventBus, ModContainer modContainer) {
        Registration.register(modEventBus);
        GemsGameTests.register(modEventBus);
        // COMMON was renamed to LOCAL in FML 12. Keep the old file name so existing configs are still read.
        modContainer.registerConfig(ModConfig.Type.LOCAL, GemsConfig.COMMON_SPEC, MOD_ID + "-common.toml");

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            new SilentGemsClient(modContainer);
        }
    }

    public static String getVersion() {
        Optional<? extends ModContainer> o = ModList.get().getModContainerById(MOD_ID);
        if (o.isPresent()) {
            return o.get().getModInfo().getVersion().toString();
        }
        return "0.0.0";
    }

    public static boolean isDevBuild() {
        return "NONE".equals(getVersion());
    }

    public static Identifier getId(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Nullable
    public static Identifier getIdWithDefaultNamespace(String name) {
        if (name.contains(":"))
            return Identifier.tryParse(name);
        return Identifier.tryParse(MOD_ID + ":" + name);
    }

    public static String shortenId(@Nullable Identifier id) {
        if (id == null)
            return "null";
        if (MOD_ID.equals(id.getNamespace()))
            return id.getPath();
        return id.toString();
    }
}
