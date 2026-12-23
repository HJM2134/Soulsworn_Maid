package com.yourname.contractspirit.combat.arts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ArtFx {
   private ArtFx() {
   }

   public static double atk(ServerPlayer p) {
      double v = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
      return Math.max((double)1.0F, v);
   }

   public static Vec3 horizLook(ServerPlayer p) {
      Vec3 l = p.getLookAngle();
      Vec3 h = new Vec3(l.x, (double)0.0F, l.z);
      return h.lengthSqr() < 1.0E-4 ? new Vec3((double)0.0F, (double)0.0F, (double)1.0F) : h.normalize();
   }

   public static boolean validTarget(ServerPlayer p, LivingEntity e) {
      if (e != null && e != p && e.isAlive() && !e.isSpectator()) {
         if (e instanceof Player) {
            Player pl = (Player)e;
            if (pl.isCreative() || p.isAlliedTo(pl)) {
               return false;
            }
         }

         if (e instanceof OwnableEntity) {
            OwnableEntity ow = (OwnableEntity)e;

            try {
               if (ow.getOwner() != null && p.getUUID().equals(ow.getOwner().getUUID())) {
                  return false;
               }
            } catch (Throwable var4) {
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static List<LivingEntity> arcTargets(ServerPlayer p, double range, double halfAngleDeg) {
      List<LivingEntity> out = new ArrayList();
      Vec3 look = horizLook(p);
      double cos = Math.cos(Math.toRadians(halfAngleDeg));
      Vec3 origin = p.position();

      for(LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range, 2.6, range), (ex) -> validTarget(p, ex))) {
         Vec3 d = e.position().subtract(origin);
         double dy = d.y;
         Vec3 h = new Vec3(d.x, (double)0.0F, d.z);
         double len = h.length();
         if (!(len > range + (double)e.getBbWidth() * (double)0.5F) && (!(len > 0.6) || !(h.normalize().dot(look) < cos)) && !(Math.abs(dy) > 2.6)) {
            out.add(e);
         }
      }

      return out;
   }

   public static List<LivingEntity> around(ServerPlayer p, Vec3 c, double radius) {
      List<LivingEntity> out = new ArrayList();

      for(LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius + (double)5.0F, (double)4.0F + radius, radius + (double)5.0F), (ex) -> validTarget(p, ex))) {
         if (e.position().distanceToSqr(c) <= (radius + (double)e.getBbWidth() * (double)0.5F) * (radius + (double)e.getBbWidth() * (double)0.5F) || Math.abs(e.getY() - c.y) < 1.6 && (new Vec3(e.getX() - c.x, (double)0.0F, e.getZ() - c.z)).length() <= radius + (double)e.getBbWidth() * (double)0.5F) {
            out.add(e);
         }
      }

      return out;
   }

   public static List<LivingEntity> arcFrom(ServerPlayer p, Vec3 origin, Vec3 look, double range, double halfAngleDeg) {
      List<LivingEntity> out = new ArrayList();
      Vec3 l = new Vec3(look.x, (double)0.0F, look.z);
      if (l.lengthSqr() < 1.0E-4) {
         return out;
      } else {
         l = l.normalize();
         double cos = Math.cos(Math.toRadians(halfAngleDeg));

         for(LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range + (double)6.0F, (double)4.0F, range + (double)6.0F), (ex) -> validTarget(p, ex))) {
            Vec3 d = e.position().subtract(origin);
            Vec3 h = new Vec3(d.x, (double)0.0F, d.z);
            double len = h.length();
            if (!(len > range + (double)e.getBbWidth() * (double)0.5F) && (!(len > 0.6) || !(h.normalize().dot(l) < cos)) && !(Math.abs(d.y) > 2.6)) {
               out.add(e);
            }
         }

         return out;
      }
   }

   public static void hurt(ServerPlayer p, LivingEntity t, float dmg) {
      if (t != null && !(dmg <= 0.0F) && t != p && t.isAlive()) {
         ArtCombat.begin();

         try {
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().playerAttack(p), dmg);
         } finally {
            ArtCombat.end();
         }

      }
   }

   public static void magic(ServerPlayer p, LivingEntity t, float dmg) {
      if (t != null && !(dmg <= 0.0F) && t.isAlive()) {
         ArtCombat.begin();

         try {
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().magic(), dmg);
         } finally {
            ArtCombat.end();
         }

      }
   }

   public static void selfHurt(ServerPlayer p, float dmg) {
      if (!(dmg <= 0.0F) && p.isAlive()) {
         ArtCombat.begin();

         try {
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().magic(), dmg);
         } finally {
            ArtCombat.end();
         }

      }
   }

   public static int slashCone(ServerPlayer p, double range, double halfAngleDeg, float dmg, boolean knockback) {
      int hits = 0;

      for(LivingEntity e : arcTargets(p, range, halfAngleDeg)) {
         hurt(p, e, dmg);
         if (knockback) {
            knock(p, e, 0.6 + 0.3 * p.getRandom().nextDouble());
         }

         ++hits;
      }

      return hits;
   }

   public static int sphere(ServerPlayer p, Vec3 c, double radius, float dmg) {
      int hits = 0;

      for(LivingEntity e : around(p, c, radius)) {
         hurt(p, e, dmg);
         ++hits;
      }

      return hits;
   }

   public static void knock(ServerPlayer p, LivingEntity t, double strength) {
      if (t != null && t.isAlive()) {
         t.knockback(strength, t.getX() - p.getX(), t.getZ() - p.getZ());
      }
   }

   public static void heal(ServerPlayer p, float amount) {
      if (!(amount <= 0.0F) && p.isAlive()) {
         p.heal(amount);
      }
   }

   public static void feed(ServerPlayer p, int food, float saturation) {
      if (food > 0) {
         p.getFoodData().eat(food, saturation);
      }
   }

   public static void snd(ServerPlayer p, SoundEvent s, float vol, float pitch) {
      p.serverLevel().playSound((Player)null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, vol, pitch);
   }

   public static void fx(ServerPlayer p, ParticleOptions pt, double x, double y, double z, int count, double sx, double sy, double sz, double speed) {
      p.serverLevel().sendParticles(pt, x, y, z, count, sx, sy, sz, speed);
   }

   public static void arcFx(ServerPlayer p, ParticleOptions pt, double range, double halfAngleDeg, int count, double yOff) {
      Vec3 look = horizLook(p);
      double base = Math.atan2(look.z, look.x);
      double half = Math.toRadians(halfAngleDeg);

      for(int i = 0; i < count; ++i) {
         double a = base + (p.getRandom().nextDouble() * (double)2.0F - (double)1.0F) * half;
         double r = range * (0.45 + 0.55 * p.getRandom().nextDouble());
         fx(p, pt, p.getX() + Math.cos(a) * r, p.getY() + yOff + (p.getRandom().nextDouble() - (double)0.5F), p.getZ() + Math.sin(a) * r, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

   }

   public static void ring(ServerPlayer p, ParticleOptions pt, double radius, int count, double yOff) {
      for(int i = 0; i < count; ++i) {
         double a = p.getRandom().nextDouble() * Math.PI * (double)2.0F;
         fx(p, pt, p.getX() + Math.cos(a) * radius, p.getY() + yOff + p.getRandom().nextDouble() * 0.4, p.getZ() + Math.sin(a) * radius, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

   }

   public static void ringAt(ServerPlayer p, Vec3 c, ParticleOptions pt, double radius, int count) {
      for(int i = 0; i < count; ++i) {
         double a = p.getRandom().nextDouble() * Math.PI * (double)2.0F;
         fx(p, pt, c.x + Math.cos(a) * radius, c.y + 0.6 + p.getRandom().nextDouble() * (double)0.5F, c.z + Math.sin(a) * radius, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

   }

   public static void lineFx(ServerPlayer p, ParticleOptions pt, Vec3 from, Vec3 to, int count) {
      for(int i = 0; i < count; ++i) {
         double t = ((double)i + (double)0.5F) / (double)count;
         fx(p, pt, from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t + 0.9, from.z + (to.z - from.z) * t, 1, 0.15, 0.15, 0.15, (double)0.0F);
      }

   }

   public static void buff(LivingEntity e, MobEffect eff, int dur, int amp) {
      if (e != null) {
         e.addEffect(new MobEffectInstance(eff, dur, amp, false, false, true));
      }
   }

   public static void buffVisible(LivingEntity e, MobEffect eff, int dur, int amp) {
      if (e != null) {
         e.addEffect(new MobEffectInstance(eff, dur, amp, false, true, true));
      }
   }

   public static boolean strong(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (e.getMaxHealth() >= 24.0F) {
         return true;
      } else {
         return e instanceof Enemy && e.getAttributeValue(Attributes.ATTACK_DAMAGE) >= (double)6.0F;
      }
   }

   public static int nearbyEnemies(ServerPlayer p, double radius) {
      return p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(radius), (e) -> e.isAlive()).size();
   }

   public static void sweepFx(ServerPlayer p) {
      fx(p, ParticleTypes.SWEEP_ATTACK, p.getX() + horizLook(p).x * 1.6, p.getY() + (double)1.0F, p.getZ() + horizLook(p).z * 1.6, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
   }
}
