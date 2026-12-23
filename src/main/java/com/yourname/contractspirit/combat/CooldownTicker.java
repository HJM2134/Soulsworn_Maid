package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.maid.MaidEntityManager;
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
public final class CooldownTicker {
   private CooldownTicker() {
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END && !event.player.level().isClientSide) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            tickStack(player.getMainHandItem());
            tickStack(player.getOffhandItem());

            for(ItemStack stack : player.getInventory().items) {
               if (stack != player.getMainHandItem() && stack != player.getOffhandItem()) {
                  tickStack(stack);
               }
            }


            if (player.tickCount % 20 == 0) {
               MaidEntityManager.onPlayerTick(player);
            }

         }
      }
   }

   private static void tickStack(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null) {
            boolean changed = false;
            if (cw.getSummonCooldown() > 0) {
               cw.setSummonCooldown(cw.getSummonCooldown() - 1);
               changed = true;
            }

            if (cw.getGuardianCooldown() > 0) {
               cw.setGuardianCooldown(cw.getGuardianCooldown() - 1);
               changed = true;
            }

            if (changed && cw.getSummonCooldown() == 0 && cw.getGuardianCooldown() == 0) {
            }

         }
      }
   }
}
