package com.yourname.contractspirit.client;

import com.yourname.contractspirit.block.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = EventBusSubscriber.Bus.MOD,
   value = Dist.CLIENT
)
public final class ClientScreens {
   private ClientScreens() {
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> MenuScreens.register(ModMenus.SPIRIT_BOOK.get(), SpiritBookScreen::new));
   }
}
