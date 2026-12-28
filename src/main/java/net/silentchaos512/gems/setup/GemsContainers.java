package net.silentchaos512.gems.setup;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.ExtendedMenuSupplier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class GemsContainers {
    public static final DeferredRegister<MenuType<?>> CONTAINERS = Registration.create(Registries.MENU);

    private static <T extends AbstractContainerMenu> DeferredHolder<MenuType<?>, MenuType<T>> register(String name, ExtendedMenuSupplier<T> factory) {
        return CONTAINERS.register(name, () -> IMenuTypeExtension.create(factory));
    }
}
