package net.silentchaos512.gems.data;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.blockstates.BlockModelDefinitionGenerator;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.silentchaos512.gems.SilentGems;
import net.silentchaos512.gems.data.client.GemsBlockModelGenerator;
import net.silentchaos512.gems.data.client.GemsItemModelGenerator;
import net.silentchaos512.gems.data.recipe.GemsRecipeProvider;
import net.silentchaos512.gems.data.tags.GemsBlockTagsProvider;
import net.silentchaos512.gems.data.tags.GemsDamageTypeTagsProvider;
import net.silentchaos512.gems.data.tags.GemsEntityTypeTagsProvider;
import net.silentchaos512.gems.data.tags.GemsItemTagsProvider;
import net.silentchaos512.lib.data.client.LibModelProvider;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@EventBusSubscriber()
public final class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.addProvider(GemsBlockTagsProvider::new);
        event.addProvider(GemsItemTagsProvider::new);
        event.addProvider(GemsEntityTypeTagsProvider::new);
        event.addProvider(GemsDamageTypeTagsProvider::new);
        // Recipes, loot tables, and worldgen are datapack registries, see gatherRegistryEntries

        boolean gearIsLoaded = ModList.get().isLoaded("silentgear");
        if (gearIsLoaded) {
            event.addProvider((output, registries) -> new GemsTraitsProvider(registries, output));
            event.addProvider((output, registries) -> new GemsMaterialsProvider(registries, output));
        }

        event.addProvider(output -> new LibModelProvider(output, SilentGems.MOD_ID) {
            @Override
            protected BlockModelGenerators createBlockModelGenerators(Consumer<BlockModelDefinitionGenerator> blockStateOutput, ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
                return new GemsBlockModelGenerator(blockStateOutput, itemModelOutput, modelOutput);
            }

            @Override
            protected ItemModelGenerators createItemModelGenerators(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
                return new GemsItemModelGenerator(itemModelOutput, modelOutput);
            }
        });
    }

    /**
     * Recipes and loot tables became reloadable datapack registries in 26.3, so they are generated from registry
     * bootstraps instead of standalone data providers, along with the worldgen registries.
     */
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.recipe(GemsRecipeProvider::new);
        GemsLootTableProvider.gather(event);
        WorldGenGenerator.gather(event);
    }
}
