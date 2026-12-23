package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.maid.MaidEntityManager;
import com.yourname.contractspirit.maid.TlmMaidCompat;
import com.yourname.contractspirit.network.PacketHandler;
import com.yourname.contractspirit.network.PacketUnion;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class UnionHandler {
   public static final String AVATAR_TAG = "cti_union_avatar";
   private static final int[] CONTROL_IDX = new int[]{2, 4, 5};
   private static final Map<UUID, UUID> AVATARS = new HashMap();
   private static final Map<UUID, Boolean> SUPPRESSED_BACKUP = new HashMap();
   private static final Map<UUID, Boolean> LOCK_SENT = new HashMap();

   private UnionHandler() {
   }

   private static int dominantLevel(ItemStack stack) {
      int[] lv = SoulAppearance.levelsOf(stack);
      int max = 0;

      for(int v : lv) {
         max = Math.max(max, v);
      }

      return max;
   }

   private static IContractWeapon weapon(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   public static boolean isActive(IContractWeapon cw) {
      return cw != null && cw.isUnionActive() && cw.getUnionTime() > 0;
   }

   public static ItemStack activeStack(Player player) {
      if (player == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack main = player.getMainHandItem();
         if (isActive(weapon(main))) {
            return main;
         } else {
            for(ItemStack s : player.getInventory().items) {
               if (s != main && isActive(weapon(s))) {
                  return s;
               }
            }

            if (isActive(weapon(player.getOffhandItem()))) {
               return player.getOffhandItem();
            } else {
               return ItemStack.EMPTY;
            }
         }
      }
   }

   public static boolean isActive(ItemStack stack) {
      return isActive(weaponOfStack(stack));
   }

   public static boolean isActive(Player player) {
      return !activeStack(player).isEmpty();
   }

   public static float outgoingFactor(Player player) {
      return isActive(player) ? ((Double)ModConfigs.UNION_OUTGOING.get()).floatValue() : 1.0F;
   }

   public static float incomingFactor(Player player) {
      return isActive(player) ? ((Double)ModConfigs.UNION_INCOMING.get()).floatValue() : 1.0F;
   }

   public static IContractWeapon weaponOfStack(ItemStack stack) {
      return weapon(stack);
   }

   public static boolean request(ServerPlayer player) {
      if (player == null) {
         return false;
      } else {
         ItemStack stack = player.getMainHandItem();
         if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
            IContractWeapon cw = weapon(stack);
            return cw == null ? false : start(player, stack, cw);
         } else {
            Msg.important(player, "message.contract_spirit.liberation_need_blade");
            return false;
         }
      }
   }

   public static boolean start(ServerPlayer player, ItemStack stack, IContractWeapon cw) {
      if (cw == null) {
         return false;
      } else if (!SpiritPresence.hasMaidInside(cw)) {
         Msg.important(player, "message.contract_spirit.union_no_spirit");
         return false;
      } else if (cw.getSpiritLevel() < 2) {
         Msg.important(player, "message.contract_spirit.liberation_need_awakened");
         return false;
      } else {
         String form = ExtremeBladeHandler.formOf(stack);
         if ("supreme".equals(form)) {
            Msg.important(player, "message.contract_spirit.union_supreme_denied");
            return false;
         } else if (cw.isUnionActive()) {
            Msg.action(player, "message.contract_spirit.union_already");
            return false;
         } else if (cw.getUnionCooldown() > 0) {
            Msg.important(player, "message.contract_spirit.union_cooldown", (cw.getUnionCooldown() + 19) / 20);
            return false;
         } else {
            int domLevel = dominantLevel(stack);
            int needLvl = (Integer)ModConfigs.UNION_REQUIRED_DOMINANT_LEVEL.get();
            if (domLevel < needLvl) {
               Msg.important(player, "message.contract_spirit.union_need_level", needLvl, domLevel);
               return false;
            } else {
               int needTrials = (Integer)ModConfigs.UNION_REQUIRED_TRIALS.get();
               int trials = Integer.bitCount(cw.getTrialMask());
               if (needTrials > 0 && trials < needTrials) {
                  Msg.important(player, "message.contract_spirit.union_need_imprint", needTrials, trials);
                  return false;
               } else {
                  for(int idx : CONTROL_IDX) {
                     int lv = EmotionDynamics.levelOf(EmotionDynamics.progress(stack, idx));
                     if (lv >= 5) {
                        Msg.important(player, "message.contract_spirit.union_mad");
                        return false;
                     }
                  }

                  if (cw.getStoredMaidData().isEmpty()) {
                     Msg.important(player, "message.contract_spirit.union_abandoned");
                     return false;
                  } else {
                     int needRes = (Integer)ModConfigs.UNION_REQUIRED_RESONANCE.get();
                     int res = cw.getContractResonance();
                     if (res < needRes) {
                        Msg.important(player, "message.contract_spirit.union_need_resonance", needRes, res);
                        return false;
                     } else {
                        int needSoul = (Integer)ModConfigs.UNION_PROUD_SOUL_COST.get();
                        int soul = proudSoul(stack);
                        if (soul < needSoul) {
                           Msg.important(player, "message.contract_spirit.union_need_proud", needSoul, soul);
                           return false;
                        } else {
                           if (cw.getSummonMode() == SummonMode.REAL_MAID || cw.isRealMaidOut()) {
                              if (cw.isRealMaidOut()) {
                                 MaidEntityManager.recallRealMaid(player, cw);
                              }

                              cw.setSummonMode(SummonMode.OFF);
                              Msg.action(player, "message.contract_spirit.union_recall_maid");
                           }

                           int cost = (Integer)ModConfigs.UNION_RESONANCE_COST.get();
                           cw.setContractResonance(Math.max(0, res - cost));
                           takeProudSoul(stack, needSoul);
                           int ticks = (Integer)ModConfigs.UNION_DURATION_TICKS.get();
                           cw.setUnionActive(true);
                           cw.setUnionTime(ticks);
                           SUPPRESSED_BACKUP.put(player.getUUID(), cw.isFormPassiveSuppressed());
                           cw.setFormPassiveSuppressed(false);
                           player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks + 20, 0, true, false, false));
                           spawnAvatar(player, cw);
                           lockClient(player, true);
                           ServerLevel level = player.serverLevel();
                           level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 48, 0.7, 0.9, 0.7, 0.8);
                           level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 16, (double)0.5F, 0.8, (double)0.5F, 0.02);
                           AppearanceFx.unionStart(player, stack);
                           SpiritSound.unionStart(player);
                           Msg.important(player, "message.contract_spirit.union_start", ticks / 20, cost);
                           Msg.sync(player);
                           return true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         ItemStack main = player.getMainHandItem();
         IContractWeapon mainCw = weapon(main);

         for(ItemStack s : player.getInventory().items) {
            if (s != main) {
               IContractWeapon c = weapon(s);
               if (c != null && c.isUnionActive()) {
                  finish(player, s, c, "message.contract_spirit.union_sheath_end");
               }
            }
         }

         IContractWeapon off = weapon(player.getOffhandItem());
         if (off != null && off.isUnionActive()) {
            finish(player, player.getOffhandItem(), off, "message.contract_spirit.union_sheath_end");
         }

         if (mainCw != null && !mainCw.isUnionActive() && mainCw.getUnionCooldown() > 0) {
            mainCw.setUnionCooldown(mainCw.getUnionCooldown() - 1);
         }

         if (mainCw != null && mainCw.isUnionActive()) {
            if (!player.isDeadOrDying() && !player.isSpectator() && SpiritPresence.hasMaidInside(mainCw) && mainCw.getContractResonance() > 0) {
               int time = mainCw.getUnionTime() - 1;
               mainCw.setUnionTime(time);
               if (time <= 0) {
                  finish(player, main, mainCw, "message.contract_spirit.union_end");
               } else {
                  if (player.tickCount % 10 == 0) {
                     player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false, false));
                  }

                  ensureAvatar(player, mainCw);
                  if (player.tickCount % 2 == 0) {
                     ServerLevel level = player.serverLevel();
                     Vec3 p = player.position();
                     level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.1, p.z, 2, 0.35, (double)0.5F, 0.35, 0.01);
                  }

                  if (time % 40 == 0) {
                     SpiritSound.unionHeartbeat(player);
                  }

                  if (time % 20 == 0) {
                     Msg.action(player, "message.contract_spirit.union_time_left", (time + 19) / 20);
                  }

               }
            } else {
               finish(player, main, mainCw, "message.contract_spirit.union_force_end");
            }
         } else {
            cleanupAvatar(player);
            lockClient(player, false);
         }
      }
   }

   public static void finish(ServerPlayer player, ItemStack stack, IContractWeapon cw, String msgKey) {
      if (cw != null) {
         boolean was = cw.isUnionActive();
         cw.setUnionActive(false);
         cw.setUnionTime(0);
         if (was) {
            cw.setUnionCooldown((Integer)ModConfigs.UNION_COOLDOWN_TICKS.get());
         }

         if (player != null) {
            Boolean backup = (Boolean)SUPPRESSED_BACKUP.remove(player.getUUID());
            if (backup != null) {
               cw.setFormPassiveSuppressed(backup);
            }
         }

         cleanupAvatar(player);
         lockClient(player, false);
         if (was && player != null) {
            player.removeEffect(MobEffects.INVISIBILITY);
            int weak = (Integer)ModConfigs.UNION_WEAKNESS_TICKS.get();
            if (weak > 0) {
               player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weak, 0, true, false, true));
               player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, weak, 0, true, false, true));
            }

            int loss = (Integer)ModConfigs.UNION_END_RESONANCE_LOSS.get();
            String form = stack != null && stack.getTag() != null ? stack.getTag().getString("ExtremeForm") : "";
            boolean backlash = "mad".equals(form) || "slain".equals(form) || MadBladeHandler.isMad(stack) || EmotionDynamics.levelOf(EmotionDynamics.progress(stack, 4)) >= 5;
            if (backlash) {
               int extra = Math.max(5, loss);
               loss += extra;
               int bt = weak + (Integer)ModConfigs.UNION_BACKLASH_TICKS.get();
               if (bt > 0) {
                  player.addEffect(new MobEffectInstance(MobEffects.WITHER, bt, 0, true, false, true));
               }
            }

            if (loss > 0) {
               cw.setContractResonance(Math.max(0, cw.getContractResonance() - loss));
            }

            Level var13 = player.level();
            if (var13 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var13;
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 24, 0.6, 0.8, 0.6, 0.03);
               AppearanceFx.unionEnd(player, stack, backlash);
            }

            SpiritSound.unionEnd(player);
            if (msgKey != null) {
               Msg.important(player, msgKey);
            }

            Msg.sync(player);
         }
      }
   }

   public static void onPlayerLogout(ServerPlayer player) {
      cleanupAvatar(player);
      lockClient(player, false);
   }

   private static void spawnAvatar(ServerPlayer player, IContractWeapon cw) {
      cleanupAvatar(player);
      ServerLevel level = player.serverLevel();
      Vec3 pos = avatarPos(player);
      Entity e = TlmMaidCompat.spawnDisplayFromTag(level, player, cw.getStoredMaidData(), pos);
      if (e != null) {
         e.addTag("cti_union_avatar");
         e.getPersistentData().putBoolean("cti_union_avatar", true);
         if (e instanceof Mob) {
            Mob mob = (Mob)e;
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.setDeltaMovement(Vec3.ZERO);
         }

         e.setInvulnerable(true);
         e.setSilent(true);
         e.setNoGravity(true);
         e.setYRot(player.getYRot());
         e.setXRot(player.getXRot());
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            le.yHeadRot = player.getYRot();
            le.yBodyRot = player.getYRot();
            le.setItemSlot(EquipmentSlot.MAINHAND, player.getMainHandItem().copy());
         }

         AVATARS.put(player.getUUID(), e.getUUID());
      }
   }

   private static void ensureAvatar(ServerPlayer player, IContractWeapon cw) {
      ServerLevel level = player.serverLevel();
      UUID id = (UUID)AVATARS.get(player.getUUID());
      Entity e = id == null ? null : level.getEntity(id);
      if (e != null && e.isAlive()) {
         Vec3 pos = avatarPos(player);
         e.moveTo(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
         e.setYRot(player.getYRot());
         e.setXRot(player.getXRot());
         e.setDeltaMovement(Vec3.ZERO);
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            le.yHeadRot = player.getYRot();
            le.yBodyRot = player.getYRot();
         }

         e.fallDistance = 0.0F;
      } else {
         spawnAvatar(player, cw);
      }
   }

   private static Vec3 avatarPos(ServerPlayer player) {
      Vec3 look = player.getLookAngle();
      Vec3 side = new Vec3(-look.z, (double)0.0F, look.x);
      if (side.lengthSqr() < 1.0E-4) {
         side = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
      }

      side = side.normalize();
      return player.position().add(side.scale(0.95)).add(look.scale(-0.35));
   }

   private static void cleanupAvatar(Player player) {
      if (player != null) {
         Level var2 = player.level();
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            UUID id = (UUID)AVATARS.remove(player.getUUID());
            if (id == null) {
               return;
            }

            Entity e = level.getEntity(id);
            if (e != null) {
               e.discard();
            }

            return;
         }
      }

      if (player != null) {
         AVATARS.remove(player.getUUID());
      }

   }

   public static int proudSoul(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         return !stack.getTag().contains("bladeState", 10) ? 0 : stack.getTag().getCompound("bladeState").getInt("proudSoul");
      } else {
         return 0;
      }
   }

   public static boolean takeProudSoul(ItemStack stack, int cost) {
      if (cost <= 0) {
         return true;
      } else if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         if (!stack.getTag().contains("bladeState", 10)) {
            return false;
         } else {
            CompoundTag root = stack.getTag();
            CompoundTag bs = root.getCompound("bladeState").copy();
            int have = bs.getInt("proudSoul");
            if (have < cost) {
               return false;
            } else {
               bs.putInt("proudSoul", have - cost);
               root.put("bladeState", bs);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static void lockClient(ServerPlayer player, boolean locked) {
      if (player != null) {
         Boolean prev = (Boolean)LOCK_SENT.get(player.getUUID());
         if (prev == null || prev != locked) {
            if (locked) {
               LOCK_SENT.put(player.getUUID(), Boolean.TRUE);
            } else {
               LOCK_SENT.remove(player.getUUID());
            }

            PacketHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PacketUnion((byte)(locked ? 1 : 2)));
         }
      }
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         ItemStack main = player.getMainHandItem();
         IContractWeapon c = weapon(main);
         if (c != null && c.isUnionActive()) {
            finish(player, main, c, (String)null);
         }

         IContractWeapon off = weapon(player.getOffhandItem());
         if (off != null && off.isUnionActive()) {
            finish(player, player.getOffhandItem(), off, (String)null);
         }

         for(ItemStack s : player.getInventory().items) {
            IContractWeapon ic = weapon(s);
            if (ic != null && ic.isUnionActive()) {
               finish(player, s, ic, (String)null);
            }
         }

         onPlayerLogout(player);
      }
   }

   @SubscribeEvent
   public static void onInteract(PlayerInteractEvent event) {
      if (isActive(event.getEntity())) {
         event.setCanceled(true);
      }

   }

   @SubscribeEvent
   public static void onInteractLeft(PlayerInteractEvent.LeftClickBlock event) {
      if (isActive(event.getEntity())) {
         event.setCanceled(true);
      }

   }

   @SubscribeEvent
   public static void onPickup(EntityItemPickupEvent event) {
      if (event.getEntity() != null && isActive(event.getEntity())) {
         event.setCanceled(true);
      }

   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent event) {
      if (event.getPlayer() != null && isActive(event.getPlayer()) && isActive(event.getEntity().getItem())) {
         event.setCanceled(true);
      }

   }

   public static void ensureNotUnionLocked(ServerPlayer player, String msgKey) {
      if (player != null && isActive((Player)player)) {
         Msg.action(player, msgKey);
      }

   }
}
