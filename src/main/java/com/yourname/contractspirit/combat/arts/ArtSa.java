package com.yourname.contractspirit.combat.arts;

import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ArtSa {
   private static final String[] EMOTIONS = new String[]{"love", "yearning", "loyalty", "obsession", "hatred", "fear", "joy"};

   private ArtSa() {
   }

   public static int cost(String id) {
      if (id.startsWith("sa.dedicated.")) {
         byte var10000;
         switch (id.substring("sa.dedicated.".length())) {
            case "supreme":
               var10000 = 40;
               break;
            case "twin":
            case "gluttony":
               var10000 = 32;
               break;
            case "slain":
            case "mad":
            case "obsession":
               var10000 = 30;
               break;
            default:
               var10000 = 28;
         }

         return var10000;
      } else {
         return id.startsWith("sa.emotion.") ? 24 : 20;
      }
   }

   public static int cooldown(String id) {
      if (id.startsWith("sa.dedicated.")) {
         short var10000;
         switch (id.substring("sa.dedicated.".length())) {
            case "supreme":
               var10000 = 300;
               break;
            case "twin":
            case "gluttony":
            case "mad":
            case "slain":
               var10000 = 220;
               break;
            default:
               var10000 = 200;
         }

         return var10000;
      } else {
         return id.startsWith("sa.emotion.") ? 180 : 160;
      }
   }

   public static String pick(ItemStack stack, String form) {
      if (form != null && !form.isEmpty()) {
         String did = "sa.dedicated." + form;
         if (ArtSystem.active(stack, did)) {
            return did;
         }
      } else {
         String best = null;
         double bestPower = (double)-1.0F;

         for(String emo : EMOTIONS) {
            String id = "sa.emotion." + emo;
            if (ArtSystem.active(stack, id)) {
               double p = ArtSystem.power(stack, id);
               if (p > bestPower) {
                  bestPower = p;
                  best = id;
               }
            }
         }

         if (best != null) {
            return best;
         }
      }

      return ArtSystem.active(stack, "sa.generic") ? "sa.generic" : null;
   }

   public static boolean cast(ServerPlayer p, ItemStack stack, IContractWeapon cw, String id, double pw) {
      long now = ArtState.now(p);
      String key;
      if (id.startsWith("sa.dedicated.")) {
         key = id.substring("sa.dedicated.".length());
      } else if (id.startsWith("sa.emotion.")) {
         key = "emotion:" + id.substring("sa.emotion.".length());
      } else {
         key = "generic";
      }

      double atk = ArtFx.atk(p);
      float mult = (float)(1.35 * pw + 0.15);
      if (cw != null && cw.isUnionActive()) {
         mult *= 1.15F;
      }

      float dmgBase = (float)(atk * (double)mult);
      if ("obsession".equals(key) && p.getHealth() <= 4.0F) {
         Msg.action(p, "message.contract_spirit.art_no_health");
         return false;
      } else if ("twin".equals(key) && now < ArtState.data(p).getLong("cti_art_twin_switch_until")) {
         Msg.action(p, "art.msg.twin_cd");
         return false;
      } else {
         int cost = cost(id);
         UnionHandler.takeProudSoul(stack, cost);
         ArtSystem.setCooldown(stack, id, cooldown(id));
         ArtSystem.recordActivation(stack, "sa", cost, 4 + (int)Math.round((double)cost * 0.1));
         String artName = Component.translatable("art.contract_spirit." + id).getString();
         Msg.important(p, "message.contract_spirit.art_used", artName);
         Msg.sync(p);
         switch (key) {
            case "loyalty":
               int dur = Math.min(220, 140 + (int)((double)40.0F * Math.max((double)0.0F, pw - (double)1.0F)));
               ArtEffects.raiseBarrier(p, 3, dur, 0.65);
               p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, 1, true, false, true));
               ArtFx.heal(p, 3.0F);
               ArtFx.slashCone(p, 3.4, (double)120.0F, dmgBase * 0.7F, true);
               ArtFx.ring(p, ParticleTypes.END_ROD, 3.2, 28, (double)1.0F);
               ArtFx.ring(p, ParticleTypes.ENCHANT, 2.2, 22, 0.4);
               ArtFx.snd(p, SoundEvents.BELL_BLOCK, 0.8F, 1.0F);
               Msg.action(p, "art.msg.loyalty_barrier");
               break;
            case "love":
               int hits = ArtFx.slashCone(p, (double)5.0F, (double)80.0F, dmgBase * 1.55F, false);

               for(LivingEntity e : ArtFx.arcTargets(p, (double)5.0F, (double)80.0F)) {
                  ArtState.mark(e, "cti_art_love_mark", now + 100L);
               }

               ArtFx.heal(p, Math.min(6.0F, 2.0F + (float)hits * 0.5F));
               ArtFx.feed(p, 2, 1.0F);
               healAllies(p, (double)5.0F, 2.0F);
               ArtFx.arcFx(p, ParticleTypes.HEART, 4.2, (double)80.0F, 14, (double)1.0F);
               ArtFx.ring(p, ParticleTypes.HEART, 2.6, 12, 1.1);
               ArtFx.snd(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.5F);
               break;
            case "yearning":
               Vec3 look = p.getLookAngle();
               Vec3 center = p.position().add(look.x * 3.2, (double)1.0F, look.z * 3.2);
               float shard = dmgBase * 0.62F;

               for(int i = 0; i < 3; ++i) {
                  Vec3 pos = center.add((double)(i - 1) * 0.7, (double)0.0F, (double)(i - 1) * 0.7);
                  final int idxYear = i;
                  ArtScheduler.schedule(p, 6 + idxYear * 6, (pl) -> {
                     ArtFx.sphere(pl, pos, (double)3.0F, shard);
                     ArtFx.ringAt(pl, pos, idxYear == 1 ? ParticleTypes.END_ROD : ParticleTypes.SWEEP_ATTACK, 2.6, 14);
                     ArtFx.snd(pl, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.3F);
                  });
               }

               Vec3 mem = ArtState.memoryPoint(p, stack);
               if (mem != null) {
                  ArtScheduler.schedule(p, 26, (pl) -> {
                     ArtFx.sphere(pl, mem, 3.2, shard * 1.4F);
                     ArtFx.ringAt(pl, mem, ParticleTypes.END_ROD, (double)3.0F, 20);
                     ArtFx.snd(pl, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.2F);
                  });
               }

               ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 80, 0);
               ArtFx.arcFx(p, ParticleTypes.END_ROD, 4.2, (double)70.0F, 14, (double)1.0F);
               break;
            case "fear":
               ArtFx.slashCone(p, (double)5.0F, (double)180.0F, dmgBase * 0.95F, true);

               for(LivingEntity e : ArtFx.around(p, p.position(), (double)5.5F)) {
                  ArtFx.buffVisible(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
                  ArtState.mark(e, "cti_art_zhenhun_until", now + 100L);
               }

               ArtFx.ring(p, ParticleTypes.SOUL_FIRE_FLAME, (double)5.0F, 30, 0.3);
               ArtFx.snd(p, SoundEvents.WARDEN_ROAR, 0.55F, 1.35F);
               break;
            case "dread":
               int slashes = 6 + p.getRandom().nextInt(4);

               for(int i = 0; i < slashes; ++i) {
                  double ang = p.getRandom().nextDouble() * Math.PI * (double)2.0F;
                  double r = 1.6 + p.getRandom().nextDouble() * 2.6;
                  Vec3 pos = new Vec3(p.getX() + Math.cos(ang) * r, p.getY() + 0.9, p.getZ() + Math.sin(ang) * r);
                  float f = 0.45F + p.getRandom().nextFloat() * 0.3F;
                  final int idxDread = i;
                  ArtScheduler.schedule(p, idxDread * 2, (pl) -> {
                     ArtFx.sphere(pl, pos, 1.8, dmgBase * f);
                     ArtFx.fx(pl, (idxDread & 1) == 0 ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 8, 0.6, 0.3, 0.6, (double)0.0F);
                     ArtFx.snd(pl, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F + pl.getRandom().nextFloat() * 0.5F, 0.9F + pl.getRandom().nextFloat() * 0.8F);
                  });
               }

               if (p.getRandom().nextFloat() < 0.15F && p.getHealth() > 2.0F) {
                  ArtFx.selfHurt(p, 1.0F);
               }

               ArtFx.ring(p, ParticleTypes.CRIT, 3.6, 30, 0.3);
               break;
            case "obsession":
               float self = Math.min(4.0F, Math.max(1.0F, p.getMaxHealth() * 0.08F));
               if (p.getHealth() - self < 1.0F) {
                  self = Math.max(0.0F, p.getHealth() - 1.0F);
               }

               if (self > 0.0F) {
                  ArtFx.selfHurt(p, self);
               }

               float low = 1.0F + (1.0F - Math.min(1.0F, p.getHealth() / Math.max(1.0F, p.getMaxHealth()))) * 0.6F;
               ArtFx.slashCone(p, 5.2, (double)70.0F, dmgBase * 1.9F * low, true);

               for(LivingEntity e : ArtFx.arcTargets(p, 5.4, (double)70.0F)) {
                  ArtFx.buffVisible(e, MobEffects.WITHER, 60, 0);
               }

               ArtFx.arcFx(p, ParticleTypes.SOUL_FIRE_FLAME, 4.6, (double)70.0F, 14, (double)1.0F);
               ArtFx.ring(p, ParticleTypes.SOUL, 2.4, 18, 0.6);
               ArtFx.snd(p, SoundEvents.WARDEN_HEARTBEAT, 0.8F, 0.8F);
               break;
            case "joy":
            {
               dashForward(p, (double)4.5F);
               float d = dmgBase * 1.45F;
               if (now < ArtState.data(p).getLong("cti_art_safe_until")) {
                  d *= 1.2F;
               }

               int joyHits = ArtFx.slashCone(p, 3.6, (double)180.0F, d, true);
               if (joyHits >= 2) {
                  ArtFx.heal(p, 2.0F);
                  ArtState.addSoul(stack, 8);
               }

               ArtFx.arcFx(p, ParticleTypes.ENCHANT, 3.6, (double)180.0F, 16, (double)1.0F);
               ArtFx.ring(p, ParticleTypes.HAPPY_VILLAGER, 3.2, 14, (double)1.0F);
               ArtFx.snd(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 1.4F);
               break;
            }
            case "twin":
               boolean hadSpare = ArtState.hasSpare(stack);
               ArtState.data(p).putLong("cti_art_twin_switch_until", now + 80L);
               TwinBladeHandler.switchSlot(p);
               ArtFx.slashCone(p, 5.2, (double)80.0F, dmgBase * 1.6F, true);
               ArtFx.arcFx(p, ParticleTypes.SWEEP_ATTACK, 4.4, (double)80.0F, 12, (double)1.0F);
               ArtFx.arcFx(p, ParticleTypes.END_ROD, 4.4, (double)80.0F, 12, (double)1.0F);
               if (hadSpare) {
                  ArtScheduler.schedule(p, 6, (pl) -> {
                     ArtFx.slashCone(pl, (double)6.0F, (double)70.0F, dmgBase * 2.0F, true);
                     ArtFx.ring(pl, ParticleTypes.ENCHANT, 3.2, 24, 0.6);
                     ArtFx.snd(pl, SoundEvents.ANVIL_USE, 0.5F, 1.7F);
                  });
               } else {
                  Msg.action(p, "art.msg.twin_lone");
                  ArtScheduler.schedule(p, 6, (pl) -> ArtFx.slashCone(pl, 5.2, (double)80.0F, dmgBase * 0.9F, true));
               }

               ArtFx.ring(p, ParticleTypes.ENCHANT, 2.8, 20, (double)0.5F);
               ArtFx.snd(p, SoundEvents.ANVIL_USE, 0.6F, 1.6F);
               break;
            case "gluttony":
            {
               int sat = GluttonyHandler.satietyLevel(stack);
               float d = dmgBase * (1.4F + 0.1F * (float)sat);
               if (ModEnchantments.level(ModEnchantments.HUNGER, stack) > 0) {
                  d *= 0.7F;
               }

               ArtFx.slashCone(p, 4.8 + 0.1 * (double)sat, (double)80.0F, d, true);
               ArtFx.feed(p, 3, 2.0F);
               ArtFx.heal(p, 1.0F + 0.1F * (float)sat);
               ArtFx.arcFx(p, ParticleTypes.CRIT, 4.2, (double)80.0F, 14, (double)1.0F);
               ArtFx.snd(p, SoundEvents.GENERIC_EAT, 0.8F, 0.9F);
               break;
            }
            case "mad":
               int n = 7 + p.getRandom().nextInt(3);

               for(int i = 0; i < n; ++i) {
                  double ang = p.getRandom().nextDouble() * Math.PI * (double)2.0F;
                  double r = 1.8 + p.getRandom().nextDouble() * (double)4.0F;
                  Vec3 pos = new Vec3(p.getX() + Math.cos(ang) * r, p.getY() + 0.9, p.getZ() + Math.sin(ang) * r);
                  float f = 0.6F + p.getRandom().nextFloat() * 1.4F;
                  final int idxMad = i;
                  ArtScheduler.schedule(p, idxMad * 3, (pl) -> {
                     ArtFx.sphere(pl, pos, (double)2.0F, dmgBase * f);
                     ArtFx.fx(pl, (idxMad & 1) == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME, pos.x, pos.y, pos.z, 8, 0.6, 0.3, 0.6, (double)0.0F);
                     ArtFx.snd(pl, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F + pl.getRandom().nextFloat() * 0.5F, 0.7F + pl.getRandom().nextFloat() * 1.2F);
                  });
               }

               if (p.getRandom().nextFloat() < 0.25F) {
                  ArtFx.selfHurt(p, 1.0F);
               }
               break;
            case "supreme":
               ArtState.data(p).putLong("cti_art_domain_until", now + 120L);
               ArtFx.heal(p, 5.0F);
               p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 2, true, false, true));
               p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1, true, false, true));
               p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false, true));
               ArtFx.sphere(p, p.position(), (double)6.0F, dmgBase * 2.5F);
               healAllies(p, (double)6.0F, 3.0F);
               ArtFx.ring(p, ParticleTypes.END_ROD, (double)6.0F, 44, 0.3);
               ArtFx.ring(p, ParticleTypes.FLAME, 4.2, 30, 0.3);
               ArtFx.snd(p, SoundEvents.BELL_RESONATE, 0.9F, 1.0F);
               Msg.action(p, "art.msg.supreme_domain");
               break;
            case "slain":
               ArtFx.slashCone(p, 5.4, (double)70.0F, dmgBase * 2.05F, true);

               for(LivingEntity e : ArtFx.arcTargets(p, 5.8, (double)80.0F)) {
                  ArtFx.buffVisible(e, MobEffects.WITHER, 80, 1);
                  ArtFx.buffVisible(e, MobEffects.WEAKNESS, 80, 0);
               }

               if (p.getHealth() > 1.5F) {
                  ArtFx.selfHurt(p, 1.0F);
               }

               ArtFx.arcFx(p, ParticleTypes.SOUL_FIRE_FLAME, 4.6, (double)70.0F, 14, (double)1.0F);
               ArtFx.ring(p, ParticleTypes.PORTAL, 2.8, 24, 0.4);
               ArtFx.snd(p, SoundEvents.WITHER_SPAWN, 0.45F, 1.3F);
               break;
            default:
               if (key.startsWith("emotion:")) {
                  return emotionSa(p, key.substring("emotion:".length()), dmgBase);
               }

               ArtFx.slashCone(p, 4.4, (double)70.0F, dmgBase * 1.55F, true);
               ArtFx.arcFx(p, ParticleTypes.SWEEP_ATTACK, 3.8, (double)70.0F, 12, (double)1.0F);
               ArtFx.snd(p, SoundEvents.PLAYER_ATTACK_STRONG, 0.7F, 1.2F);
         }

         return true;
      }
   }

   private static boolean emotionSa(ServerPlayer p, String emo, float dmgBase) {
      float dmg = dmgBase * 1.55F;
      switch (emo) {
         case "love":
            int hits = ArtFx.slashCone(p, 4.6, (double)75.0F, dmg, false);
            ArtFx.heal(p, Math.min(5.0F, 2.0F + (float)hits * 0.4F));
            ArtFx.feed(p, 2, 1.0F);
            ArtFx.arcFx(p, ParticleTypes.HEART, (double)4.0F, (double)75.0F, 12, (double)1.0F);
            ArtFx.snd(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.5F);
            break;
         case "loyalty":
            ArtFx.slashCone(p, 4.4, (double)70.0F, dmg, true);
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1, true, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
            ArtFx.ring(p, ParticleTypes.END_ROD, (double)3.0F, 20, (double)0.5F);
            ArtFx.snd(p, SoundEvents.BELL_BLOCK, 0.7F, 1.1F);
            break;
         case "yearning":
            ArtFx.slashCone(p, 5.2, (double)70.0F, dmg, false);
            ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 80, 0);
            ArtFx.arcFx(p, ParticleTypes.END_ROD, 4.4, (double)70.0F, 14, (double)1.0F);
            ArtFx.snd(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.5F);
            break;
         case "obsession":
            float low = 1.0F + (1.0F - Math.min(1.0F, p.getHealth() / Math.max(1.0F, p.getMaxHealth()))) * 0.5F;
            ArtFx.slashCone(p, 4.8, (double)70.0F, dmg * low, true);
            ArtFx.ring(p, ParticleTypes.SOUL, 2.2, 16, (double)0.5F);
            ArtFx.snd(p, SoundEvents.WARDEN_HEARTBEAT, 0.6F, 0.9F);
            break;
         case "hatred":
            ArtFx.slashCone(p, 4.8, (double)70.0F, dmg, true);

            for(LivingEntity e : ArtFx.arcTargets(p, 5.2, (double)75.0F)) {
               ArtFx.buffVisible(e, MobEffects.WITHER, 50, 0);
            }

            ArtFx.heal(p, 1.0F);
            ArtFx.arcFx(p, ParticleTypes.SOUL_FIRE_FLAME, 4.2, (double)70.0F, 12, (double)1.0F);
            ArtFx.snd(p, SoundEvents.WITHER_SHOOT, 0.5F, 1.3F);
            break;
         case "fear":
            ArtFx.slashCone(p, 4.6, (double)70.0F, dmg, true);

            for(LivingEntity e : ArtFx.arcTargets(p, (double)5.0F, (double)75.0F)) {
               ArtFx.buffVisible(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 0);
            }

            ArtFx.arcFx(p, ParticleTypes.SOUL, (double)4.0F, (double)70.0F, 12, (double)1.0F);
            ArtFx.snd(p, SoundEvents.WARDEN_ROAR, 0.4F, 1.5F);
            break;
         case "joy":
            ArtFx.slashCone(p, 4.6, (double)70.0F, dmg, true);
            ArtFx.feed(p, 1, 1.0F);
            ArtFx.buff(p, MobEffects.MOVEMENT_SPEED, 80, 0);
            ArtFx.arcFx(p, ParticleTypes.ENCHANT, (double)4.0F, (double)70.0F, 12, (double)1.0F);
            ArtFx.snd(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F, 1.5F);
            break;
         default:
            ArtFx.slashCone(p, 4.4, (double)70.0F, dmg, false);
      }

      return true;
   }

   private static void healAllies(ServerPlayer p, double radius, float amount) {
      for(ServerPlayer other : p.serverLevel().players()) {
         if (other != p && other.isAlive() && other.distanceToSqr(p) <= radius * radius) {
            ArtFx.heal(other, amount);
         }
      }

   }

   private static void dashForward(ServerPlayer p, double distance) {
      Vec3 look = p.getLookAngle();
      Vec3 dir = new Vec3(look.x, (double)0.0F, look.z);
      if (!(dir.lengthSqr() < 1.0E-4)) {
         dir = dir.normalize();
         double step = (double)0.5F;

         for(double moved = (double)0.0F; moved < distance; moved += step) {
            Vec3 delta = dir.scale(step);
            if (!p.level().noCollision(p, p.getBoundingBox().move(delta))) {
               break;
            }

            Vec3 to = p.position().add(delta);
            p.teleportTo(to.x, to.y, to.z);
         }

      }
   }
}
