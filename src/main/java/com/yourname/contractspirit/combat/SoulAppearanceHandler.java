package com.yourname.contractspirit.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SoulAppearanceHandler {
   private SoulAppearanceHandler() {
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            long g = player.level().getGameTime();
            if ((g + (long)player.getId()) % 20L == 0L) {
               refresh(player.getMainHandItem());
               refresh(player.getOffhandItem());

               for(ItemStack s : player.getInventory().items) {
                  refresh(s);
               }

            }
         }
      }
   }

   private static void refresh(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (SoulAppearance.hasSoulTexture(stack) || EmotionDynamics.isBlade(stack)) {
            try {
               SoulAppearance.refresh(stack);
            } catch (Throwable var2) {
            }

         }
      }
   }
}
