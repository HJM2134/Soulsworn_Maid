package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.arts.ArtCombat;
import com.yourname.contractspirit.combat.arts.ArtDurability;
import com.yourname.contractspirit.combat.arts.ArtEffects;
import com.yourname.contractspirit.combat.arts.ArtSa;
import com.yourname.contractspirit.combat.arts.ArtSb;
import com.yourname.contractspirit.combat.arts.ArtScheduler;
import com.yourname.contractspirit.combat.arts.ArtSe;
import com.yourname.contractspirit.combat.arts.ArtState;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class BladeArtsHandler {
   private BladeArtsHandler() {
   }

   public static boolean isInArt() {
      return ArtCombat.isInArt();
   }

   public static void cast(ServerPlayer player) {
      if (player != null && !player.level().isClientSide) {
         ItemStack stack = player.getMainHandItem();
         if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
            String form = ExtremeBladeHandler.formOf(stack);
            if (!ArtState.artsAllowed(form, cw)) {
               Msg.action(player, "message.contract_spirit.art_no_spirit");
            } else {
               String id = ArtSa.pick(stack, form);
               if (id == null) {
                  Msg.action(player, "message.contract_spirit.art_locked");
               } else {
                  int cd = ArtSystem.cooldown(stack, id);
                  if (cd > 0) {
                     Msg.action(player, "message.contract_spirit.art_cooldown", (cd + 19) / 20);
                  } else {
                     int cost = ArtSa.cost(id);
                     if (UnionHandler.proudSoul(stack) < cost) {
                        Msg.action(player, "message.contract_spirit.art_no_soul", cost);
                     } else {
                        double pw = ArtSystem.power(stack, id) * (double)NamingSystem.saMult(stack);
                        ArtSa.cast(player, stack, cw, id, pw);

                     }
                  }
               }
            }
         } else {
            Msg.action(player, "message.contract_spirit.art_need_blade");
         }
      }
   }

   public static float onPlayerHurt(ServerPlayer player, ItemStack stack, LivingEntity attacker, float amount) {
      if (player != null && !(amount <= 0.0F) && !isInArt()) {
         if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            String form = ExtremeBladeHandler.formOf(stack);
            IContractWeapon cw = ArtState.weapon(stack);
            if (!ArtState.artsAllowed(form, cw)) {
               return amount;
            } else {
               long now = ArtState.now(player);
               ArtCombat.begin();

               float var10;
               try {
                  CompoundTag d = ArtState.data(player);
                  d.putLong("cti_art_combat_until", now + 100L);
                  d.putLong("cti_art_last_hurt", now);
                  d.putDouble("cti_art_dur_dmg", d.getDouble("cti_art_dur_dmg") + (double)amount);
                  if ("yearning".equals(form)) {
                     d.putLong("cti_art_year_hit_until", now + 100L);
                  }

                  if ("fear".equals(form)) {
                     d.putLong("cti_art_fear_window_until", now + 120L);
                  }

                  float after = ArtSb.reduceIncoming(player, stack, form, attacker, amount, now);
                  after = ArtSe.onHurt(player, stack, form, attacker, after, now);
                  if ("loyalty".equals(form)) {
                     after = ArtEffects.frontBarrier(player, stack, attacker, after, now);
                  }

                  if ("supreme".equals(form)) {
                     after = ArtEffects.domain(player, stack, after, now);
                  }

                  var10 = Math.max(0.0F, after);
               } finally {
                  ArtCombat.end();
               }

               return var10;
            }
         } else {
            return amount;
         }
      } else {
         return amount;
      }
   }

   public static void onDealDamage(ServerPlayer player, ItemStack stack, LivingEntity target, float dealt) {
      if (player != null && target != null && !(dealt <= 0.0F) && !isInArt()) {
         if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            String form = ExtremeBladeHandler.formOf(stack);
            IContractWeapon cw = ArtState.weapon(stack);
            if (ArtState.artsAllowed(form, cw)) {
               long now = ArtState.now(player);
               ArtCombat.begin();

               try {
                  ArtState.data(player).putLong("cti_art_combat_until", now + 100L);
                  ArtSb.onDealDamage(player, stack, form, target, dealt, now);
                  ArtSe.onDealDamage(player, stack, form, target, dealt, now);
               } finally {
                  ArtCombat.end();
               }

            }
         }
      }
   }

   public static void onKill(ServerPlayer player, ItemStack stack, LivingEntity killed) {
      if (player != null && killed != null && !isInArt()) {
         if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            String form = ExtremeBladeHandler.formOf(stack);
            IContractWeapon cw = ArtState.weapon(stack);
            if (ArtState.artsAllowed(form, cw)) {
               long now = ArtState.now(player);
               ArtCombat.begin();

               try {
                  ArtSb.onKill(player, stack, form, killed, now);
                  ArtSe.onKill(player, stack, form, killed, now);
                  ArtDurability.onKill(player, stack, form);
               } finally {
                  ArtCombat.end();
               }

            }
         }
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null && !player.level().isClientSide) {
         ArtScheduler.tick(player);
         ItemStack stack = player.getMainHandItem();
         if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            String form = ExtremeBladeHandler.formOf(stack);
            IContractWeapon cw = ArtState.weapon(stack);
            if (!ArtState.artsAllowed(form, cw)) {
               ArtEffects.tick(player);
            } else {
               long now = ArtState.now(player);
               ArtCombat.begin();

               try {
                  ArtState.recordMemoryIfAbsent(player, stack);
                  ArtState.recordTrail(player, stack, now);
                  ArtSb.tick(player, stack);
                  ArtSe.tickChecks(player, stack, form, now);
                  ArtEffects.tick(player);
               } finally {
                  ArtCombat.end();
               }

            }
         } else {
            ArtEffects.tick(player);
         }
      }
   }

   public static void clearPending() {
      ArtScheduler.clear();
      ArtCombat.reset();
   }

   public static int saCost(String id) {
      return ArtSa.cost(id);
   }

   public static int saCooldown(String id) {
      return ArtSa.cooldown(id);
   }

   public static UUID pendingOwner(int index) {
      return ArtScheduler.ownerAt(index);
   }
}
