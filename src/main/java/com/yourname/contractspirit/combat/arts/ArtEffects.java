package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ArtEffects {
   private ArtEffects() {
   }

   public static boolean keepBladeActive(ItemStack stack, String form) {
      if ("supreme".equals(form)) {
         return true;
      } else {
         return "loyalty".equals(form) ? ArtSystem.active(stack, "sb.dedicated.loyalty") : false;
      }
   }

   public static boolean stashForDeath(ServerPlayer p) {
      CompoundTag data = p.getPersistentData();
      if (data.contains("cti_art_stash", 10)) {
         return false;
      } else {
         ItemStack main = p.getMainHandItem();
         if (!main.isEmpty() && ItemCompat.isContractBlade(main)) {
            data.put("cti_art_stash", main.copy().save(new CompoundTag()));
            Inventory inv = p.getInventory();
            boolean removed = false;

            for(int i = 0; i < inv.items.size(); ++i) {
               if (inv.items.get(i) == main) {
                  inv.items.set(i, ItemStack.EMPTY);
                  removed = true;
                  break;
               }
            }

            if (!removed && p.getOffhandItem() == main) {
               p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public static void restoreStash(ServerPlayer p) {
      CompoundTag data = p.getPersistentData();
      if (data.contains("cti_art_stash", 10)) {
         ItemStack stack = ItemStack.of(data.getCompound("cti_art_stash"));
         data.remove("cti_art_stash");
         if (!stack.isEmpty()) {
            if (!p.getInventory().add(stack)) {
               p.drop(stack, false, true);
            }

            Msg.important(p, "art.msg.blade_kept", stack.getHoverName());
            Msg.sync(p);
         }
      }
   }

   public static void copyState(ServerPlayer newPlayer, CompoundTag oldData) {
      if (newPlayer != null && oldData != null) {
         CompoundTag data = newPlayer.getPersistentData();

         for(String k : oldData.getAllKeys()) {
            data.put(k, oldData.get(k).copy());
         }

         restoreStash(newPlayer);
      }
   }

   public static void raiseBarrier(ServerPlayer p, int blocks, int duration, double factor) {
      CompoundTag d = p.getPersistentData();
      long now = ArtState.now(p);
      d.putLong("cti_art_loy_until", now + (long)duration);
      d.putInt("cti_art_loy_blocks", blocks);
      d.putDouble("cti_art_loy_factor", factor);
      d.putLong("cti_art_loy_heal_until", now + (long)duration);
   }

   public static float frontBarrier(ServerPlayer p, ItemStack stack, LivingEntity attacker, float amount, long now) {
      CompoundTag d = p.getPersistentData();
      if (now >= d.getLong("cti_art_loy_until")) {
         return amount;
      } else {
         int blocks = d.getInt("cti_art_loy_blocks");
         if (blocks <= 0) {
            d.putLong("cti_art_loy_until", 0L);
            return amount;
         } else if (attacker != null && attacker != p) {
            Vec3 look = ArtFx.horizLook(p);
            Vec3 dir = attacker.position().subtract(p.position());
            Vec3 h = new Vec3(dir.x, (double)0.0F, dir.z);
            if (h.lengthSqr() > 0.01 && h.normalize().dot(look) < (double)0.0F) {
               return amount;
            } else {
               double factor = d.getDouble("cti_art_loy_factor");
               if (factor <= (double)0.0F) {
                  factor = 0.35;
               }

               float reduced = amount * (float)((double)1.0F - factor);
               d.putLong("cti_art_loy_last", now);
               --blocks;
               d.putInt("cti_art_loy_blocks", blocks);
               if (blocks <= 0) {
                  d.putLong("cti_art_loy_until", 0L);
                  ArtSe.onBarrierBreak(p, stack, now);
               }

               if (attacker.isAlive() && attacker.distanceToSqr(p) <= (double)16.0F) {
                  float reflect = Math.max(0.5F, amount * (float)(0.15 * (factor / 0.35)));
                  ArtCombat.begin();

                  try {
                     attacker.hurt(p.damageSources().thorns(p), reflect);
                  } finally {
                     ArtCombat.end();
                  }
               }

               ArtFx.arcFx(p, ParticleTypes.END_ROD, 2.2, (double)110.0F, 8, (double)1.0F);
               ArtFx.snd(p, SoundEvents.SHIELD_BLOCK, 0.8F, 1.0F);
               if (blocks <= 0) {
                  Msg.action(p, "art.msg.loyalty_barrier_break");
               }

               return reduced;
            }
         } else {
            return amount;
         }
      }
   }

   public static boolean domainActive(ServerPlayer p, long now) {
      return now < p.getPersistentData().getLong("cti_art_domain_until");
   }

   public static float domain(ServerPlayer p, ItemStack stack, float amount, long now) {
      CompoundTag d = p.getPersistentData();
      if (now >= d.getLong("cti_art_domain_until")) {
         return amount;
      } else {
         int soul = UnionHandler.proudSoul(stack);
         if (soul <= 0) {
            d.putLong("cti_art_domain_until", 0L);
            Msg.action(p, "art.msg.supreme_domain_end");
            return amount;
         } else {
            float prevented = amount * 0.5F;
            float reduced = amount - prevented;
            int drain = Math.min(soul, Math.max(1, (int)Math.ceil((double)prevented * (double)4.0F)));
            UnionHandler.takeProudSoul(stack, drain);
            ArtFx.ring(p, ParticleTypes.END_ROD, 2.4, 3, 0.2);
            return reduced;
         }
      }
   }

   public static void tick(ServerPlayer p) {
      CompoundTag d = p.getPersistentData();
      long now = ArtState.now(p);
      restoreStash(p);
      if (now < d.getLong("cti_art_loy_heal_until") && now % 20L == 0L) {
         ArtCombat.begin();

         try {
            if (p.getHealth() < p.getMaxHealth()) {
               p.heal(0.3F);
            }
         } finally {
            ArtCombat.end();
         }
      }

      ItemStack main = p.getMainHandItem();
      if (!main.isEmpty() && ItemCompat.isContractBlade(main) && "supreme".equals(ExtremeBladeHandler.formOf(main))) {
         long until = d.getLong("cti_art_domain_until");
         if (until > 0L && now >= until) {
            d.putLong("cti_art_domain_until", 0L);
            Msg.action(p, "art.msg.supreme_domain_end");
         }
      }

      if (now % 20L == 0L) {
         boolean atHome = ArtState.atHome(p);
         boolean was = d.getBoolean("cti_art_was_home");
         if (!atHome) {
            d.putByte("cti_art_was_home", (byte)0);
         } else if (!was && ArtState.safe(p, now)) {
            d.putByte("cti_art_was_home", (byte)1);
            if (now - d.getLong("cti_art_last_hurt") < 600L) {
               onSafeReturn(p, now);
            }
         }
      }

   }

   public static void onSafeReturn(ServerPlayer p, long now) {
      CompoundTag d = p.getPersistentData();
      d.putLong("cti_art_safe_until", now + 400L);
      ItemStack stack = p.getMainHandItem();
      if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         String form = ExtremeBladeHandler.formOf(stack);
         if ("yearning".equals(form)) {
            ArtState.recordMemoryIfAbsent(p, stack);
         }

         ArtCombat.begin();

         try {
            ArtSe.onSafeReturn(p, stack, form, now);
         } finally {
            ArtCombat.end();
         }

      }
   }

   public static int pushKillChain(ServerPlayer p, long now) {
      CompoundTag d = p.getPersistentData();
      int chain = now <= d.getLong("cti_art_kill_chain_until") ? d.getInt("cti_art_kill_chain") + 1 : 1;
      d.putInt("cti_art_kill_chain", chain);
      d.putLong("cti_art_kill_chain_until", now + 80L);
      return chain;
   }
}
