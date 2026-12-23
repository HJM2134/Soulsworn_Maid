package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.tetra.registration.ModItems;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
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
public final class SpiritBlessingHandler {
   private static final float[] INCOMING = new float[]{1.0F, 0.97F, 0.9F, 0.82F, 0.75F, 0.68F};
   private static final float[] OUTGOING = new float[]{1.0F, 1.05F, 1.15F, 1.3F, 1.45F, 1.7F};
   private static final String K_HOLD_BLADE = "cti_hold_blade";
   private static final String K_HOLD_DIM = "cti_hold_dim";
   private static final String K_GUARD_ACC = "cti_guard_acc";
   private static final String K_SOUL_ACC = "cti_soul_acc";

   private SpiritBlessingHandler() {
   }

   public static boolean hasBoundMaid(IContractWeapon cw) {
      if (cw == null) {
         return false;
      } else {
         return !cw.getStoredMaidData().isEmpty() || cw.isRealMaidOut() || cw.getBoundMaidUuid() != null;
      }
   }

   public static boolean isBoundMaidPresent(ServerPlayer player, IContractWeapon cw) {
      if (player != null && cw != null && cw.isRealMaidOut()) {
         UUID id = cw.getDeployedMaidUuid();
         if (id == null) {
            id = cw.getBoundMaidUuid();
         }

         if (id == null) {
            return false;
         } else {
            Entity e = player.serverLevel().getEntity(id);
            if (e instanceof LivingEntity) {
               LivingEntity le = (LivingEntity)e;
               if (le.isAlive()) {
                  return le.distanceToSqr(player) <= (double)16384.0F;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static void tickHoldExp(ServerPlayer player) {
      CompoundTag pd = player.getPersistentData();
      IContractWeapon cw = heldSpirit(player);
      String dim = player.level().dimension().location().toString();
      if (cw != null && cw.getSpiritLevel() > 0) {
         String id = cw.ensureWeaponId();
         if (!dim.equals(pd.getString("cti_hold_dim")) || !id.equals(pd.getString("cti_hold_blade"))) {
            pd.putString("cti_hold_dim", dim);
            pd.putString("cti_hold_blade", id);
            pd.putInt("cti_guard_acc", 0);
            pd.putInt("cti_soul_acc", 0);
         }

         if (isNight(player)) {
            int acc = pd.getInt("cti_guard_acc") + 1;
            if (acc >= 600) {
               acc -= 600;
               cw.addExpGuard(1);
            }

            pd.putInt("cti_guard_acc", acc);
         } else {
            pd.putInt("cti_guard_acc", 0);
         }

         if (isBoundMaidPresent(player, cw)) {
            int acc = pd.getInt("cti_soul_acc") + 1;
            if (acc >= 600) {
               acc -= 600;
               cw.addExpSoul(1);
            }

            pd.putInt("cti_soul_acc", acc);
         } else {
            pd.putInt("cti_soul_acc", 0);
         }

      } else {
         pd.putInt("cti_guard_acc", 0);
         pd.putInt("cti_soul_acc", 0);
         pd.remove("cti_hold_blade");
      }
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         CompoundTag pd = player.getPersistentData();
         pd.remove("cti_hold_blade");
         pd.remove("cti_hold_dim");
         pd.putInt("cti_guard_acc", 0);
         pd.putInt("cti_soul_acc", 0);
      }
   }

   private static IContractWeapon heldSpirit(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return SpiritPresence.hasMaidInside(cw) ? cw : null;
      } else {
         return null;
      }
   }

   private static boolean isNight(ServerPlayer player) {
      long t = player.level().getDayTime() % 24000L;
      return t >= 13000L && t < 23000L;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getEntity() != player) {
               IContractWeapon cw = heldSpirit(player);
               if (cw != null) {
                  int lvl = cw.getSpiritLevel();
                  if (lvl > 0) {
                     double mult = (double)INCOMING[lvl];
                     if (hasBoundMaid(cw)) {
                        mult *= 0.95;
                     }

                     mult *= (double)SpiritForm.moonIncomingFactor(player.getMainHandItem());
                     mult *= SpiritBlades.incomingMult(player.getMainHandItem());
                     mult *= (double)EmotionEnchantHandler.incomingMult(player.getMainHandItem());
                     ItemStack stateBlade = player.getMainHandItem();
                     mult *= (double)EmotionStates.incomingMult(stateBlade);
                     if (cw.isEternalBond()) {
                        mult *= (double)0.7F;
                     }

                     mult *= (double)UnionHandler.incomingFactor(player);
                     mult *= (double)NamingSystem.incomingMult(player.getMainHandItem());
                     event.setAmount((float)((double)event.getAmount() * mult));
                     Entity var8 = event.getSource().getEntity();
                     LivingEntity var10003;
                     if (var8 instanceof LivingEntity) {
                        LivingEntity le = (LivingEntity)var8;
                        var10003 = le;
                     } else {
                        var10003 = null;
                     }

                     event.setAmount(BladeArtsHandler.onPlayerHurt(player, stateBlade, var10003, event.getAmount()));
                     if (player.getHealth() - event.getAmount() <= 4.0F) {
                        StoryDirector.monologue(player, stateBlade, "dying");
                     }

                     if (EmotionStates.has(stateBlade, "sishou")) {
                        var8 = event.getSource().getEntity();
                        if (var8 instanceof LivingEntity) {
                           LivingEntity attacker = (LivingEntity)var8;
                           if (attacker != player) {
                              attacker.hurt(player.damageSources().thorns(player), 2.0F);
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
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity var2 = event.getSource().getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            LongRiteManager.onKill(player);
            IContractWeapon var6 = heldSpirit(player);
            ItemStack mainBlade = player.getMainHandItem();
            boolean handKill = event.getSource().getDirectEntity() == player && !event.getSource().is(DamageTypeTags.IS_EXPLOSION) && event.getEntity() instanceof Enemy;
            if (handKill && var6 != null && var6.getSpiritLevel() > 0) {
               var6.addExpBattle(1);
            }

            BladeArtsHandler.onKill(player, mainBlade, event.getEntity());
            if (var6 != null && var6.getSpiritLevel() >= 2) {
               float heal = 0.5F + (float)var6.getSpiritLevel() * 0.5F + (hasBoundMaid(var6) ? 0.5F : 0.0F) + SpiritBlades.killHealBonus(mainBlade) + EmotionEnchantHandler.healBonus(mainBlade) + EmotionStates.healBonus(mainBlade);
               if (hasBoundMaid(var6)) {
                  heal += EmotionEnchantHandler.healBonus(mainBlade) * 0.5F;
               }

               if (var6.isEternalBond()) {
                  heal += 2.0F;
               }

               player.heal(heal);
               if (player.getRandom().nextFloat() < 0.35F) {
                  Msg.action(player, "message.contract_spirit.whisper_" + (1 + player.getRandom().nextInt(5)));
               }
            }

            if (!(event.getEntity() instanceof Player) && event.getEntity().getRandom().nextFloat() < 0.08F) {
               event.getEntity().spawnAtLocation(new ItemStack((ItemLike)ModItems.SPIRIT_EMBER.get()), 0.5F);
            }

         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END && !event.player.level().isClientSide) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            SpiritRitualManager.tick(player);
            SpiritProjectionService.tick(player);
            UnionHandler.tick(player);
            BloodSacrificeManager.tick(player);
            SpiritTrials.tick(player);
            LongRiteManager.tick(player);
            EmotionStates.tick(player);
            GluttonyHandler.tick(player);
            BladeArtsHandler.tick(player);
            StoryDirector.tick(player);
            StoryDirector.ambient(player);
            StoryDirector.idle(player);
            tickHoldExp(player);
            if (player.tickCount % 80 == 0) {
               IContractWeapon pCw = heldSpirit(player);
               ItemStack pHeld = player.getMainHandItem();
               if (pCw != null && pCw.getSpiritLevel() >= 2) {
                  int fstage = SpiritForm.stage(pCw);
                  if (fstage > 0) {
                     if (pCw.getForm() == 2 && isNight(player)) {
                        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SpiritForm.moonRegenTicks(pCw), 0, true, false, true));
                        if (fstage >= 5) {
                           player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, true, false, true));
                        }
                     } else if (pCw.getForm() == 3) {
                        player.heal(SpiritForm.soulHeal(pHeld));
                        if (pCw.isRealMaidOut() && pCw.getDeployedMaidUuid() != null) {
                           Entity e = player.serverLevel().getEntity(pCw.getDeployedMaidUuid());
                           if (e instanceof LivingEntity) {
                              LivingEntity maid = (LivingEntity)e;
                              if (maid.isAlive()) {
                                 maid.heal(SpiritForm.soulMaidHeal(pHeld));
                              }
                           }
                        }
                     }
                  }

                  if (pCw.isEternalBond()) {
                     player.heal(1.0F);
                     player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, false));
                  }
               }
            }

            if (player.tickCount % 20 == 0) {
               ItemStack held = player.getMainHandItem();
               if (!held.isEmpty() && ItemCompat.isContractBlade(held)) {
                  IContractWeapon hcw = (IContractWeapon)ContractWeaponProvider.get(held).resolve().orElse(null);
                  if (hcw != null) {
                     int lvl = SpiritPresence.hasMaidInside(hcw) ? hcw.getSpiritLevel() : 0;
                     NamingSystem.update(player, held, true);
                     ServerLevel level = player.serverLevel();
                     if (lvl > 0) {
                        AppearanceFx.ambient(player, held, hcw, lvl);
                     }

                     if (lvl > 0) {
                        SpiritSound.ambient(player, held, lvl, isNight(player));
                     }

                     SpiritBlades.ambient(level, player, held);
                     if (lvl > 0 && SpiritBlades.isSpecial(held)) {
                        Advancements.award(player, "blade_" + SpiritBlades.shortKey(held));
                     }

                     if (SpiritBlades.isMoon(held) && isNight(player)) {
                        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true));
                     }

                     if (lvl >= 4 && isNight(player)) {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 140, 0, true, false, false));

                        for(Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate((double)12.0F), Entity::isAlive)) {
                           mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false, false));
                        }
                     }

                     if (lvl >= 3) {
                        UUID dep = hcw.getDeployedMaidUuid();
                        if (dep != null) {
                           Entity var8 = level.getEntity(dep);
                           if (var8 instanceof LivingEntity) {
                              LivingEntity maid = (LivingEntity)var8;
                              maid.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, lvl >= 5 ? 1 : 0, true, true, true));
                              maid.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, true, true));
                              if (lvl >= 5) {
                                 maid.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0, true, true, true));
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (player.tickCount % 40 == 0) {
               IContractWeapon cw = heldSpirit(player);
               if (cw != null && cw.getSpiritLevel() >= 2 && hasBoundMaid(cw)) {
                  player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, true, false, false));
               }
            }
         }
      }
   }

   private static void ambient(ServerLevel level, ServerPlayer player, int lvl) {
      double x = player.getX();
      double y = player.getY() + (double)1.0F;
      double z = player.getZ();
      switch (lvl) {
         case 1:
            level.sendParticles(ParticleTypes.SOUL, x, y, z, 2, 0.3, 0.4, 0.3, 0.01);
            break;
         case 2:
            level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 3, 0.4, (double)0.5F, 0.4, (double)0.5F);
            break;
         case 3:
            level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, 3, (double)0.5F, 0.6, (double)0.5F, 0.01);
            break;
         case 4:
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 4, (double)0.5F, 0.6, (double)0.5F, 0.05);
            break;
         case 5:
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 5, (double)0.5F, 0.6, (double)0.5F, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, 3, 0.6, 0.6, 0.6, 0.01);
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onOutgoingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity var2 = event.getSource().getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getDirectEntity() == player) {
               IContractWeapon cw = heldSpirit(player);
               if (cw != null) {
                  int lvl = cw.getSpiritLevel();
                  if (lvl > 0) {
                     float raw = event.getAmount();
                     float mult = OUTGOING[lvl];
                     if (lvl >= 3 && hasBoundMaid(cw)) {
                        mult += 0.05F;
                     }

                     ItemStack emoBlade = player.getMainHandItem();
                     mult *= EmotionEnchantHandler.outgoingMult(emoBlade);
                     mult *= EmotionStates.outgoingMult(emoBlade);
                     mult *= GluttonyHandler.outgoingMult(emoBlade);
                     mult *= MadBladeHandler.outgoingMult(player, emoBlade);
                     if (cw.isEternalBond()) {
                        mult *= 1.35F;
                     }

                     if (EmotionEnchantHandler.combo(emoBlade, "aihenjiaojia") && player.getRandom().nextFloat() < 0.15F) {
                        mult *= 1.25F;
                     }

                     mult *= SpiritForm.bladeOutgoingMultiplier(emoBlade);
                     mult *= UnionHandler.outgoingFactor(player);
                     mult *= NamingSystem.outgoingMult(emoBlade);
                     event.setAmount(raw * mult);
                     BladeArtsHandler.onDealDamage(player, emoBlade, event.getEntity(), event.getAmount());
                     float emoVamp = EmotionEnchantHandler.vampRate(emoBlade);
                     if (emoVamp > 0.0F) {
                        player.heal(raw * emoVamp);
                     }

                     if (cw.getForm() == 3) {
                        float soulVamp = SpiritForm.soulVamp(emoBlade);
                        if (soulVamp > 0.0F) {
                           player.heal(raw * soulVamp * SpiritBlades.formPowerMult(emoBlade));
                        }
                     }

                     Level var9 = player.level();
                     if (var9 instanceof ServerLevel) {
                        ServerLevel level = (ServerLevel)var9;
                        double x = event.getEntity().getX();
                        double y = event.getEntity().getY(0.6);
                        double z = event.getEntity().getZ();
                        level.sendParticles(ParticleTypes.CRIT, x, y, z, 2 + lvl, 0.3, 0.3, 0.3, 0.1);
                        if (lvl >= 2) {
                           level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 4, 0.4, 0.4, 0.4, 0.6);
                        }

                        if (lvl >= 3) {
                           level.sendParticles(ParticleTypes.END_ROD, x, y, z, 4, 0.4, 0.4, 0.4, 0.02);
                        }

                        if (lvl >= 4) {
                           level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 5, 0.4, 0.4, 0.4, 0.05);
                        }

                        if (lvl >= 5) {
                           level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 6, 0.4, 0.4, 0.4, 0.04);
                           level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                           level.playSound((Player)null, event.getEntity().blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.4F);
                        }

                        int fstage = SpiritForm.stage(cw);
                        if (cw.getForm() == 1 && fstage > 0) {
                           Vec3 look = player.getLookAngle();
                           int n = fstage >= 5 ? 6 : (fstage >= 4 ? 4 : 2);
                           level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + look.x * 1.2, player.getY() + (double)1.0F, player.getZ() + look.z * 1.2, n, 0.35, 0.2, 0.35, (double)0.0F);
                           if (fstage >= 4) {
                              level.sendParticles(ParticleTypes.END_ROD, player.getX() + look.x * 0.8, player.getY() + (double)1.0F, player.getZ() + look.z * 0.8, n, (double)0.25F, 0.4, (double)0.25F, 0.01);
                           }
                        }

                        EmotionEnchantHandler.emitComboParticles(player.getMainHandItem(), level, x, y, z);
                        SpiritSound.onHit(player, emoBlade);
                        AppearanceFx.hit(player, emoBlade, x, y, z);
                     }

                  }
               }
            }
         }
      }
   }
}
