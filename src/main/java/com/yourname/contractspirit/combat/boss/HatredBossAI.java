package com.yourname.contractspirit.combat.boss;

import com.yourname.contractspirit.entity.HatredBossEntity;
import com.yourname.contractspirit.util.Msg;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class HatredBossAI {
   public static final int SKILL_NONE = 0;
   public static final int SKILL_MELEE = 1;
   public static final int SKILL_BLADES = 2;
   public static final int SKILL_BLINK = 3;
   public static final int SKILL_SHADOWS = 4;
   public static final int SKILL_GROUND = 5;
   public static final int SKILL_CHAIN = 6;
   public static final int SKILL_ENCIRCLE = 7;
   public static final int SKILL_COMBO = 8;
   public static final int SKILL_RING = 9;
   public static final int SKILL_COUNTER = 10;
   public static final double DOMAIN_RADIUS = (double)18.0F;
   public static final int MAX_SHADOWS = 4;
   public static final int COUNTER_TICKS = 20;
   public static final DustParticleOptions DARK_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.05F, 0.08F), 1.4F);
   public static final DustParticleOptions PALE_DUST = new DustParticleOptions(new Vector3f(0.75F, 0.35F, 0.4F), 1.1F);
   private int cooldown;
   private int skill = 0;
   private int skillTicks;
   private int var;
   private int lastSkill = 0;
   private int blinkCd;
   private int shadowCd;
   private int hazardCd;
   private int chainCd;
   private int ringCd;
   private int heavyCd;
   private int counterCd;
   private boolean counterQueued;
   private int retreatCd;
   private int veilDelay = 30;
   private boolean openingDone;
   private int ambienceTicks;
   private int domainTicks;
   private Vec3 domainCenter;
   private double domainRadius = (double)18.0F;
   private final List<Shot> shots = new ArrayList();
   private final List<Hazard> hazards = new ArrayList();
   private final List<Shadow> shadows = new ArrayList();

   public HatredBossAI() {
   }

   public void reset(HatredBossEntity boss) {
      this.shots.clear();
      this.hazards.clear();
      this.shadows.clear();
      this.skill = 0;
      this.skillTicks = 0;
      this.var = 0;
      this.lastSkill = 0;
      this.cooldown = 50;
      this.blinkCd = 0;
      this.shadowCd = 0;
      this.hazardCd = 0;
      this.chainCd = 0;
      this.ringCd = 0;
      this.heavyCd = 0;
      this.counterCd = 0;
      this.counterQueued = false;
      this.retreatCd = 0;
      this.veilDelay = 30;
      this.openingDone = false;
      this.ambienceTicks = 0;
      this.domainTicks = 0;
      this.domainCenter = null;
      this.domainRadius = (double)18.0F;
      boss.setVeiled(false);
      boss.setCharging(false);
      boss.setInvulnerableTicks(0);
      if (boss.getPhase() >= 2) {
         this.domainCenter = boss.position();
         this.openingDone = true;
      }

   }

   public void enterPhase(HatredBossEntity boss, ServerLevel level, int newPhase) {
      boss.setPhase(newPhase);
      boss.setInvulnerableTicks(38);
      this.shots.clear();
      this.hazards.clear();
      if (newPhase >= 3) {
         this.shadows.clear();
      }

      this.skill = 0;
      this.skillTicks = 0;
      this.var = 0;
      this.counterQueued = false;
      this.cooldown = 30;
      boss.setCharging(false);
      boss.setVeiled(false);
      boss.setAbsorptionAmount(0.0F);
      this.veilDelay = 25;
      if (newPhase >= 2 && this.domainCenter == null) {
         this.domainCenter = boss.position();
      }

      Vec3 c = boss.position().add((double)0.0F, 1.1, (double)0.0F);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 60, 1.2, 1.2, 1.2, 0.15);
      level.sendParticles(DARK_DUST, c.x, c.y, c.z, 90, (double)2.0F, 1.4, (double)2.0F, 0.35);
      level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 30, 1.6, (double)1.0F, 1.6, 0.05);
      play(level, c.x, c.y, c.z, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.7F);
      play(level, c.x, c.y, c.z, SoundEvents.CHAIN_BREAK, 0.9F, 0.7F);
      play(level, c.x, c.y, c.z, SoundEvents.WITHER_SPAWN, 0.5F, 0.6F);
      ServerPlayer target = this.findTarget(boss);
      if (newPhase == 2) {
         if (target != null) {
            Msg.important(target, "message.contract_spirit.hatred_phase2");
            chat(target, "message.contract_spirit.hatred_phase2_line");
         }
      } else if (newPhase == 3 && target != null) {
         Msg.important(target, "message.contract_spirit.hatred_phase3");
         chat(target, "message.contract_spirit.hatred_phase3_line");
      }

      if (boss.getBladeTag() != null) {
         boss.recordPhase(newPhase);
      }

   }

   public void onDeathStart(HatredBossEntity boss) {
      this.shots.clear();
      this.hazards.clear();
      this.shadows.clear();
      this.skill = 0;
      this.skillTicks = 0;
      this.var = 0;
      this.counterQueued = false;
      boss.setCharging(false);
      boss.setVeiled(false);
      boss.setAbsorptionAmount(0.0F);
      boss.setNoGravity(true);
      boss.setDeltaMovement(Vec3.ZERO);
   }

   public void requestCounter(HatredBossEntity boss) {
      if (boss.getPhase() >= 3 && this.counterCd <= 0 && !boss.isShattering() && !boss.hasWard()) {
         if (this.skill != 10) {
            this.counterQueued = true;
         }
      }
   }

   public Vec3 getDomainCenter() {
      return this.domainCenter;
   }

   public double getDomainRadius() {
      return this.domainRadius;
   }

   public int getCurrentSkill() {
      return this.skill;
   }

   public ServerPlayer findTarget(HatredBossEntity boss) {
      UUID owner = boss.getOwnerUuid();
      if (owner == null) {
         return null;
      } else {
         Level var4 = boss.level();
         if (var4 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var4;
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
            if (p != null && !p.isSpectator() && !p.isDeadOrDying() && !p.isCreative()) {
               if (p.level() != level) {
                  return null;
               } else {
                  return p.distanceToSqr(boss) > (double)4096.0F ? null : p;
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public void tick(HatredBossEntity boss) {
      Level var3 = boss.level();
      if (var3 instanceof ServerLevel level) {
         if (!boss.isShattering() && boss.isAlive()) {
            if (boss.getInvulnerableTicks() > 0) {
               boss.setInvulnerableTicks(boss.getInvulnerableTicks() - 1);
            }

            if (this.blinkCd > 0) {
               --this.blinkCd;
            }

            if (this.shadowCd > 0) {
               --this.shadowCd;
            }

            if (this.hazardCd > 0) {
               --this.hazardCd;
            }

            if (this.chainCd > 0) {
               --this.chainCd;
            }

            if (this.ringCd > 0) {
               --this.ringCd;
            }

            if (this.heavyCd > 0) {
               --this.heavyCd;
            }

            if (this.counterCd > 0 && this.skill != 10) {
               --this.counterCd;
            }

            if (this.retreatCd > 0) {
               --this.retreatCd;
            }

            float ratio = boss.getHealth() / Math.max(1.0F, boss.getMaxHealth());
            int want = ratio > 0.7F ? 1 : (ratio > 0.35F ? 2 : 3);
            if (want > boss.getPhase()) {
               this.enterPhase(boss, level, want);
            }

            ServerPlayer target = this.findTarget(boss);
            if (!this.openingDone) {
               this.openingDone = true;
               if (boss.getPhase() == 1 && target != null) {
                  Msg.important(target, "message.contract_spirit.hatred_phase1");
                  chat(target, "message.contract_spirit.hatred_phase1_line");
                  play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.WITHER_AMBIENT, 1.0F, 0.75F);
               }
            }

            if (boss.getPhase() >= 2) {
               this.tickDomain(boss, level);
            } else {
               this.domainCenter = null;
            }

            this.ambience(boss, level);
            this.tickShots(boss, level, target);
            this.tickHazards(boss, level, target);
            this.tickShadows(boss, level, target);
            if (this.counterQueued) {
               this.counterQueued = false;
               if (boss.getPhase() >= 3 && this.counterCd <= 0 && boss.getInvulnerableTicks() <= 0 && this.skill != 10 && target != null) {
                  this.startCounter(boss, level, target);
               }
            }

            if (target != null) {
               face(boss, target);
            }

            if (this.skill != 0) {
               this.tickSkill(boss, level, target);
            } else {
               if (boss.getPhase() == 2) {
                  if (!boss.isVeiled() && target != null && --this.veilDelay <= 0) {
                     boss.setVeiled(true);
                     play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.WARDEN_NEARBY_CLOSE, 0.4F, 1.3F);
                     level.sendParticles(ParticleTypes.SCULK_SOUL, boss.getX(), boss.getY() + 1.1, boss.getZ(), 16, 0.4, 0.8, 0.4, 0.03);
                  }
               } else if (boss.isVeiled()) {
                  boss.setVeiled(false);
               }

               if (boss.getInvulnerableTicks() <= 0) {
                  if (target == null) {
                     if (boss.isVeiled()) {
                        boss.setVeiled(false);
                     }

                     if (this.domainCenter != null && flatDist(boss.position(), this.domainCenter) > this.domainRadius - (double)1.5F) {
                        moveToward(boss, this.domainCenter, 0.12);
                     }

                  } else {
                     if (this.domainCenter != null) {
                        double dCenter = flatDist(boss.position(), this.domainCenter);
                        if (dCenter > this.domainRadius + (double)1.0F) {
                           moveToward(boss, this.domainCenter, 0.2);
                           if (this.cooldown < 20) {
                              this.cooldown = 20;
                           }

                           return;
                        }
                     }

                     boolean targetInArena = this.domainCenter == null || flatDistSqr(target.position(), this.domainCenter) <= (this.domainRadius + (double)6.0F) * (this.domainRadius + (double)6.0F);
                     if (!targetInArena) {
                        if (flatDist(boss.position(), this.domainCenter) > this.domainRadius - (double)2.0F) {
                           moveToward(boss, this.domainCenter, 0.14);
                        }

                        if (this.cooldown < 20) {
                           this.cooldown = 20;
                        }

                     } else {
                        if (this.cooldown > 0) {
                           --this.cooldown;
                        }

                        double dist = Math.sqrt(target.distanceToSqr(boss));
                        if (dist > (double)8.5F) {
                           moveToward(boss, target.position(), 0.17);
                        } else if (dist > (double)4.5F) {
                           moveToward(boss, target.position(), 0.13);
                        } else if (dist < 2.8 && this.retreatCd <= 0 && boss.getPhase() <= 2) {
                           retreat(boss, level, target);
                           this.retreatCd = 34;
                        }

                        if (this.cooldown <= 0) {
                           this.pickAndStart(boss, level, target, dist);
                        }

                     }
                  }
               }
            }
         }
      }
   }

   private void pickAndStart(HatredBossEntity boss, ServerLevel level, ServerPlayer target, double dist) {
      int phase = boss.getPhase();
      int[] opts = new int[10];
      int n = 0;
      if (dist <= 5.2) {
         opts[n++] = 1;
      }

      if (dist >= (double)3.0F && dist <= (double)28.0F) {
         opts[n++] = 2;
      }

      if (this.blinkCd <= 0 && dist >= (double)5.0F && dist <= (double)20.0F) {
         opts[n++] = 3;
      }

      if (phase == 1 && this.shadowCd <= 0 && this.shadows.size() < 2) {
         opts[n++] = 4;
      }

      if (phase >= 2) {
         if (this.hazardCd <= 0) {
            opts[n++] = 5;
         }

         if (this.chainCd <= 0 && dist >= (double)4.5F && dist <= (double)16.0F) {
            opts[n++] = 6;
         }

         if (phase == 2 && this.shadowCd <= 0 && this.shadows.isEmpty()) {
            opts[n++] = 7;
         }
      }

      if (phase >= 3) {
         if (this.heavyCd <= 0) {
            opts[n++] = 8;
         }

         if (this.ringCd <= 0 && dist <= (double)16.0F) {
            opts[n++] = 9;
         }
      }

      int pick;
      if (n == 0) {
         pick = dist <= (double)5.0F ? 1 : 2;
      } else {
         pick = opts[level.getRandom().nextInt(n)];
         if (n > 1 && pick == this.lastSkill) {
            pick = opts[level.getRandom().nextInt(n)];
         }
      }

      this.skill = pick;
      this.skillTicks = 0;
      this.var = 0;
      this.lastSkill = pick;
      if (boss.getPhase() == 2) {
         boss.setVeiled(false);
      }

      boss.setCharging(true);
      if (pick == 1) {
         this.var = phase == 2 ? 3 : (phase == 3 ? 2 : 1);
      }

      if (pick == 2) {
         this.var = phase >= 3 ? 2 : 1;
      }

      if (pick == 4 || pick == 7 || pick == 6 || pick == 9) {
         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.EVOKER_CAST_SPELL, 0.5F, 0.6F);
      }

   }

   private void startCounter(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      this.skill = 10;
      this.skillTicks = 0;
      this.var = 0;
      this.lastSkill = 10;
      this.counterCd = 150;
      boss.setInvulnerableTicks(20);
      boss.setVeiled(false);
      boss.setCharging(true);
      boss.setAbsorptionAmount(0.0F);
      Vec3 c = boss.position().add((double)0.0F, 1.1, (double)0.0F);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 30, 0.6, 0.9, 0.6, 0.05);
      level.sendParticles(DARK_DUST, c.x, c.y, c.z, 30, 0.8, 0.9, 0.8, 0.2);
      play(level, c.x, c.y, c.z, SoundEvents.SHIELD_BLOCK, 1.0F, 0.7F);
      play(level, c.x, c.y, c.z, SoundEvents.WITHER_HURT, 0.6F, 0.5F);
      Msg.important(target, "message.contract_spirit.hatred_counter");
   }

   private void finishSkill(HatredBossEntity boss, int cd) {
      this.skill = 0;
      this.skillTicks = 0;
      this.var = 0;
      this.cooldown = Math.max(4, cd);
      boss.setCharging(false);
      if (boss.getPhase() == 2) {
         boss.setVeiled(false);
         this.veilDelay = 25;
      }

   }

   private int phaseCooldown(HatredBossEntity boss) {
      int phase = boss.getPhase();
      if (phase <= 1) {
         return 34;
      } else if (phase == 2) {
         return 28;
      } else {
         float ratio = boss.getHealth() / Math.max(1.0F, boss.getMaxHealth());
         float k = 0.55F + 0.45F * Math.max(0.0F, Math.min(1.0F, ratio / 0.35F));
         return Math.max(10, (int)(22.0F * k));
      }
   }

   private void tickSkill(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      ++this.skillTicks;
      int phase = boss.getPhase();
      switch (this.skill) {
         case 1 -> this.tickMelee(boss, level, target, phase);
         case 2 -> this.tickBlades(boss, level, target, phase);
         case 3 -> this.tickBlink(boss, level, target, phase);
         case 4 -> this.tickShadowsSkill(boss, level, target, phase);
         case 5 -> this.tickGround(boss, level, target, phase);
         case 6 -> this.tickChain(boss, level, target, phase);
         case 7 -> this.tickEncircle(boss, level, target, phase);
         case 8 -> this.tickCombo(boss, level, target, phase);
         case 9 -> this.tickRing(boss, level, target, phase);
         case 10 -> this.tickCounter(boss, level, target, phase);
         default -> this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickMelee(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      int slashes = Math.max(1, this.var);
      int cycle = phase >= 3 ? 10 : 12;
      int t = (this.skillTicks - 1) % cycle;
      if (t == 0) {
         if (target != null) {
            face(boss, target);
         }

         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.45F, 0.7F);
         level.sendParticles(ParticleTypes.SMOKE, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), 4, 0.3, 0.4, 0.3, 0.01);
      }

      if (t == cycle - 4) {
         if (target != null) {
            face(boss, target);
            if (inFront(boss, target, 4.3)) {
               hitPlayer(level, target, boss, 5.0F + (float)phase, true);
            }
         }

         slashParticles(boss, level);
         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.95F, 0.6F);
      }

      if (this.skillTicks >= slashes * cycle) {
         this.finishSkill(boss, this.phaseCooldown(boss) - (slashes > 1 ? 4 : 0));
      }

   }

   private void tickBlades(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (target != null) {
         face(boss, target);
      }

      if (this.skillTicks == 1) {
         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.WITHER_SHOOT, 0.7F, 1.5F);
      }

      if (this.skillTicks == 12) {
         if (target != null) {
            face(boss, target);
            int count = 2 + phase;
            Vec3 origin = boss.getEyePosition();
            Vec3 aim = target.getEyePosition().subtract(origin);
            if (aim.lengthSqr() < 1.0E-4) {
               aim = boss.getLookAngle();
            }

            Vec3 dir0 = aim.normalize();
            double step = Math.toRadians((double)7.0F);

            for(int i = 0; i < count; ++i) {
               double ang = step * ((double)i - (double)(count - 1) / (double)2.0F);
               double cos = Math.cos(ang);
               double sin = Math.sin(ang);
               Vec3 dir = (new Vec3(dir0.x * cos - dir0.z * sin, dir0.y, dir0.x * sin + dir0.z * cos)).normalize();
               Shot s = new Shot();
               s.pos = origin.add(dir.scale(0.9));
               s.dir = dir;
               s.speed = 0.72;
               s.life = 46;
               s.damage = 3.0F + (float)phase;
               s.kind = 0;
               this.shots.add(s);
            }

            play(level, origin.x, origin.y, origin.z, SoundEvents.WITHER_SHOOT, 0.9F, 1.25F);
            level.sendParticles(DARK_DUST, origin.x, origin.y, origin.z, 24, 0.4, 0.4, 0.4, 0.2);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z, 10, 0.3, 0.3, 0.3, 0.05);
         }

         --this.var;
         if (this.var <= 0) {
            this.finishSkill(boss, this.phaseCooldown(boss) + 4);
         } else {
            this.skillTicks = 6;
         }
      }

   }

   private void tickBlink(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (this.skillTicks != 1 || target != null && this.doBlink(boss, level, target)) {
         if (target != null) {
            face(boss, target);
         }

         if (this.skillTicks == 8) {
            if (target != null) {
               face(boss, target);
               if (inFront(boss, target, 4.2)) {
                  hitPlayer(level, target, boss, 4.0F + (float)phase, true);
               }
            }

            slashParticles(boss, level);
            play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.95F, 0.65F);
            this.blinkCd = phase >= 2 ? 90 : 110;
            this.finishSkill(boss, this.phaseCooldown(boss));
         }

      } else {
         this.blinkCd = 30;
         this.finishSkill(boss, 30);
      }
   }

   private boolean doBlink(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      double yawRad = Math.toRadians((double)target.getYRot());
      double fx = -Math.sin(yawRad);
      double fz = Math.cos(yawRad);
      double baseAng = Math.atan2(fz, fx) + (level.getRandom().nextBoolean() ? (Math.PI / 2D) : (-Math.PI / 2D));
      double[] offs = new double[]{(double)0.0F, 0.45, -0.45, 0.9, -0.9, 1.35, -1.35};
      Vec3 old = boss.position();

      for(double off : offs) {
         double a = baseAng + off;
         Vec3 spot = findGround(level, target.getX() + Math.cos(a) * 2.7, target.getY(), target.getZ() + Math.sin(a) * 2.7, 2, 2, 4);
         if (spot != null) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, old.x, old.y + (double)1.0F, old.z, 14, 0.4, 0.8, 0.4, 0.03);
            level.sendParticles(ParticleTypes.SCULK_SOUL, old.x, old.y + (double)1.0F, old.z, 16, 0.4, 0.8, 0.4, 0.05);
            boss.moveTo(spot.x, spot.y, spot.z, yawTo(boss, target), 0.0F);
            boss.setDeltaMovement(Vec3.ZERO);
            face(boss, target);
            level.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + (double)1.0F, spot.z, 16, 0.4, 0.8, 0.4, 0.03);
            level.sendParticles(ParticleTypes.SOUL, spot.x, spot.y + (double)1.0F, spot.z, 12, 0.4, 0.8, 0.4, 0.05);
            level.sendParticles(DARK_DUST, spot.x, spot.y + (double)1.0F, spot.z, 20, (double)0.5F, 0.9, (double)0.5F, 0.1);
            play(level, spot.x, spot.y + (double)1.0F, spot.z, SoundEvents.ENDERMAN_TELEPORT, 0.75F, 0.5F);
            play(level, spot.x, spot.y + (double)1.0F, spot.z, SoundEvents.WITHER_SHOOT, 0.5F, 1.4F);
            return true;
         }
      }

      return false;
   }

   private void tickShadowsSkill(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (this.skillTicks == 1) {
         if (target != null) {
            this.spawnShadowsRing(level, target, phase == 1 ? 2 : 3, 4.3, 48, 2.5F + (float)phase, true);
         }

         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, 0.85F, 0.6F);
         level.sendParticles(DARK_DUST, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), 20, 0.8, (double)1.0F, 0.8, 0.1);
      }

      if (this.skillTicks >= 16) {
         this.shadowCd = 140;
         this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickGround(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (target != null) {
         face(boss, target);
      }

      if (this.skillTicks == 1 && target != null) {
         play(level, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_STEP, 0.9F, 0.6F);
      }

      if (this.skillTicks == 14) {
         if (target != null) {
            Vec3 spot = findGround(level, target.getX(), target.getY(), target.getZ(), 1, 2, 5);
            if (spot == null) {
               spot = target.position();
            }

            if (this.hazards.size() >= 4) {
               this.hazards.remove(0);
            }

            Hazard h = new Hazard();
            h.pos = spot;
            h.radius = 2.6;
            h.life = 80;
            h.age = 0;
            h.damage = 2.0F;
            this.hazards.add(h);
            play(level, spot.x, spot.y + 0.2, spot.z, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.5F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, spot.x, spot.y + 0.2, spot.z, 14, 1.6, 0.1, 1.6, 0.01);
            level.sendParticles(DARK_DUST, spot.x, spot.y + 0.1, spot.z, 30, 2.2, 0.1, 2.2, (double)0.0F);
         }

         this.hazardCd = 90;
         this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickChain(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (this.skillTicks <= 20) {
         if (target != null) {
            face(boss, target);
            Vec3 a = boss.getEyePosition();
            Vec3 b = target.getPosition(1.0F);
            drawLine(level, a, b, 0.8);
            if (this.skillTicks % 2 == 0) {
               play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.CHAIN_HIT, 0.55F, 0.7F);
            }
         }

         if (this.skillTicks == 20) {
            if (target != null && target.distanceToSqr(boss) <= (double)256.0F) {
               hitPlayer(level, target, boss, 2.0F, false);
               Vec3 toBoss = new Vec3(boss.getX() - target.getX(), (double)0.0F, boss.getZ() - target.getZ());
               if (toBoss.lengthSqr() > 1.0E-4) {
                  toBoss = toBoss.normalize();
                  target.setDeltaMovement(toBoss.x * 1.3, (double)0.25F, toBoss.z * 1.3);
                  target.hurtMarked = true;
               }

               play(level, target.getX(), target.getY() + (double)1.0F, target.getZ(), SoundEvents.CHAIN_BREAK, 0.9F, 0.8F);
               drawLine(level, boss.getEyePosition(), target.getPosition(1.0F), 1.4);
            } else {
               this.chainCd = 60;
               this.finishSkill(boss, this.phaseCooldown(boss));
            }
         }

      } else {
         if (target != null) {
            face(boss, target);
         }

         if (this.skillTicks == 30) {
            if (target != null && target.distanceToSqr(boss) <= (double)20.25F) {
               hitPlayer(level, target, boss, 8.0F + (float)phase, true);
            }

            slashParticles(boss, level);
            play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.55F);
            this.chainCd = 120;
            this.finishSkill(boss, this.phaseCooldown(boss));
         }

      }
   }

   private void tickEncircle(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (this.skillTicks == 1) {
         if (target != null) {
            this.spawnShadowsRing(level, target, 4, 3.2, 34, 3.0F + (float)phase, false);
         }

         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, 0.9F, 0.55F);
      }

      if (this.skillTicks >= 20) {
         this.shadowCd = 190;
         this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickCombo(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      int strikes = 5;
      int cycle = 6;
      int t = (this.skillTicks - 1) % cycle;
      if (t == 0 && target != null) {
         face(boss, target);
         double d = Math.sqrt(target.distanceToSqr(boss));
         if (d > 3.6) {
            Vec3 flat = new Vec3(target.getX() - boss.getX(), (double)0.0F, target.getZ() - boss.getZ());
            if (flat.lengthSqr() > 1.0E-4) {
               flat = flat.normalize();
               double dash = Math.min(2.4, d - (double)3.0F);
               Vec3 np = boss.position().add(flat.scale(dash));
               if (level.noCollision(boss, boss.getBoundingBox().move(np.subtract(boss.position())))) {
                  Vec3 old = boss.position();
                  boss.moveTo(np.x, np.y, np.z, boss.getYRot(), 0.0F);
                  level.sendParticles(ParticleTypes.LARGE_SMOKE, old.x, old.y + (double)1.0F, old.z, 6, 0.2, (double)0.5F, 0.2, 0.01);
               }
            }
         }

         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.WARDEN_HEARTBEAT, 0.7F, 1.3F);
      }

      if (t == 4 && target != null) {
         face(boss, target);
         if (inFront(boss, target, 4.2)) {
            hitPlayer(level, target, boss, 4.5F + (float)phase, true);
         }

         slashParticles(boss, level);
         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.95F, 0.5F);
         level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), 6, 0.3, (double)0.5F, 0.3, 0.02);
      }

      if (this.skillTicks >= strikes * cycle) {
         float hp = boss.getHealth();
         float self = Math.max(0.5F, boss.getMaxHealth() * 0.01F);
         if (hp - self >= 1.0F) {
            boss.setHealth(hp - self);
         }

         Vec3 c = boss.position().add((double)0.0F, 1.1, (double)0.0F);
         level.sendParticles(DARK_DUST, c.x, c.y, c.z, 24, 0.6, 0.9, 0.6, 0.15);
         play(level, c.x, c.y, c.z, SoundEvents.WITHER_HURT, 0.6F, 1.35F);
         this.heavyCd = 170;
         this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickRing(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      if (target != null) {
         face(boss, target);
      }

      if (this.skillTicks == 1) {
         play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.EVOKER_CAST_SPELL, 0.9F, 0.7F);
      }

      if (this.skillTicks == 15) {
         int n = 26;
         double gap = level.getRandom().nextDouble() * Math.PI * (double)2.0F;
         Vec3 c = boss.position().add((double)0.0F, (double)1.0F, (double)0.0F);

         for(int i = 0; i < n; ++i) {
            double a = (Math.PI * 2D) * (double)i / (double)n;
            if (!(Math.abs(angleDelta(a, gap)) <= 0.28)) {
               Shot s = new Shot();
               s.dir = new Vec3(Math.cos(a), (double)0.0F, Math.sin(a));
               s.pos = c.add(s.dir.scale(1.2));
               s.speed = 0.55;
               s.life = 50;
               s.damage = 6.0F;
               s.kind = 1;
               this.shots.add(s);
            }
         }

         play(level, c.x, c.y, c.z, SoundEvents.WITHER_SHOOT, 1.0F, 0.6F);
         level.sendParticles(DARK_DUST, c.x, c.y, c.z, 60, 1.4, 0.2, 1.4, 0.2);
         this.ringCd = 150;
         this.finishSkill(boss, this.phaseCooldown(boss));
      }

   }

   private void tickCounter(HatredBossEntity boss, ServerLevel level, ServerPlayer target, int phase) {
      Vec3 c = boss.position().add((double)0.0F, 1.1, (double)0.0F);
      if (this.skillTicks < 20 && this.skillTicks % 2 == 0) {
         level.sendParticles(DARK_DUST, c.x, c.y, c.z, 4, (double)0.5F, 0.9, (double)0.5F, 0.05);
         level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 0.1, boss.getZ(), 2, (double)0.5F, 0.05, (double)0.5F, (double)0.0F);
      }

      if (this.skillTicks >= 20) {
         if (target != null) {
            face(boss, target);
            if (target.distanceToSqr(boss) <= (double)25.0F) {
               hitPlayer(level, target, boss, 8.0F + (float)phase, false);
               Vec3 push = target.position().subtract(boss.position());
               Vec3 flat = new Vec3(push.x, (double)0.0F, push.z);
               if (flat.lengthSqr() > 1.0E-4) {
                  flat = flat.normalize();
                  target.setDeltaMovement(flat.x * 1.05, 0.32, flat.z * 1.05);
                  target.hurtMarked = true;
               }
            }
         }

         level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
         level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 50, (double)2.5F, 0.6, (double)2.5F, 0.15);
         level.sendParticles(DARK_DUST, c.x, c.y, c.z, 60, (double)3.5F, 0.6, (double)3.5F, 0.2);
         level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 20, (double)2.5F, (double)0.5F, (double)2.5F, 0.05);
         play(level, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.1F);
         play(level, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, 0.5F, 1.4F);
         this.finishSkill(boss, this.phaseCooldown(boss) + 6);
      }

   }

   private void tickShots(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      if (!this.shots.isEmpty()) {
         Iterator<Shot> it = this.shots.iterator();
         if (target != null) {
            double var10000 = target.getY() + (double)1.0F;
         } else {
            double var8 = (double)0.0F;
         }

         while(it.hasNext()) {
            Shot s = (Shot)it.next();
            --s.life;
            if (s.life <= 0) {
               it.remove();
            } else {
               s.pos = s.pos.add(s.dir.scale(s.speed));
               s.traveled += s.speed;
               if (level.getBlockState(BlockPos.containing(s.pos)).blocksMotion()) {
                  level.sendParticles(ParticleTypes.SMOKE, s.pos.x, s.pos.y, s.pos.z, 5, 0.1, 0.1, 0.1, 0.01);
                  level.sendParticles(DARK_DUST, s.pos.x, s.pos.y, s.pos.z, 8, 0.2, 0.2, 0.2, 0.05);
                  it.remove();
               } else {
                  level.sendParticles(s.kind == 0 ? DARK_DUST : PALE_DUST, s.pos.x, s.pos.y, s.pos.z, 2, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, s.pos.x, s.pos.y, s.pos.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                  if (target != null && target.isAlive() && !target.isCreative() && !target.isSpectator() && target.getBoundingBox().inflate(0.35).contains(s.pos)) {
                     hitPlayer(level, target, boss, s.damage, false);
                     level.sendParticles(DARK_DUST, s.pos.x, s.pos.y, s.pos.z, 14, 0.3, 0.3, 0.3, 0.1);
                     level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, s.pos.x, s.pos.y, s.pos.z, 8, 0.2, 0.2, 0.2, 0.05);
                     play(level, s.pos.x, s.pos.y, s.pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.2F);
                     it.remove();
                  }
               }
            }
         }

      }
   }

   private void tickHazards(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      if (!this.hazards.isEmpty()) {
         Iterator<Hazard> it = this.hazards.iterator();

         while(it.hasNext()) {
            Hazard h = (Hazard)it.next();
            ++h.age;
            if (h.age % 4 == 0) {
               for(int i = 0; i < 16; ++i) {
                  double a = (Math.PI * 2D) * (double)i / (double)16.0F;
                  double r1 = h.radius;
                  level.sendParticles(DARK_DUST, h.pos.x + Math.cos(a) * r1, h.pos.y + 0.05, h.pos.z + Math.sin(a) * r1, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                  double r2 = h.radius * 0.55;
                  level.sendParticles(PALE_DUST, h.pos.x + Math.cos(a + 0.4) * r2, h.pos.y + 0.05, h.pos.z + Math.sin(a + 0.4) * r2, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
               }

               level.sendParticles(ParticleTypes.LARGE_SMOKE, h.pos.x, h.pos.y + 0.2, h.pos.z, 2, h.radius * (double)0.5F, 0.05, h.radius * (double)0.5F, 0.01);
            }

            if (h.age % 10 == 0 && target != null && target.isAlive() && !target.isCreative() && !target.isSpectator()) {
               double dx = target.getX() - h.pos.x;
               double dz = target.getZ() - h.pos.z;
               if (dx * dx + dz * dz <= (h.radius + 0.3) * (h.radius + 0.3) && Math.abs(target.getY() - h.pos.y) <= (double)2.5F) {
                  hitPlayer(level, target, boss, h.damage, false);
                  target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 20));
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 0.2, target.getZ(), 10, 0.4, 0.2, 0.4, 0.05);
               }
            }

            if (h.age >= h.life) {
               it.remove();
            }
         }

      }
   }

   private void tickShadows(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      if (!this.shadows.isEmpty()) {
         Iterator<Shadow> it = this.shadows.iterator();

         while(it.hasNext()) {
            Shadow s = (Shadow)it.next();
            ++s.age;
            if (s.age % 5 == 0) {
               double yOff = 0.2 + (double)(s.age % 20) / (double)20.0F * 1.6;
               level.sendParticles(ParticleTypes.SCULK_SOUL, s.pos.x, s.pos.y + yOff, s.pos.z, 2, 0.15, 0.15, 0.15, 0.01);
               level.sendParticles(DARK_DUST, s.pos.x, s.pos.y + (double)1.0F, s.pos.z, 3, (double)0.25F, 0.6, (double)0.25F, 0.02);
               if (s.age % 10 == 0) {
                  level.sendParticles(ParticleTypes.SMOKE, s.pos.x, s.pos.y + 0.1, s.pos.z, 2, 0.2, 0.05, 0.2, (double)0.0F);
               }
            }

            if (!s.struck && s.age >= s.attackDelay) {
               s.struck = true;
               boolean hit = false;
               if (target != null && target.isAlive() && !target.isCreative() && !target.isSpectator()) {
                  double dx = target.getX() - s.pos.x;
                  double dz = target.getZ() - s.pos.z;
                  if (dx * dx + dz * dz <= s.range * s.range && Math.abs(target.getY() - s.pos.y) <= (double)3.0F) {
                     hitPlayer(level, target, boss, s.damage, true);
                     hit = true;
                  }
               }

               Vec3 dir = target != null ? new Vec3(target.getX() - s.pos.x, (double)0.0F, target.getZ() - s.pos.z) : new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
               if (dir.lengthSqr() < 1.0E-4) {
                  dir = new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
               }

               dir = dir.normalize();
               Vec3 side = new Vec3(-dir.z, (double)0.0F, dir.x);
               Vec3 base = s.pos.add((double)0.0F, 1.1, (double)0.0F).add(dir.scale(0.9));

               for(int i = -2; i <= 2; ++i) {
                  Vec3 p = base.add(side.scale((double)i * 0.4));
                  level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                  level.sendParticles(DARK_DUST, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, (double)0.0F);
               }

               level.sendParticles(ParticleTypes.SMOKE, s.pos.x, s.pos.y + (double)1.0F, s.pos.z, 8, 0.3, 0.6, 0.3, 0.02);
               play(level, s.pos.x, s.pos.y + (double)1.0F, s.pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.35F);
               if (s.age >= s.life || s.age >= s.attackDelay + 8) {
                  it.remove();
               }
            } else if (s.age >= s.life) {
               it.remove();
            }
         }

      }
   }

   private void tickDomain(HatredBossEntity boss, ServerLevel level) {
      if (this.domainCenter == null) {
         this.domainCenter = boss.position();
         this.domainTicks = 0;
      }

      this.domainRadius = (double)18.0F;
      ++this.domainTicks;
      if (this.domainTicks % 20 == 0) {
         boolean inside = flatDistSqr(boss.position(), this.domainCenter) < this.domainRadius * this.domainRadius;
         if (inside && boss.getHealth() < boss.getMaxHealth() && boss.getAbsorptionAmount() < 30.0F) {
            boss.setAbsorptionAmount(Math.min(30.0F, boss.getAbsorptionAmount() + 1.0F));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 1.2, boss.getZ(), 3, 0.4, 0.6, 0.4, 0.02);
         }
      }

      if (this.domainTicks % 4 == 0) {
         int n = 30;
         double rot = (double)this.domainTicks * 0.006;

         for(int i = 0; i < n; ++i) {
            double a = (Math.PI * 2D) * (double)i / (double)n + rot;
            double px = this.domainCenter.x + Math.cos(a) * this.domainRadius;
            double pz = this.domainCenter.z + Math.sin(a) * this.domainRadius;
            level.sendParticles(DARK_DUST, px, this.domainCenter.y + 0.3, pz, 1, (double)0.0F, 0.05, (double)0.0F, (double)0.0F);
            if (i % 5 == 0) {
               level.sendParticles(ParticleTypes.SOUL, px, this.domainCenter.y + (double)0.5F, pz, 1, (double)0.0F, 0.3, (double)0.0F, 0.01);
            }
         }
      }

      if (this.domainTicks % 10 == 0) {
         for(int k = 0; k < 6; ++k) {
            double a = level.getRandom().nextDouble() * Math.PI * (double)2.0F;
            double r = Math.sqrt(level.getRandom().nextDouble()) * this.domainRadius;
            double px = this.domainCenter.x + Math.cos(a) * r;
            double pz = this.domainCenter.z + Math.sin(a) * r;
            double py = this.domainCenter.y + 0.2 + level.getRandom().nextDouble() * 1.2;
            level.sendParticles(level.getRandom().nextBoolean() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, px, py, pz, 1, 0.1, 0.05, 0.1, (double)0.0F);
            level.sendParticles(DARK_DUST, px, py, pz, 1, 0.2, 0.1, 0.2, (double)0.0F);
         }
      }

   }

   private void ambience(HatredBossEntity boss, ServerLevel level) {
      if (++this.ambienceTicks % 4 == 0) {
         Vec3 c = boss.position().add((double)0.0F, 1.1, (double)0.0F);
         int phase = boss.getPhase();
         level.sendParticles(DARK_DUST, c.x, c.y, c.z, 3, (double)0.5F, 0.9, (double)0.5F, 0.02);
         level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 0.1, boss.getZ(), 1, (double)0.5F, 0.05, (double)0.5F, 0.005);
         if (boss.isVeiled()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y, c.z, 2, 0.4, 0.8, 0.4, 0.02);
         } else if (boss.isCharging()) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 2, 0.4, 0.8, 0.4, 0.01);
         }

         if (phase >= 3) {
            level.sendParticles(DARK_DUST, boss.getX(), boss.getY() + 0.15, boss.getZ(), 2, 0.6, 0.05, 0.6, (double)0.0F);
            if (this.ambienceTicks % 16 == 0) {
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 0.2, boss.getZ(), 4, (double)0.5F, 0.1, (double)0.5F, (double)0.0F);
            }
         }

         if (this.ambienceTicks % 220 == 0) {
            play(level, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), phase >= 3 ? SoundEvents.WARDEN_AMBIENT : SoundEvents.WITHER_AMBIENT, 0.55F, 0.7F);
         }

      }
   }

   public static Vec3 findGround(ServerLevel level, double x, double y, double z, int height, int up, int down) {
      BlockPos base = BlockPos.containing(x, y, z);

      for(int dy = up; dy >= -down; --dy) {
         BlockPos p = base.above(dy);
         if (level.isInWorldBounds(p) && level.isInWorldBounds(p.above(Math.max(0, height - 1))) && level.getBlockState(p.below()).blocksMotion() && level.getBlockState(p.below()).getFluidState().isEmpty()) {
            boolean ok = true;

            for(int h = 0; h < height; ++h) {
               BlockPos q = p.above(h);
               BlockState st = level.getBlockState(q);
               if (!st.getFluidState().isEmpty()) {
                  ok = false;
                  break;
               }

               if (!st.isAir() && !st.getCollisionShape(level, q).isEmpty()) {
                  ok = false;
                  break;
               }
            }

            if (ok) {
               return new Vec3((double)p.getX() + (double)0.5F, (double)p.getY(), (double)p.getZ() + (double)0.5F);
            }
         }
      }

      return null;
   }

   private void spawnShadowsRing(ServerLevel level, ServerPlayer target, int count, double radius, int delay, float dmg, boolean random) {
      double base = level.getRandom().nextDouble() * Math.PI * (double)2.0F;

      for(int i = 0; i < count && this.shadows.size() < 4; ++i) {
         double a = random ? base + (double)i * Math.PI * (double)2.0F / (double)count + (level.getRandom().nextDouble() - (double)0.5F) * 0.6 : base + (double)i * Math.PI * (double)2.0F / (double)count;
         Vec3 spot = findGround(level, target.getX() + Math.cos(a) * radius, target.getY(), target.getZ() + Math.sin(a) * radius, 2, 2, 4);
         if (spot == null) {
            spot = findGround(level, target.getX() + Math.cos(a) * (radius - (double)1.0F), target.getY(), target.getZ() + Math.sin(a) * (radius - (double)1.0F), 2, 2, 4);
         }

         if (spot != null) {
            Shadow s = new Shadow();
            s.pos = spot;
            s.attackDelay = delay;
            s.life = delay + 55;
            s.age = 0;
            s.range = 2.8;
            s.damage = dmg;
            s.struck = false;
            this.shadows.add(s);
            level.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + (double)1.0F, spot.z, 14, 0.3, 0.7, 0.3, 0.02);
            level.sendParticles(ParticleTypes.SCULK_SOUL, spot.x, spot.y + (double)1.0F, spot.z, 10, 0.3, 0.7, 0.3, 0.04);
         }
      }

   }

   private static void retreat(HatredBossEntity boss, ServerLevel level, ServerPlayer target) {
      Vec3 away = boss.position().subtract(target.position());
      Vec3 flat = new Vec3(away.x, (double)0.0F, away.z);
      if (flat.lengthSqr() < 1.0E-4) {
         flat = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
      }

      flat = flat.normalize();
      Vec3 spot = findGround(level, boss.getX() + flat.x * (double)3.0F, boss.getY(), boss.getZ() + flat.z * (double)3.0F, 2, 2, 4);
      if (spot != null) {
         Vec3 old = boss.position();
         level.sendParticles(ParticleTypes.LARGE_SMOKE, old.x, old.y + (double)1.0F, old.z, 10, 0.3, 0.6, 0.3, 0.02);
         boss.moveTo(spot.x, spot.y, spot.z, boss.getYRot(), 0.0F);
         boss.setDeltaMovement(Vec3.ZERO);
         level.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + (double)1.0F, spot.z, 14, 0.4, 0.7, 0.4, 0.02);
         level.sendParticles(DARK_DUST, spot.x, spot.y + (double)1.0F, spot.z, 12, 0.4, 0.8, 0.4, 0.05);
      }
   }

   private static void moveToward(HatredBossEntity boss, Vec3 dest, double speed) {
      Vec3 d = new Vec3(dest.x - boss.getX(), (double)0.0F, dest.z - boss.getZ());
      double len = d.length();
      if (!(len < 0.001)) {
         Vec3 v = d.scale(speed / len);
         boss.setDeltaMovement(v.x, boss.getDeltaMovement().y, v.z);
      }
   }

   private static void face(HatredBossEntity boss, ServerPlayer target) {
      boss.setYRot(yawTo(boss, target));
      boss.setYHeadRot(boss.getYRot());
      boss.setYBodyRot(boss.getYRot());
      double dx = target.getX() - boss.getX();
      double dz = target.getZ() - boss.getZ();
      double dy = target.getEyeY() - boss.getEyeY();
      double dist = Math.sqrt(dx * dx + dz * dz);
      float pitch = (float)(-(Math.atan2(dy, Math.max(0.01, dist)) * (180D / Math.PI)));
      boss.setXRot(Math.max(-40.0F, Math.min(40.0F, pitch)));
   }

   private static float yawTo(HatredBossEntity boss, ServerPlayer target) {
      double dx = target.getX() - boss.getX();
      double dz = target.getZ() - boss.getZ();
      return (float)(Math.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
   }

   private static boolean inFront(HatredBossEntity boss, ServerPlayer target, double range) {
      if (target.distanceToSqr(boss) > range * range) {
         return false;
      } else {
         Vec3 look = boss.getLookAngle();
         Vec3 to = target.position().subtract(boss.position());
         double fl = Math.sqrt(look.x * look.x + look.z * look.z);
         double tl = Math.sqrt(to.x * to.x + to.z * to.z);
         if (!(fl < 0.001) && !(tl < 0.001)) {
            double dot = (look.x * to.x + look.z * to.z) / (fl * tl);
            return dot >= -0.05;
         } else {
            return true;
         }
      }
   }

   private static void hitPlayer(ServerLevel level, ServerPlayer target, HatredBossEntity boss, float dmg, boolean addMark) {
      if (target != null && target.isAlive() && !target.isCreative() && !target.isSpectator() && !target.isDeadOrDying()) {
         target.hurt(boss.damageSources().mobAttack(boss), dmg);
         if (addMark) {
            HatredBossManager.addMark(target, 1);
         }

      }
   }

   private static void slashParticles(HatredBossEntity boss, ServerLevel level) {
      Vec3 look = boss.getLookAngle();
      Vec3 flat = new Vec3(look.x, (double)0.0F, look.z);
      if (flat.lengthSqr() < 1.0E-4) {
         flat = new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
      }

      flat = flat.normalize();
      Vec3 side = new Vec3(-flat.z, (double)0.0F, flat.x);
      Vec3 base = boss.position().add((double)0.0F, 1.3, (double)0.0F).add(flat.scale(1.2));

      for(int i = -3; i <= 3; ++i) {
         Vec3 p = base.add(side.scale((double)i * 0.45)).add(flat.scale(0.8 - (double)Math.abs(i) * 0.15));
         level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
         level.sendParticles(DARK_DUST, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, (double)0.0F);
         level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, (double)0.0F);
      }

   }

   private static void drawLine(ServerLevel level, Vec3 a, Vec3 b, double density) {
      Vec3 d = b.subtract(a);
      double len = d.length();
      if (!(len < 0.001)) {
         int n = Math.min(40, (int)(len * density));

         for(int i = 0; i <= n; ++i) {
            Vec3 p = a.add(d.scale((double)i / (double)Math.max(1, n)));
            level.sendParticles(DARK_DUST, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            if (i % 3 == 0) {
               level.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
            }
         }

      }
   }

   private static double flatDist(Vec3 a, Vec3 b) {
      double dx = a.x - b.x;
      double dz = a.z - b.z;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static double flatDistSqr(Vec3 a, Vec3 b) {
      double dx = a.x - b.x;
      double dz = a.z - b.z;
      return dx * dx + dz * dz;
   }

   private static double angleDelta(double a, double b) {
      double d = (a - b) % (Math.PI * 2D);
      if (d > Math.PI) {
         d -= (Math.PI * 2D);
      }

      if (d < -Math.PI) {
         d += (Math.PI * 2D);
      }

      return d;
   }

   private static void play(ServerLevel level, double x, double y, double z, SoundEvent sound, float vol, float pitch) {
      level.playSound((Player)null, x, y, z, sound, SoundSource.HOSTILE, vol, pitch);
   }

   private static void chat(ServerPlayer player, String key) {
      if (player != null) {
         player.sendSystemMessage(Component.translatable(key).withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC}));
      }
   }

   public static final class Shot {
      public Vec3 pos;
      public Vec3 dir;
      public double speed;
      public int life;
      public float damage;
      public int kind;
      double traveled;

      public Shot() {
      }
   }

   public static final class Hazard {
      public Vec3 pos;
      public double radius;
      public int life;
      public int age;
      public float damage;

      public Hazard() {
      }
   }

   public static final class Shadow {
      public Vec3 pos;
      public int attackDelay;
      public int life;
      public int age;
      public double range;
      public float damage;
      public boolean struck;

      public Shadow() {
      }
   }
}
