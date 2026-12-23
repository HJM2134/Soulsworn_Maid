package com.yourname.contractspirit.block;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
   public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "contract_spirit");
   public static final RegistryObject<MenuType<SpiritBookMenu>> SPIRIT_BOOK = REGISTRY.register("spirit_book", () -> IForgeMenuType.create(SpiritBookMenu::new));

   private ModMenus() {
   }
}
