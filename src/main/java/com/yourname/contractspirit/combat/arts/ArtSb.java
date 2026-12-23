package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class ArtSb {
   private ArtSb() {
   }

   private static boolean on(ItemStack stack, String form) {
      return ArtSystem.active(stack, "sb.dedicated." + form);
   }

   public static void tick(ServerPlayer p, ItemStack stack) {
      long now = ArtState.now(p);
      if (now % 20L == 0L) {
         if (ArtSystem.active(stack, ArtSystem.SB_GENERIC[0]) && now % 60L == 0L) {
            ArtFx.buff(p, MobEffects.ABSORPTION, 80, 0);
         }

         if (ArtSystem.active(stack, ArtSystem.SB_GENERIC[1]) && now % 60L == 0L) {
            ArtFx.heal(p, 0.25F);
         }

         if (ArtSystem.active(stack, ArtSystem.SB_GENERIC[2])) {
            ArtFx.buff(p, MobEffects.DIG_SPEED, 60, 0);
         }
      }

      String form = ExtremeBladeHandler.formOf(stack);
      if (!form.isEmpty()) {
         if (on(stack, form)) {
            tickDedicated(p, stack, form, now);
         }

         if ("gluttony".equals(form)) {
            feedCheck(p, stack);
         }

      }
   }

   private static void tickDedicated(ServerPlayer p, ItemStack stack, String form, long now) {
      CompoundTag d = ArtState.data(p);
      double r = ArtState.sbRatio(stack, form);
      boolean sec = now % 20L == 0L;
      switch (form) {
         case "love":
            if (sec && p.getHealth() < p.getMaxHealth()) {
               float missing = 1.0F - p.getHealth() / p.getMaxHealth();
               ArtCombat.begin();

               try {
                  p.heal(0.15F + 0.35F * missing);
               } finally {
                  ArtCombat.end();
               }
            }

            if (now % 60L == 0L && p.getFoodData().getFoodLevel() < 20) {
               ArtFx.feed(p, 1, 0.5F);
            }

            if (now % 100L == 0L && !p.getActiveEffects().isEmpty()) {
               p.getActiveEffects().removeIf((ex) -> ex.getEffect().isBeneficial() && ex.getDuration() < 200);
            }
            break;
         case "yearning":
            if (sec) {
               ArtState.recordMemoryIfAbsent(p, stack);
               if (ArtState.nearMemory(p, stack) || ArtState.nearTrail(p, stack)) {
                  ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 40, 0);
               }
            }

            if (now % 100L == 0L) {
               ArtState.recordTrail(p, stack, now);
            }
            break;
         case "fear":
            if (sec) {
               for(LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate((double)10.0F), (ex) -> ArtFx.validTarget(p, ex) && ArtFx.strong(ex))) {
                  ArtState.mark(e, "cti_art_fearmark_until", now + 60L);
               }
            }
            break;
         case "dread":
            if (now % 100L == 0L && p.getRandom().nextFloat() < 0.5F && ArtFx.nearbyEnemies(p, (double)10.0F) > 0) {
               Msg.action(p, "art.msg.dread_sense");
            }
            break;
         case "obsession":
            if (d.getInt("cti_art_soulguard") == 0 && now > d.getLong("cti_art_combat_until") + 100L) {
               d.putInt("cti_art_soulguard", 1);
               d.putLong("cti_art_soulguard_expire", now + 600L);
            }

            if (d.getInt("cti_art_soulguard") > 0 && now > d.getLong("cti_art_soulguard_expire")) {
               d.putInt("cti_art_soulguard", 0);
            }
            break;
         case "joy":
            if (sec && now < d.getLong("cti_art_safe_until")) {
               ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 50, 0);
            }
            break;
         case "mad":
            if (now % 60L == 0L && p.getRandom().nextFloat() < (0.06F + 0.12F * (float)r) * (float)EmotionDynamics.backlashMultiplier(stack)) {
               ArtFx.selfHurt(p, 1.0F);
               ArtFx.fx(p, ParticleTypes.WITCH, p.getX(), p.getY() + (double)1.0F, p.getZ(), 6, 0.4, (double)0.5F, 0.4, (double)0.0F);
            }
            break;
         case "supreme":
            if (sec && UnionHandler.proudSoul(stack) > 0) {
               ArtFx.ring(p, ParticleTypes.END_ROD, 1.2, 2, (double)1.0F);
            }
      }

   }

   private static void feedCheck(ServerPlayer p, ItemStack stack) {
      CompoundTag root = stack.getTag();
      if (root != null) {
         CompoundTag glut = root.getCompound("Gluttony");
         if (glut.contains("last_fed")) {
            long last = glut.getLong("last_fed");
            long seen = root.getLong("cti_art_fed_seen");
            if (last != seen) {
               root.putLong("cti_art_fed_seen", last);
               if (seen != 0L) {
                  ArtDurability.onFed(p, stack);
                  ArtFx.fx(p, ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 3, 0.3, 0.3, 0.3, (double)0.0F);
               }
            }

         }
      }
   }

   public static float reduceIncoming(ServerPlayer p, ItemStack stack, String form, LivingEntity attacker, float amount, long now) {
      if (!(amount <= 0.0F) && form != null && !form.isEmpty()) {
         boolean on = "supreme".equals(form) || on(stack, form);
         if (!on) {
            return amount;
         } else {
            double r = ArtState.sbRatio(stack, form);
            CompoundTag d = ArtState.data(p);
            switch (form) {
               case "loyalty":
                  amount *= (float)(0.94 - 0.06 * r);
                  break;
               case "supreme":
                  if (UnionHandler.proudSoul(stack) > 0) {
                     amount *= (float)(0.92 - 0.05 * r);
                  }
                  break;
               case "fear":
                  if (attacker != null && ArtState.marked(attacker, "cti_art_fearmark_until", now)) {
                     amount *= (float)(0.9 - 0.05 * r);
                  }
                  break;
               case "twin":
                  if (ArtState.hasSpare(stack)) {
                     amount *= 0.96F;
                  }
                  break;
               case "mad":
                  if (p.getRandom().nextFloat() < 0.1F) {
                     amount *= 1.15F;
                  }
                  break;
               case "obsession":
                  if (amount >= p.getHealth() && d.getInt("cti_art_soulguard") > 0 && now < d.getLong("cti_art_soulguard_expire")) {
                     d.putInt("cti_art_soulguard", 0);
                     amount = 0.0F;
                     ArtFx.fx(p, ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + (double)1.0F, p.getZ(), 18, 0.4, (double)0.5F, 0.4, 0.3);
                     ArtFx.snd(p, SoundEvents.TOTEM_USE, 0.8F, 1.3F);
                     Msg.action(p, "art.msg.obsession_guard");
                  }
                  break;
               case "slain":
                  if (p.getRandom().nextFloat() < 0.35F) {
                     ArtState.setHealScale(p, 0.85, 100);
                  }
            }

            return Math.max(0.0F, amount);
         }
      } else {
         return amount;
      }
   }

   public static void onDealDamage(ServerPlayer p, ItemStack stack, String form, LivingEntity target, float dealt, long now) {
      if (target != null && !(dealt <= 0.0F) && form != null && !form.isEmpty()) {
         if (on(stack, form)) {
            double atk = ArtFx.atk(p);
            double r = ArtState.sbRatio(stack, form);
            CompoundTag d = ArtState.data(p);
            switch (form) {
               case "love":
                  if (ArtState.marked(target, "cti_art_love_mark", now)) {
                     ArtFx.hurt(p, target, dealt * 0.06F);
                  }
                  break;
               case "twin":
                  if (ArtState.hasSpare(stack)) {
                     ArtFx.hurt(p, target, dealt * 0.08F);
                  }
                  break;
               case "gluttony":
                  int sat = GluttonyHandler.satietyLevel(stack);
                  if (sat >= 5) {
                     float splash = (float)(atk * 0.12 * ((double)sat / (double)10.0F));

                     for(LivingEntity e : ArtFx.around(p, target.position(), (double)2.5F)) {
                        if (e != target) {
                           ArtFx.hurt(p, e, splash);
                        }
                     }
                  }
                  break;
               case "mad":
                  if (p.getRandom().nextFloat() < 0.15F) {
                     ArtFx.hurt(p, target, dealt * 0.5F);
                  }

                  if (p.getRandom().nextFloat() < 0.2F) {
                     ArtFx.buffVisible(target, MobEffects.WITHER, 60, 0);
                  }

                  double charge = d.getDouble("cti_art_mad_charge") + (double)dealt;
                  double threshold = (double)60.0F - (double)25.0F * r;
                  if (charge >= threshold) {
                     d.putDouble("cti_art_mad_charge", (double)0.0F);
                     ArtSe.triggerMad(p, stack, now);
                  } else {
                     d.putDouble("cti_art_mad_charge", charge);
                  }
                  break;
               case "yearning":
                  if (ArtState.nearMemory(p, stack) || ArtState.nearTrail(p, stack)) {
                     ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 30, 0);
                  }
                  break;
               case "slain":
                  float tickDmg = (float)(atk * 0.4);

                  for(int i = 1; i <= 3; ++i) {
                     ArtScheduler.schedule(p, i * 20, (pl) -> {
                        if (target.isAlive()) {
                           ArtFx.magic(pl, target, tickDmg);
                        }

                     });
                  }

                  if (p.getRandom().nextFloat() < 0.5F) {
                     ArtState.setHealScale(p, 0.9, 60);
                  }
                  break;
               case "obsession":
                  float hpRatio = p.getHealth() / Math.max(1.0F, p.getMaxHealth());
                  if (hpRatio < 0.6F) {
                     double bonus = 0.1 * (0.6 - (double)hpRatio) / 0.6;
                     ArtFx.hurt(p, target, dealt * (float)bonus);
                     if (p.getRandom().nextFloat() < 0.1F + 0.25F * (0.6F - hpRatio)) {
                        ArtFx.hurt(p, target, dealt * 0.45F);
                        ArtFx.fx(p, ParticleTypes.CRIT, target.getX(), target.getY() + (double)1.0F, target.getZ(), 5, 0.3, 0.3, 0.3, 0.2);
                     }
                  }
            }

         }
      }
   }

   public static void onKill(ServerPlayer p, ItemStack stack, String form, LivingEntity killed, long now) {
      if (form != null && !form.isEmpty() && on(stack, form)) {
         switch (form) {
            case "joy":
               boolean safe = now < ArtState.data(p).getLong("cti_art_safe_until");
               ArtState.addSoul(stack, safe ? 3 : 2);
               p.giveExperiencePoints(safe ? 3 : 2);
               break;
            case "gluttony":
               if (GluttonyHandler.satietyLevel(stack) >= 5) {
                  ArtState.addSoul(stack, 1);
               }
               break;
            case "obsession":
               CompoundTag d = ArtState.data(p);
               d.putInt("cti_art_soulguard", 1);
               d.putLong("cti_art_soulguard_expire", now + 200L);
               break;
            case "yearning":
               ArtState.recordMemoryIfAbsent(p, stack);
         }

      }
   }
}
