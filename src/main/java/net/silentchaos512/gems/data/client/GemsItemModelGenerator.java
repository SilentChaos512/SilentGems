package net.silentchaos512.gems.data.client;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.silentchaos512.gems.SilentGems;
import net.silentchaos512.gems.setup.GemsItems;
import net.silentchaos512.gems.setup.Gems;

import java.util.function.BiConsumer;

public class GemsItemModelGenerator extends ItemModelGenerators {
    public GemsItemModelGenerator(ItemModelOutput itemModelOutput, BiConsumer<Identifier, ModelInstance> modelOutput) {
        super(itemModelOutput, modelOutput);
    }

    @Override
    public void run() {
        for (DeferredItem<? extends Item> item : GemsItems.getSimpleModelItems()) {
            generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        }

        for (Gems gem : Gems.values()) {
            generateFlatItem(gem.getItem(), ModelTemplates.FLAT_ITEM);
        }

        // All charms share one model. Only the tint of the gem layer changes.
        Identifier charmModel = generateLayeredItem(
                SilentGems.getId("item/return_home_charm"),
                new Material(SilentGems.getId("item/return_home_gem")),
                new Material(SilentGems.getId("item/return_home_base"))
        );
        for (Gems gem : Gems.values()) {
            this.itemModelOutput.accept(
                    gem.getReturnHomeCharm(),
                    ItemModelUtils.tintedModel(charmModel, ItemModelUtils.constantTint(0xFF000000 | gem.getColor()), BLANK_LAYER)
            );
        }
    }
}
