package com.yourname.contractspirit.util;

import com.yourname.contractspirit.ModConfigs;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Msg {
   private Msg() {
   }

   public static void action(Player player, String key, Object... args) {
      if (player != null && !player.level().isClientSide) {
         if ((Boolean)ModConfigs.DEBUG_MESSAGES.get()) {
            player.displayClientMessage(Component.translatable(key, args), true);
         }
      }
   }

   public static void important(Player player, String key, Object... args) {
      if (player != null && !player.level().isClientSide) {
         player.displayClientMessage(Component.translatable(key, args), true);
      }
   }

   public static void sync(Player player) {
      if (player instanceof ServerPlayer sp) {
         sp.containerMenu.broadcastChanges();
         sp.inventoryMenu.broadcastChanges();
      }

   }
}
