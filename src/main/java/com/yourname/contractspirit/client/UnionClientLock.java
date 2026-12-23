package com.yourname.contractspirit.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class UnionClientLock {
   private static boolean locked;

   private UnionClientLock() {
   }

   public static void set(boolean value) {
      locked = value;
   }

   public static boolean isLocked() {
      return locked;
   }

   @SubscribeEvent
   public static void onScreenOpening(ScreenEvent.Opening event) {
      if (locked) {
         Screen var2 = event.getNewScreen();
         if (var2 instanceof AbstractContainerScreen) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen)var2;
            event.setCanceled(true);
         }
      }

   }

   @SubscribeEvent
   public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
      locked = false;
   }

   @SubscribeEvent
   public static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
      locked = false;
   }
}
