package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.BladeArtsHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class ArtEvents {
   private ArtEvents() {
   }

   private static boolean handledByBlessing(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() > 0;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onIncomingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getEntity() != player) {
               if (!BladeArtsHandler.isInArt()) {
                  if (!(event.getAmount() <= 0.0F)) {
                     if (!handledByBlessing(player)) {
                        ItemStack stack = player.getMainHandItem();
                        if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                           Entity var5 = event.getSource().getEntity();
                           LivingEntity var10000;
                           if (var5 instanceof LivingEntity) {
                              LivingEntity le = (LivingEntity)var5;
                              var10000 = le;
                           } else {
                              var10000 = null;
                           }

                           LivingEntity attacker = var10000;
                           float after = BladeArtsHandler.onPlayerHurt(player, stack, attacker, event.getAmount());
                           event.setAmount(Math.max(0.0F, after));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onOutgoingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity var2 = event.getSource().getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getDirectEntity() == player) {
               if (event.getEntity() != player) {
                  if (!BladeArtsHandler.isInArt()) {
                     if (!(event.getAmount() <= 0.0F)) {
                        if (!handledByBlessing(player)) {
                           ItemStack stack = player.getMainHandItem();
                           if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                              BladeArtsHandler.onDealDamage(player, stack, event.getEntity(), event.getAmount());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClone(PlayerEvent.Clone event) {
      if (!event.getEntity().level().isClientSide) {
         Player var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer newPlayer = (ServerPlayer)var2;
            ArtEffects.copyState(newPlayer, event.getOriginal().getPersistentData());
            Player var3 = event.getEntity();
            if (var3 instanceof ServerPlayer) {
               ServerPlayer sp = (ServerPlayer)var3;
               ArtScheduler.clearFor(sp.getUUID());
            }

         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            ArtEffects.stashForDeath(player);
         }
      }
   }

   @SubscribeEvent
   public static void onHeal(LivingHealEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!(event.getAmount() <= 0.0F)) {
               double scale = ArtState.healScale(player);
               if (scale < 0.999999) {
                  event.setAmount((float)((double)event.getAmount() * scale));
               }

            }
         }
      }
   }
}
