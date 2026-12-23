package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ArtSe {
   public static final int GEN_COST = 15;
   public static final int GEN_CD = 500;
   public static final int COST = 20;
   public static final int CD = 600;
   public static final int SUP_COST = 25;
   public static final int SUP_CD = 500;

   private ArtSe() {
   }

   private static String id(String form) {
      return "se.dedicated." + form;
   }

   private static boolean ready(ItemStack stack, String id, int cost) {
      return ArtSystem.active(stack, id) && ArtSystem.cooldown(stack, id) <= 0 && UnionHandler.proudSoul(stack) >= cost;
   }

   private static void commit(ServerPlayer p, ItemStack stack, String id, int cost, int cd, int progress) {
      UnionHandler.takeProudSoul(stack, cost);
      ArtSystem.setCooldown(stack, id, cd);
      ArtSystem.recordActivation(stack, "se", cost, progress);
      Msg.sync(p);
   }

   public static float onHurt(ServerPlayer p, ItemStack stack, String form, LivingEntity attacker, float amount, long now) {
      if (amount <= 0.0F) {
         return amount;
      } else {
         boolean dedicated = !form.isEmpty() && ArtSystem.active(stack, id(form));
         if (dedicated && onHurtDedicated(p, stack, form, attacker, amount, now)) {
            return amount;
         } else if (ArtSystem.active(stack, ArtSystem.SE_GENERIC[2]) && ready(stack, ArtSystem.SE_GENERIC[2], 15) && amount >= p.getHealth()) {
            float left = p.getHealth() - 0.5F;
            if (left <= 0.0F) {
               left = 0.0F;
            }

            commit(p, stack, ArtSystem.SE_GENERIC[2], 15, 500, 20);
            Msg.action(p, "art.msg.se_rescue");
            ArtFx.fx(p, ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 8, 0.4, 0.4, 0.4, (double)0.0F);
            ArtScheduler.schedule(p, 1, (pl) -> ArtFx.heal(pl, 3.0F));
            return left;
         } else if (ArtSystem.active(stack, ArtSystem.SE_GENERIC[0]) && ready(stack, ArtSystem.SE_GENERIC[0], 15)) {
            commit(p, stack, ArtSystem.SE_GENERIC[0], 15, 500, 20);
            Msg.action(p, "art.msg.se_block");
            ArtFx.ring(p, ParticleTypes.ENCHANT, (double)1.0F, 10, (double)1.0F);
            return amount * 0.5F;
         } else {
            if (ArtSystem.active(stack, ArtSystem.SE_GENERIC[1]) && attacker != null && ready(stack, ArtSystem.SE_GENERIC[1], 15)) {
               commit(p, stack, ArtSystem.SE_GENERIC[1], 15, 500, 20);
               Msg.action(p, "art.msg.se_counter");
               float back = (float)(ArtFx.atk(p) * (double)1.0F);
               ArtScheduler.schedule(p, 1, (pl) -> {
                  if (attacker.isAlive()) {
                     ArtFx.hurt(pl, attacker, back);
                     ArtFx.fx(pl, ParticleTypes.CRIT, attacker.getX(), attacker.getY() + (double)1.0F, attacker.getZ(), 6, 0.3, 0.3, 0.3, 0.2);
                  }

               });
            }

            return amount;
         }
      }
   }

   private static boolean onHurtDedicated(ServerPlayer p, ItemStack stack, String form, LivingEntity attacker, float amount, long now) {
      switch (form) {
         case "loyalty":
            return true;
         case "yearning":
            if ((ArtState.nearMemory(p, stack) || ArtState.nearTrail(p, stack)) && ready(stack, id(form), 20)) {
               commit(p, stack, id(form), 20, 600, 20);
               ArtFx.slashCone(p, (double)3.5F, (double)90.0F, (float)(ArtFx.atk(p) * (double)1.5F), true);
               ArtFx.heal(p, 2.0F);
               ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 60, 1);
               Msg.action(p, "art.msg.se_yearn");
            }

            return true;
         case "fear":
            if (p.getHealth() - amount < p.getMaxHealth() * 0.3F && ready(stack, id(form), 20)) {
               commit(p, stack, id(form), 20, 600, 20);

               for(LivingEntity e : ArtFx.around(p, p.position(), (double)6.0F)) {
                  ArtFx.buffVisible(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 3);
                  ArtFx.buffVisible(e, MobEffects.WEAKNESS, 100, 1);
                  ArtFx.knock(p, e, 0.8);
               }

               ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 80, 1);
               Msg.action(p, "art.msg.se_fear");
               ArtFx.ring(p, ParticleTypes.SOUL, (double)3.0F, 16, (double)1.0F);
            }

            return true;
         case "dread":
            if ((amount >= 8.0F || attacker != null && ArtFx.strong(attacker)) && ready(stack, id(form), 20)) {
               commit(p, stack, id(form), 20, 600, 20);
               ArtFx.sphere(p, p.position(), (double)3.5F, (float)(ArtFx.atk(p) * 2.4));
               ArtFx.buff(p, MobEffects.INVISIBILITY, 60, 0);
               ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 60, 1);
               ArtFx.ring(p, ParticleTypes.SMOKE, (double)3.0F, 16, (double)1.0F);
               Msg.action(p, "art.msg.se_dread");
            }

            return true;
         case "obsession":
            if (p.getHealth() - amount < p.getMaxHealth() * 0.25F && ready(stack, id(form), 20)) {
               commit(p, stack, id(form), 20, 600, 20);
               ArtCombat.begin();

               try {
                  p.heal(3.0F);
               } finally {
                  ArtCombat.end();
               }

               ArtFx.buff(p, MobEffects.ABSORPTION, 100, 1);
               ArtFx.buff(p, MobEffects.DAMAGE_BOOST, 100, 0);
               if (attacker != null) {
                  ArtFx.buffVisible(attacker, MobEffects.WEAKNESS, 200, 1);
               }

               Msg.action(p, "art.msg.se_obsession");
               ArtFx.fx(p, ParticleTypes.CRIT, p.getX(), p.getY() + (double)1.0F, p.getZ(), 12, 0.4, 0.4, 0.4, 0.2);
            }

            return true;
         case "supreme":
            if (amount >= 12.0F && ArtEffects.domainActive(p, now) && ready(stack, id(form), 25)) {
               commit(p, stack, id(form), 25, 500, 25);
               ArtFx.sphere(p, p.position(), (double)4.5F, amount * 1.5F);
               ArtFx.ring(p, ParticleTypes.END_ROD, (double)4.0F, 24, (double)1.0F);
               Msg.action(p, "art.msg.se_supreme");
            }

            return true;
         case "mad":
            if (p.getRandom().nextFloat() < 0.25F) {
               triggerMad(p, stack, now);
            }

            return true;
         default:
            return true;
      }
   }

   public static void onBarrierBreak(ServerPlayer p, ItemStack stack, long now) {
      if (stack != null && !stack.isEmpty()) {
         if (ArtSystem.active(stack, id("loyalty"))) {
            if (ready(stack, id("loyalty"), 20)) {
               commit(p, stack, id("loyalty"), 20, 600, 20);
               ArtFx.slashCone(p, (double)3.5F, (double)60.0F, (float)(ArtFx.atk(p) * 1.6), true);
               ArtFx.arcFx(p, ParticleTypes.CRIT, (double)3.5F, (double)60.0F, 10, 0.9);
               ArtFx.heal(p, 2.0F);
               ArtFx.snd(p, SoundEvents.SHIELD_BREAK, 0.8F, 1.1F);
               Msg.action(p, "art.msg.se_loyalty");
            }
         }
      }
   }

   public static void onDealDamage(ServerPlayer p, ItemStack stack, String form, LivingEntity target, float dealt, long now) {
      if (target != null && target.isAlive() && !(dealt <= 0.0F)) {
         switch (form) {
            case "yearning":
               double dist = (double)p.distanceTo(target);
               if (dist >= (double)4.0F && dist <= (double)14.0F && target.getHealth() > target.getMaxHealth() * 0.1F && ready(stack, id(form), 20)) {
                  commit(p, stack, id(form), 20, 600, 20);
                  Vec3 pull = p.position().subtract(target.position()).normalize().scale(0.6);
                  target.setDeltaMovement(target.getDeltaMovement().x + pull.x, target.getDeltaMovement().y * (double)0.5F, target.getDeltaMovement().z + pull.z);
                  target.hurtMarked = true;
                  ArtFx.lineFx(p, ParticleTypes.PORTAL, target.position().add((double)0.0F, (double)1.0F, (double)0.0F), p.position().add((double)0.0F, (double)1.0F, (double)0.0F), 10);
                  ArtFx.snd(p, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.4F);
                  Msg.action(p, "art.msg.se_yearn");
               }
               break;
            case "twin":
               if (ArtState.hasSpare(stack) && p.getHealth() < p.getMaxHealth() * 0.5F && ready(stack, id(form), 20)) {
                  commit(p, stack, id(form), 20, 600, 20);
                  TwinBladeHandler.switchSlot(p);
                  ArtFx.slashCone(p, (double)4.5F, (double)80.0F, (float)(ArtFx.atk(p) * 1.3), true);
                  ArtFx.arcFx(p, ParticleTypes.ENCHANT, (double)4.5F, (double)80.0F, 10, 0.9);
                  ArtFx.snd(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.2F);
                  Msg.action(p, "art.msg.se_twin");
               }
               break;
            case "obsession":
               if (p.getHealth() < p.getMaxHealth() * 0.3F && ready(stack, id(form), 20)) {
                  commit(p, stack, id(form), 20, 600, 20);
                  ArtFx.slashCone(p, 4.6, (double)90.0F, (float)(ArtFx.atk(p) * 1.2), false);
                  ArtFx.arcFx(p, ParticleTypes.CRIMSON_SPORE, 4.6, (double)90.0F, 10, 0.9);
                  Msg.action(p, "art.msg.se_obsession");
               }
               break;
            case "slain":
               if (target.getHealth() < target.getMaxHealth() * 0.3F && ready(stack, id(form), 25)) {
                  commit(p, stack, id(form), 25, 500, 25);
                  ArtFx.magic(p, target, (float)(ArtFx.atk(p) * 1.6));
                  ArtFx.ring(p, ParticleTypes.SOUL_FIRE_FLAME, 2.2, 8, 0.9);
                  ArtFx.snd(p, SoundEvents.WITHER_HURT, 0.7F, 1.3F);
                  Msg.action(p, "art.msg.se_slain");
               }
         }

      }
   }

   public static void onKill(ServerPlayer p, ItemStack stack, String form, LivingEntity killed, long now) {
      if (form != null && !form.isEmpty() && ArtSystem.active(stack, id(form))) {
         switch (form) {
            case "twin":
               if (ready(stack, id(form), 20)) {
                  commit(p, stack, id(form), 20, 600, 20);
                  ArtFx.sphere(p, killed.position(), (double)4.0F, (float)(ArtFx.atk(p) * (double)1.5F));
                  ArtFx.fx(p, ParticleTypes.SWEEP_ATTACK, killed.getX(), killed.getY() + (double)1.0F, killed.getZ(), 6, (double)0.5F, 0.3, (double)0.5F, (double)0.0F);
                  Msg.action(p, "art.msg.se_twin");
               }
               break;
            case "slain":
               if (ready(stack, id(form), 25)) {
                  commit(p, stack, id(form), 25, 500, 25);
                  float heal = Math.min(4.0F, killed.getMaxHealth() * 0.35F);
                  ArtCombat.begin();

                  try {
                     p.heal(heal);
                  } finally {
                     ArtCombat.end();
                  }

                  CompoundTag d = ArtState.data(p);
                  d.putInt("cti_art_blood_debt", d.getInt("cti_art_blood_debt") + 1);
                  Msg.action(p, "art.msg.se_slain");
               }
               break;
            case "joy":
               if (ArtEffects.pushKillChain(p, now) >= 2) {
                  triggerJoy(p, stack, now);
               }
         }

      }
   }

   public static void onSafeReturn(ServerPlayer p, ItemStack stack, String form, long now) {
      if ("joy".equals(form) && ArtSystem.active(stack, id(form))) {
         triggerJoy(p, stack, now);
      }

   }

   public static void tickChecks(ServerPlayer p, ItemStack stack, String form, long now) {
      if (now % 10L == 0L && form != null && !form.isEmpty()) {
         switch (form) {
            case "love":
               if (p.isSleeping() && !ArtState.isDay(p) && ArtSystem.active(stack, id(form)) && ready(stack, id(form), 20)) {
                  commit(p, stack, id(form), 20, 600, 20);
                  ArtFx.slashCone(p, (double)3.5F, (double)90.0F, (float)(ArtFx.atk(p) * 1.2), false);
                  ArtCombat.begin();

                  try {
                     p.heal(1.0F);
                  } finally {
                     ArtCombat.end();
                  }

                  p.getActiveEffects().removeIf((e) -> !e.getEffect().isBeneficial());
                  ArtFx.fx(p, ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 8, 0.4, 0.4, 0.4, (double)0.0F);
                  Msg.action(p, "art.msg.se_love");
               }
               break;
            case "gluttony":
               CompoundTag root = stack.getTag();
               if (root == null) {
                  return;
               }

               CompoundTag glut = root.getCompound("Gluttony");
               if (!glut.getBoolean("hungry")) {
                  return;
               }

               if (!ready(stack, id(form), 20)) {
                  return;
               }

               for(int i = 0; i < p.getInventory().getContainerSize(); ++i) {
                  ItemStack food = p.getInventory().getItem(i);
                  if (!food.isEmpty() && food.isEdible()) {
                     if (GluttonyHandler.feed(p, stack, food)) {
                        commit(p, stack, id(form), 20, 600, 20);
                        ArtFx.slashCone(p, (double)3.5F, (double)90.0F, (float)(ArtFx.atk(p) * 1.8), true);
                        ArtCombat.begin();

                        try {
                           p.heal(2.0F);
                        } finally {
                           ArtCombat.end();
                        }

                        ArtFx.fx(p, ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + (double)1.0F, p.getZ(), 10, (double)0.5F, 0.4, (double)0.5F, (double)0.0F);
                        Msg.action(p, "art.msg.se_gluttony");
                     }

                     return;
                  }
               }
               break;
            case "slain":
               CompoundTag d = ArtState.data(p);
               int debt = d.getInt("cti_art_blood_debt");
               if (debt > 0 && now > d.getLong("cti_art_combat_until") + 300L && now % 100L == 0L) {
                  d.putInt("cti_art_blood_debt", debt - 1);
                  ArtFx.selfHurt(p, 1.0F);
                  Msg.action(p, "art.msg.blood_debt", debt - 1);
               }
         }

      }
   }

   public static void triggerMad(ServerPlayer p, ItemStack stack, long now) {
      if (ready(stack, id("mad"), 20)) {
         commit(p, stack, id("mad"), 20, 600, 20);
         ArtFx.buff(p, MobEffects.DAMAGE_BOOST, 100, 1);
         ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 100, 0);

         for(LivingEntity e : ArtFx.around(p, p.position(), (double)4.0F)) {
            ArtFx.buffVisible(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 0);
            ArtFx.hurt(p, e, (float)(ArtFx.atk(p) * 0.8));
         }

         ArtFx.selfHurt(p, 1.5F);
         ArtFx.ring(p, ParticleTypes.WITCH, (double)3.0F, 18, (double)1.0F);
         Msg.action(p, "art.msg.se_mad");
      }
   }

   private static void triggerJoy(ServerPlayer p, ItemStack stack, long now) {
      if (ready(stack, id("joy"), 20)) {
         commit(p, stack, id("joy"), 20, 600, 20);
         ArtState.addSoul(stack, 4);
         p.giveExperiencePoints(3);
         ArtDurability.repair(stack, 3);
         ArtFx.slashCone(p, (double)4.0F, (double)90.0F, (float)(ArtFx.atk(p) * (double)2.0F), true);
         ArtFx.fx(p, ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.2, p.getZ(), 16, 0.6, 0.6, 0.6, (double)0.0F);
         Msg.action(p, "art.msg.se_joy");
      }
   }
}
