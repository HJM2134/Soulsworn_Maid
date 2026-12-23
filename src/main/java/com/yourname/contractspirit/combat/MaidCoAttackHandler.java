package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class MaidCoAttackHandler {
   private MaidCoAttackHandler() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity direct = event.getSource().getDirectEntity();
         Entity causing = event.getSource().getEntity();
         if (causing instanceof Player) {
            Player player = (Player)causing;
            if (direct == player) {
               LivingEntity target = event.getEntity();
               ItemStack stack = player.getMainHandItem();
               if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                  IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
                  if (cw == null) {
                     return;
                  }

                  if (SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() >= 2 && cw.getSummonMode() == SummonMode.SHADOW_COATTACK) {
                     if (cw.isRealMaidOut()) {
                        return;
                     }

                     if (cw.getSummonCooldown() > 0) {
                        return;
                     }

                     cw.setSummonCooldown((Integer)ModConfigs.SUMMON_COOLDOWN_TICKS.get());
                     Level var8 = player.level();
                     if (var8 instanceof ServerLevel) {
                        ServerLevel sl = (ServerLevel)var8;
                        ServerPlayer var10001;
                        if (player instanceof ServerPlayer) {
                           ServerPlayer sp = (ServerPlayer)player;
                           var10001 = sp;
                        } else {
                           var10001 = null;
                        }

                        ShadowMaidService.spawn(sl, var10001, cw, target);
                     }

                     float extra = (float)((double)event.getAmount() * (Double)ModConfigs.SHADOW_DAMAGE_RATIO.get() + (double)(Integer)ModConfigs.SHADOW_DAMAGE_FLAT.get());
                     if (extra > 0.0F) {
                        event.setAmount(event.getAmount() + extra);
                     }

                     return;
                  }

                  return;
               }

               return;
            }
         }

      }
   }
}
