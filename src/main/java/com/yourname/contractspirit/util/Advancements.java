package com.yourname.contractspirit.util;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;

public final class Advancements {
   public static final String CMD_DRAW = "command_draw";
   public static final String CMD_STRIKE = "command_strike";
   public static final String CMD_CHAIN = "command_chain";
   public static final String CMD_STEP = "command_step";
   public static final String CMD_ART = "command_art";
   public static final String CMD_FLOW = "command_flow";
   public static final String BOND_BLADE = "bond_blade";

   private Advancements() {
   }

   public static void award(ServerPlayer player, String id) {
      if (player != null) {
         MinecraftServer server = player.getServer();
         if (server != null) {
            ServerAdvancementManager manager = server.getAdvancements();
            Advancement advancement = manager.getAdvancement(ResourceLocation.fromNamespaceAndPath("contract_spirit", id));
            if (advancement != null) {
               player.getAdvancements().award(advancement, "unlocked");
            }

         }
      }
   }

   public static boolean has(ServerPlayer player, String id) {
      if (player == null) {
         return false;
      } else {
         MinecraftServer server = player.getServer();
         if (server == null) {
            return false;
         } else {
            Advancement advancement = server.getAdvancements().getAdvancement(ResourceLocation.fromNamespaceAndPath("contract_spirit", id));
            return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
         }
      }
   }
}
