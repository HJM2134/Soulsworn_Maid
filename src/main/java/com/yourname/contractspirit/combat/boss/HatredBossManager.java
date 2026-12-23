package com.yourname.contractspirit.combat.boss;

import com.yourname.contractspirit.combat.ArtSystem;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.SoulAppearance;
import com.yourname.contractspirit.combat.StoryDirector;
import com.yourname.contractspirit.combat.StoryJournal;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.entity.HatredBossEntity;
import com.yourname.contractspirit.entity.ModEntities;
import com.yourname.contractspirit.tetra.registration.ModItems;
import com.yourname.contractspirit.util.Msg;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class HatredBossManager {
   public static final int RITUAL_TICKS = 60;
   public static final int ESCAPE_TICKS = 100;
   public static final double ESCAPE_DIST = (double)48.0F;
   public static final double ARENA_ESCAPE = (double)56.0F;
   public static final int MARK_MAX = 5;
   private static final String P_RITUAL = "cti_hate_ritual";
   private static final String P_BOSS_UUID = "cti_hate_boss_uuid";
   private static final String P_BOSS_DIM = "cti_hate_boss_dim";
   private static final String P_AX = "cti_hate_ax";
   private static final String P_AY = "cti_hate_ay";
   private static final String P_AZ = "cti_hate_az";
   private static final String P_STATE = "cti_hate_state";
   private static final String P_AWAY = "cti_hate_away";
   private static final String P_MARK = "cti_hate_mark";
   private static final String P_MARK_DECAY = "cti_hate_mark_decay";
   private static final String P_DOMAIN_TIME = "cti_hate_domain_time";
   private static final String P_DOMAIN_STACK = "cti_hate_domain_stack";
   private static final String P_DOMAIN_DECAY = "cti_hate_domain_decay";
   private static final String P_DOMAIN_DMG = "cti_hate_domain_dmg";
   private static final String P_LAST_HATE_TICK = "cti_hate_last_tick";
   private static final String P_HINT = "cti_hate_hint";
   private static final String P_SLAIN_HURT = "cti_slain_last_hurt";
   private static final String P_SLAIN_BACKLASH = "cti_slain_backlash";
   private static final String P_SLAIN_DEBT = "cti_slain_debt_due";
   private static final String P_SLAIN_DEBT_POS = "cti_slain_debt_pos";

   private HatredBossManager() {
   }

   public static String polarizeHatred(ServerPlayer player, ItemStack stack, int fear, int obsession) {
      if (player != null && stack != null && !stack.isEmpty()) {
         Level var5 = player.level();
         if (var5 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var5;
            if (HatredBladeData.isHatredBlade(stack)) {
               return "";
            } else {
               CompoundTag old = HatredBladeData.bossTag(stack);
               if (old == null || !old.getBoolean("soul_dead") && !"defeated".equals(old.getString("boss_state"))) {
                  if (fear < 3 && obsession < 3) {
                     hint(player, "message.contract_spirit.hatred_need_aux");
                     return "";
                  } else if (HatredBladeData.neglect(stack) < 40) {
                     hint(player, "message.contract_spirit.hatred_need_neglect");
                     return "";
                  } else {
                     transformHatred(player, stack);
                     HatredBladeData.initRecord(stack, 0);
                     return "hatred";
                  }
               } else {
                  return "";
               }
            }
         } else {
            return "";
         }
      } else {
         return "";
      }
   }

   private static void transformHatred(ServerPlayer player, ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      ExtremeBladeHandler.applyPolarState(stack, "item.contract_spirit.extreme_hatred", 2.5F, 60, 9441312);
      String prevForm = ExtremeBladeHandler.formOf(stack);
      root.putString("ExtremeForm", "hatred");
      if (ArtSystem.onPolarize(stack, prevForm, "hatred")) {
         Msg.important(player, "message.contract_spirit.arts_inherited");
      }

      SoulAppearance.refresh(stack);
      Msg.important(player, "message.contract_spirit.extreme_hatred");
      StoryJournal.advance(stack, "divided");
      StoryJournal.advance(stack, "polarized");
      StoryDirector.play(player, stack, "polar_hatred");
      ServerLevel level = player.serverLevel();
      level.playSound((Player)null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
      level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.8, 0.8, 0.8, 0.4);
      level.sendParticles(HatredBossAI.DARK_DUST, player.getX(), player.getY() + 1.1, player.getZ(), 30, 0.7, 0.8, 0.7, 0.15);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.1, player.getZ(), 18, 0.6, 0.8, 0.6, 0.05);
   }

   private static void hint(ServerPlayer player, String key) {
      CompoundTag pd = player.getPersistentData();
      long now = player.level().getGameTime();
      if (now - pd.getLong("cti_hate_hint") >= 200L) {
         pd.putLong("cti_hate_hint", now);
         Msg.important(player, key);
      }
   }

   public static boolean tryStartRitual(ServerPlayer player, ItemStack stack) {
      if (player != null && stack != null && !stack.isEmpty()) {
         Level var3 = player.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            if (!HatredBladeData.isHatredBlade(stack)) {
               return false;
            } else {
               CompoundTag pd = player.getPersistentData();
               if (pd.contains("cti_hate_ritual", 10)) {
                  Msg.important(player, "message.contract_spirit.hatred_ritual_busy");
                  return false;
               } else {
                  String reason = ritualBlockReason(player, pd, stack);
                  if (reason != null) {
                     Msg.important(player, reason);
                     return false;
                  } else {
                     Vec3 look = player.getLookAngle();
                     Vec3 flat = new Vec3(look.x, (double)0.0F, look.z);
                     if (flat.lengthSqr() < 1.0E-4) {
                        flat = new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
                     }

                     flat = flat.normalize();
                     Vec3 spot = HatredBossAI.findGround(level, player.getX() + flat.x * (double)4.0F, player.getY(), player.getZ() + flat.z * (double)4.0F, 2, 2, 4);
                     if (spot == null) {
                        Msg.important(player, "message.contract_spirit.hatred_ritual_here");
                        return false;
                     } else {
                        return beginRitual(player, stack, spot, level);
                     }
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static String ritualBlockReason(ServerPlayer player, CompoundTag pd, ItemStack stack) {
      CompoundTag rec = HatredBladeData.bossTag(stack);
      if (rec == null) {
         return "message.contract_spirit.hatred_need_pending";
      } else {
         String state = rec.getString("boss_state");
         if (!"defeated".equals(state) && !rec.getBoolean("soul_dead")) {
            if (!"active".equals(state) && !"escaped".equals(state)) {
               if (!"pending".equals(state)) {
                  return "message.contract_spirit.hatred_need_pending";
               } else {
                  if (pd.hasUUID("cti_hate_boss_uuid")) {
                     HatredBossEntity old = findBoss(player.getServer(), pd.getUUID("cti_hate_boss_uuid"));
                     if (old != null && old.isAlive() && !old.isDefeated()) {
                        return "message.contract_spirit.hatred_boss_alive";
                     }
                  }

                  if (!auxOk(stack)) {
                     return "message.contract_spirit.hatred_need_aux";
                  } else {
                     return HatredBladeData.hateValue(stack) < 100 ? "message.contract_spirit.hatred_not_ready" : null;
                  }
               }
            } else {
               return "message.contract_spirit.hatred_boss_alive";
            }
         } else {
            return "message.contract_spirit.hatred_need_pending";
         }
      }
   }

   private static boolean auxOk(ItemStack stack) {
      return EmotionEnchantHandler.lvl(stack, "fear") >= 3 || EmotionEnchantHandler.lvl(stack, "obsession") >= 3;
   }

   private static boolean beginRitual(ServerPlayer player, ItemStack stack, Vec3 spot, ServerLevel level) {
      CompoundTag pd = player.getPersistentData();
      if (pd.contains("cti_hate_ritual", 10)) {
         return false;
      } else {
         CompoundTag bladeTag = stack.getTag() == null ? new CompoundTag() : stack.getTag().copy();
         CompoundTag r = HatredBladeData.recordOf(bladeTag);
         r.putString("boss_state", "pending");
         stack.shrink(1);
         CompoundTag ritual = new CompoundTag();
         ritual.put("blade", bladeTag);
         ritual.putLong("end", level.getGameTime() + 60L);
         ritual.putDouble("x", spot.x);
         ritual.putDouble("y", spot.y);
         ritual.putDouble("z", spot.z);
         ritual.putString("dim", level.dimension().location().toString());
         pd.put("cti_hate_ritual", ritual);
         Msg.important(player, "message.contract_spirit.hatred_ritual_start");
         level.playSound((Player)null, spot.x, spot.y + (double)0.5F, spot.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.35F, 1.6F);
         level.playSound((Player)null, spot.x, spot.y + (double)0.5F, spot.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 0.6F, 0.7F);
         level.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + 0.3, spot.z, 24, (double)0.5F, 0.3, (double)0.5F, 0.02);
         level.sendParticles(HatredBossAI.DARK_DUST, spot.x, spot.y + 0.8, spot.z, 30, 0.6, 0.9, 0.6, 0.1);
         return true;
      }
   }

   private static void tickRitual(ServerPlayer player, CompoundTag pd) {
      ServerLevel level = player.serverLevel();
      CompoundTag ritual = pd.getCompound("cti_hate_ritual");
      long now = level.getGameTime();
      long end = ritual.getLong("end");
      long start = end - 60L;
      double x = ritual.getDouble("x");
      double y = ritual.getDouble("y");
      double z = ritual.getDouble("z");
      boolean dead = player.isDeadOrDying();
      boolean wrongDim = !level.dimension().location().toString().equals(ritual.getString("dim"));
      boolean tooFar = player.position().distanceToSqr(x, y, z) > (double)2304.0F;
      if (!dead && !wrongDim && !tooFar) {
         double prog = Math.max((double)0.0F, Math.min((double)1.0F, (double)(now - start) / (double)60.0F));
         if (now % 2L == 0L) {
            if (prog < 0.34) {
               level.sendParticles(ParticleTypes.END_ROD, x, y + 1.6, z, 2, 0.05, 0.6, 0.05, 0.005);
               level.sendParticles(ParticleTypes.SMOKE, x, y + 0.4, z, 4, 0.35, 0.3, 0.35, 0.01);
               level.sendParticles(HatredBossAI.DARK_DUST, x, y + 0.9, z, 6, 0.4, 0.7, 0.4, 0.05);
            } else if (prog < 0.67) {
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.2, z, 6, 0.45, 0.9, 0.45, 0.02);
               level.sendParticles(ParticleTypes.SOUL, x, y + 1.4, z, 4, (double)0.5F, 0.8, (double)0.5F, 0.02);
               level.sendParticles(HatredBossAI.DARK_DUST, x, y + 1.1, z, 10, 0.6, (double)1.0F, 0.6, 0.1);
            } else {
               level.sendParticles(ParticleTypes.CRIT, x, y + 1.3, z, 6, (double)0.5F, 0.8, (double)0.5F, 0.1);
               level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y + 1.2, z, 6, 0.6, 0.8, 0.6, 0.1);
               level.sendParticles(ParticleTypes.SMOKE, x, y + 0.2, z, 4, 0.9, 0.15, 0.9, 0.01);
               level.sendParticles(HatredBossAI.DARK_DUST, x, y + 1.1, z, 14, 0.8, 1.1, 0.8, 0.15);
            }
         }

         if ((now - start) % 15L == 0L) {
            float pitch = 1.8F - (float)prog * 0.9F;
            SoundEvent s = prog < 0.34 ? SoundEvents.WITHER_AMBIENT : (prog < 0.67 ? SoundEvents.EVOKER_CAST_SPELL : SoundEvents.WARDEN_HEARTBEAT);
            level.playSound((Player)null, x, y + (double)0.5F, z, s, SoundSource.HOSTILE, 0.5F, pitch);
         }

         if (now >= end) {
            completeRitual(player, pd, ritual);
         }

      } else {
         cancelRitual(player, pd, ritual, dead);
      }
   }

   private static void cancelRitual(ServerPlayer player, CompoundTag pd, CompoundTag ritual, boolean drop) {
      pd.remove("cti_hate_ritual");
      ItemStack blade = ItemStack.of(ritual.getCompound("blade"));
      if (!blade.isEmpty()) {
         label13: {
            if (drop) {
               Level var6 = player.level();
               if (var6 instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)var6;
                  ItemEntity e = new ItemEntity(level, player.getX(), player.getY() + (double)0.5F, player.getZ(), blade);
                  e.setPickUpDelay(40);
                  level.addFreshEntity(e);
                  break label13;
               }
            }

            player.getInventory().placeItemBackInInventory(blade);
         }
      }

      Msg.important(player, "message.contract_spirit.hatred_ritual_cancel");
   }

   private static void failRitual(ServerPlayer player, CompoundTag pd, CompoundTag ritual) {
      pd.remove("cti_hate_ritual");
      ItemStack blade = ItemStack.of(ritual.getCompound("blade"));
      if (!blade.isEmpty()) {
         player.getInventory().placeItemBackInInventory(blade);
      }

      Msg.important(player, "message.contract_spirit.hatred_ritual_failed");
   }

   private static void completeRitual(ServerPlayer player, CompoundTag pd, CompoundTag ritual) {
      ServerLevel level = player.serverLevel();
      CompoundTag bladeTag = ritual.getCompound("blade").copy();
      double x = ritual.getDouble("x");
      double y = ritual.getDouble("y");
      double z = ritual.getDouble("z");
      HatredBossEntity boss = (HatredBossEntity)((EntityType)ModEntities.HATRED_BOSS.get()).create(level);
      if (boss == null) {
         failRitual(player, pd, ritual);
      } else {
         float yaw = player.getYRot() + 180.0F;
         boss.moveTo(x, y, z, yaw, 0.0F);
         CompoundTag activeTag = bladeTag.copy();
         String dim = level.dimension().location().toString();
         HatredBladeData.markActive(activeTag, boss.getUUID(), 1, x, y, z, dim);
         if (!level.addFreshEntity(boss)) {
            failRitual(player, pd, ritual);
         } else {
            boss.init(player, activeTag);
            boss.moveTo(x, y, z, yaw, 0.0F);
            pd.remove("cti_hate_ritual");
            pd.putUUID("cti_hate_boss_uuid", boss.getUUID());
            pd.putString("cti_hate_boss_dim", dim);
            pd.putDouble("cti_hate_ax", x);
            pd.putDouble("cti_hate_ay", y);
            pd.putDouble("cti_hate_az", z);
            pd.putString("cti_hate_state", "active");
            pd.putInt("cti_hate_away", 0);
            pd.remove("cti_hate_mark");
            pd.remove("cti_hate_mark_decay");
            ItemStack storyBlade = ItemStack.of(activeTag);
            StoryJournal.advance(storyBlade, "branch");
            StoryDirector.play(player, storyBlade, "hatred_awaken");
            Msg.important(player, "message.contract_spirit.hatred_boss_spawn");
            player.sendSystemMessage(Component.translatable("message.contract_spirit.hatred_awaken_desc").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.ITALIC}));
            level.playSound((Player)null, x, y + (double)1.0F, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.9F);
            level.playSound((Player)null, x, y + (double)1.0F, z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.0F, 0.5F);
            level.playSound((Player)null, x, y + (double)1.0F, z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.6F, 0.8F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1.2, z, 80, (double)1.5F, 1.4, (double)1.5F, 0.12);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + (double)1.0F, z, 50, 1.8, 1.2, 1.8, 0.06);
            level.sendParticles(HatredBossAI.DARK_DUST, x, y + 1.2, z, 90, (double)2.0F, (double)1.5F, (double)2.0F, 0.3);
            level.sendParticles(ParticleTypes.SOUL, x, y + 1.2, z, 40, 1.2, 1.4, 1.2, 0.08);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!player.level().isClientSide()) {
               CompoundTag pd = player.getPersistentData();
               long now = player.level().getGameTime();
               if (pd.contains("cti_hate_ritual", 10)) {
                  tickRitual(player, pd);
               }

               if (now % 20L == 0L) {
                  tickSecond(player, pd, now);
               }

            }
         }
      }
   }

   private static void tickSecond(ServerPlayer player, CompoundTag pd, long now) {
      tickNeglect(player);
      tickCharge(player);
      tickBossSync(player, pd);
      boolean vulnerable = !player.isCreative() && !player.isSpectator();
      if (vulnerable) {
         tickMarks(player, pd);
         tickDomainExposure(player, pd, now);
         tickSlainCurse(player, pd, now);
      } else {
         pd.remove("cti_hate_mark");
         pd.remove("cti_hate_mark_decay");
         pd.remove("cti_hate_domain_stack");
         pd.remove("cti_hate_domain_time");
         pd.remove("cti_hate_domain_decay");
      }

      tickBloodDebt(player, pd, now);
      tickDroppedBlades(player, pd, now);
   }

   private static void tickNeglect(ServerPlayer player) {
      ItemStack main = player.getMainHandItem();
      List<ItemStack> all = new ArrayList();
      all.addAll(player.getInventory().items);
      all.addAll(player.getInventory().armor);
      all.addAll(player.getInventory().offhand);

      for(ItemStack s : all) {
         if (s != main && !s.isEmpty() && isPreHatredBlade(s)) {
            HatredBladeData.addNeglect(s, 1);
         }
      }

      if (player.level().getGameTime() % 100L == 0L) {
         Level var7 = player.level();
         if (var7 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var7;

            for(ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate((double)24.0F))) {
               if (isPreHatredBlade(e.getItem())) {
                  HatredBladeData.addNeglect(e.getItem(), 5);
               }
            }
         }
      }

   }

   private static boolean isPreHatredBlade(ItemStack s) {
      if (s != null && !s.isEmpty()) {
         if (!EmotionDynamics.isBlade(s) && !ItemCompat.isContractBlade(s)) {
            return false;
         } else if (!ExtremeBladeHandler.formOf(s).isEmpty()) {
            return false;
         } else {
            String key = ExtremeBladeHandler.keyOf(s);
            if (!"item.contract_spirit.extreme_hatred".equals(key) && !"item.contract_spirit.hatred_slain".equals(key)) {
               return EmotionEnchantHandler.lvl(s, "hatred") >= 4;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static void tickCharge(ServerPlayer player) {
      ItemStack main = player.getMainHandItem();
      if (HatredBladeData.isHatredBlade(main)) {
         CompoundTag b = HatredBladeData.bossTag(main);
         if (b != null && "pending".equals(b.getString("boss_state"))) {
            if (HatredBladeData.hateValue(main) < 100) {
               HatredBladeData.addHate(main, 1);
               if (HatredBladeData.hateValue(main) >= 100 && !b.getBoolean("ready_notified")) {
                  b.putBoolean("ready_notified", true);
                  Msg.important(player, "message.contract_spirit.hatred_ready");
                  ServerLevel level = player.serverLevel();
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F, 0.5F);
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 20, (double)0.5F, 0.6, (double)0.5F, 0.03);
                  level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + (double)1.0F, player.getZ(), 12, 0.4, 0.6, 0.4, 0.03);
                  level.sendParticles(HatredBossAI.DARK_DUST, player.getX(), player.getY() + (double)1.0F, player.getZ(), 24, 0.6, 0.7, 0.6, 0.1);
               }

            }
         }
      }
   }

   private static void tickBossSync(ServerPlayer player, CompoundTag pd) {
      if (pd.hasUUID("cti_hate_boss_uuid")) {
         UUID bossId = pd.getUUID("cti_hate_boss_uuid");
         HatredBossEntity boss = findBoss(player.getServer(), bossId);
         if (boss == null) {
            if (player.level().dimension().location().toString().equals(pd.getString("cti_hate_boss_dim"))) {
               double ax = pd.getDouble("cti_hate_ax");
               double ay = pd.getDouble("cti_hate_ay");
               double az = pd.getDouble("cti_hate_az");
               if (player.position().distanceToSqr(ax, ay, az) < (double)9216.0F) {
                  clearFight(player, pd);
                  Msg.important(player, "message.contract_spirit.hatred_boss_lost");
               }
            }

         } else if (!boss.isDefeated() && !boss.isDeadOrDying()) {
            if (boss.level() != player.level()) {
               if (!"escaped".equals(pd.getString("cti_hate_state"))) {
                  pd.putString("cti_hate_state", "escaped");
                  pd.putInt("cti_hate_away", 0);
               }

            } else {
               double dBoss = player.position().distanceToSqr(boss.position());
               double dArena = player.position().distanceToSqr(pd.getDouble("cti_hate_ax"), pd.getDouble("cti_hate_ay"), pd.getDouble("cti_hate_az"));
               if (!(dBoss > (double)2304.0F) && !(dArena > (double)3136.0F)) {
                  pd.putInt("cti_hate_away", 0);
                  if ("escaped".equals(pd.getString("cti_hate_state"))) {
                     pd.putString("cti_hate_state", "active");
                     Msg.important(player, "message.contract_spirit.hatred_boss_return");
                  }
               } else {
                  int away = pd.getInt("cti_hate_away") + 20;
                  pd.putInt("cti_hate_away", away);
                  if (away >= 100 && !"escaped".equals(pd.getString("cti_hate_state"))) {
                     pd.putString("cti_hate_state", "escaped");
                     Msg.important(player, "message.contract_spirit.hatred_boss_escaped");
                  }
               }

            }
         }
      }
   }

   private static void clearFight(ServerPlayer player, CompoundTag pd) {
      pd.remove("cti_hate_boss_uuid");
      pd.remove("cti_hate_boss_dim");
      pd.remove("cti_hate_ax");
      pd.remove("cti_hate_ay");
      pd.remove("cti_hate_az");
      pd.remove("cti_hate_state");
      pd.remove("cti_hate_away");
      pd.remove("cti_hate_mark");
      pd.remove("cti_hate_mark_decay");
      pd.remove("cti_hate_domain_stack");
      pd.remove("cti_hate_domain_time");
      pd.remove("cti_hate_domain_decay");
      pd.remove("cti_hate_domain_dmg");
      pd.remove("cti_hate_ritual");
   }

   public static void addMark(ServerPlayer target, int add) {
      if (target != null && !target.isDeadOrDying() && !target.isCreative() && !target.isSpectator()) {
         Level var3 = target.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            CompoundTag var7 = target.getPersistentData();
            int marks = Math.min(5, var7.getInt("cti_hate_mark") + Math.max(0, add));
            if (marks >= 5) {
               var7.putInt("cti_hate_mark", 0);
               var7.putInt("cti_hate_mark_decay", 0);
               Vec3 c = target.position().add((double)0.0F, (double)1.0F, (double)0.0F);
               level.sendParticles(HatredBossAI.DARK_DUST, c.x, c.y, c.z, 60, 0.8, (double)1.0F, 0.8, 0.3);
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 30, 0.6, 0.9, 0.6, 0.12);
               level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
               level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 16, 0.8, 0.8, 0.8, 0.05);
               level.playSound((Player)null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.9F, 0.9F);
               level.playSound((Player)null, target.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.5F, 1.2F);
               if (target.getHealth() > 2.0F) {
                  target.hurt(target.damageSources().magic(), 4.0F);
               }

               Vec3 kb = target.getLookAngle().scale(-0.8);
               target.setDeltaMovement(target.getDeltaMovement().add(kb.x, 0.35, kb.z));
               target.hurtMarked = true;
               Msg.important(target, "message.contract_spirit.hatred_mark_burst");
            } else {
               var7.putInt("cti_hate_mark", marks);
               var7.putInt("cti_hate_mark_decay", 0);
               if (marks == 3) {
                  Msg.important(target, "message.contract_spirit.hatred_mark_warn");
               }

            }
         }
      }
   }

   private static void tickMarks(ServerPlayer player, CompoundTag pd) {
      int marks = pd.getInt("cti_hate_mark");
      if (marks <= 0) {
         if (pd.contains("cti_hate_mark")) {
            pd.remove("cti_hate_mark");
            pd.remove("cti_hate_mark_decay");
         }

      } else {
         boolean near = false;
         if (pd.hasUUID("cti_hate_boss_uuid")) {
            HatredBossEntity boss = findBoss(player.getServer(), pd.getUUID("cti_hate_boss_uuid"));
            near = boss != null && boss.isAlive() && !boss.isDefeated() && !boss.isShattering() && boss.level() == player.level() && player.distanceToSqr(boss) < (double)576.0F;
         }

         if (!near) {
            int decay = pd.getInt("cti_hate_mark_decay") + 20;
            if (decay >= 80) {
               --marks;
               decay = 0;
               pd.putInt("cti_hate_mark", marks);
            }

            pd.putInt("cti_hate_mark_decay", decay);
            if (marks <= 0) {
               pd.remove("cti_hate_mark");
               pd.remove("cti_hate_mark_decay");
               return;
            }
         } else {
            pd.putInt("cti_hate_mark_decay", 0);
         }

         player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, marks >= 4 ? 1 : 0, true, false, true));
         if (marks >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0, true, false, true));
         }

         FoodData food = player.getFoodData();
         if (food.getSaturationLevel() > 0.0F) {
            food.setSaturation(Math.max(0.0F, food.getSaturationLevel() - 0.25F * (float)marks));
         }

         food.addExhaustion(0.35F * (float)marks);
      }
   }

   private static void tickDomainExposure(ServerPlayer player, CompoundTag pd, long now) {
      int stack = pd.getInt("cti_hate_domain_stack");
      int time = pd.getInt("cti_hate_domain_time");
      int decay = pd.getInt("cti_hate_domain_decay");
      boolean inside = false;
      if (pd.hasUUID("cti_hate_boss_uuid")) {
         HatredBossEntity boss = findBoss(player.getServer(), pd.getUUID("cti_hate_boss_uuid"));
         if (boss != null && boss.isAlive() && !boss.isDefeated() && boss.getPhase() >= 2 && boss.level() == player.level()) {
            Vec3 c = boss.getHatredBrain().getDomainCenter();
            if (c == null) {
               c = boss.position();
            }

            double r = boss.getHatredBrain().getDomainRadius() + (double)1.5F;
            double dx = player.getX() - c.x;
            double dz = player.getZ() - c.z;
            inside = dx * dx + dz * dz <= r * r;
         }
      }

      if (inside) {
         time += 20;
         decay = 0;
         if (time >= 60) {
            time = 0;
            stack = Math.min(5, stack + 1);
            if (stack == 5) {
               Msg.important(player, "message.contract_spirit.hatred_domain_full");
            }
         }
      } else {
         time = 0;
         if (stack > 0) {
            decay += 20;
            if (decay >= 60) {
               --stack;
               decay = 0;
            }
         }
      }

      pd.putInt("cti_hate_domain_stack", stack);
      pd.putInt("cti_hate_domain_time", time);
      pd.putInt("cti_hate_domain_decay", decay);
      if (stack > 0) {
         player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, stack >= 5 ? 1 : 0, true, false, true));
         if (stack >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0, true, false, true));
         }

         if (stack >= 5) {
            if (inside) {
               long last = pd.getLong("cti_hate_domain_dmg");
               if (now - last >= 40L && player.getHealth() > 2.0F) {
                  pd.putLong("cti_hate_domain_dmg", now);
                  player.hurt(player.damageSources().magic(), 1.0F);
                  Level var11 = player.level();
                  if (var11 instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)var11;
                     level.sendParticles(HatredBossAI.DARK_DUST, player.getX(), player.getY() + (double)1.0F, player.getZ(), 10, 0.4, 0.6, 0.4, 0.05);
                  }
               }
            } else {
               pd.putLong("cti_hate_domain_dmg", now);
            }
         }

      }
   }

   private static void tickSlainCurse(ServerPlayer player, CompoundTag pd, long now) {
      ItemStack main = player.getMainHandItem();
      if (HatredBladeData.isSlainBlade(main)) {
         FoodData food = player.getFoodData();
         if (food.getFoodLevel() > 6) {
            food.addExhaustion(0.35F);
         } else {
            drainProudSoul(main, 1);
         }

         if (food.getSaturationLevel() > 0.0F) {
            food.setSaturation(Math.max(0.0F, food.getSaturationLevel() - 0.2F));
         }

         long lastHurt = pd.getLong("cti_slain_last_hurt");
         long lastBack = pd.getLong("cti_slain_backlash");
         if (lastHurt > 0L && now - lastHurt <= 100L && now - lastBack >= 80L && player.getHealth() > 2.0F) {
            boolean night = isNight(player);
            boolean low = player.getHealth() <= player.getMaxHealth() * 0.4F;
            if (night || low) {
               pd.putLong("cti_slain_backlash", now);
               player.hurt(player.damageSources().magic(), 1.5F);
               Level var13 = player.level();
               if (var13 instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)var13;
                  level.sendParticles(HatredBossAI.DARK_DUST, player.getX(), player.getY() + (double)1.0F, player.getZ(), 20, (double)0.5F, 0.8, (double)0.5F, 0.1);
                  level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + (double)1.0F, player.getZ(), 8, 0.4, 0.7, 0.4, 0.03);
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.5F, 0.7F);
               }

               Msg.important(player, "message.contract_spirit.hatred_slain_backlash");
            }
         }

      }
   }

   private static void drainProudSoul(ItemStack stack, int amount) {
      CompoundTag root = stack.getTag();
      if (root != null) {
         CompoundTag bs = root.getCompound("bladeState");
         int ps = bs.getInt("proudSoul");
         if (ps > 0) {
            bs.putInt("proudSoul", Math.max(0, ps - amount));
            root.put("bladeState", bs);
         }

      }
   }

   private static boolean isNight(Player player) {
      long t = player.level().getDayTime() % 24000L;
      return t >= 13000L && t < 23000L;
   }

   private static void tickBloodDebt(ServerPlayer player, CompoundTag pd, long now) {
      if (pd.contains("cti_slain_debt_pos", 10)) {
         long due = pd.getLong("cti_slain_debt_due");
         if (now >= due) {
            CompoundTag d = pd.getCompound("cti_slain_debt_pos");
            pd.remove("cti_slain_debt_pos");
            pd.remove("cti_slain_debt_due");
            Level var8 = player.level();
            if (var8 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var8;
               if (level.dimension().location().toString().equals(d.getString("dim"))) {
                  double x = d.getDouble("x");
                  double y = d.getDouble("y");
                  double z = d.getDouble("z");
                  AABB box = new AABB(x - (double)5.0F, y - (double)3.0F, z - (double)5.0F, x + (double)5.0F, y + (double)4.0F, z + (double)5.0F);
                  int i = 0;
                  int eaten = 0;

                  for(ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
                     ItemStack st = e.getItem();
                     if (!st.isEmpty() && !isProtectedDrop(st) && e.getAge() <= 80) {
                        ++i;
                        if (i % 3 == 0) {
                           level.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 0.2, e.getZ(), 6, 0.2, 0.2, 0.2, 0.01);
                           level.sendParticles(HatredBossAI.DARK_DUST, e.getX(), e.getY() + 0.2, e.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
                           e.discard();
                           ++eaten;
                        }
                     }
                  }

                  if (eaten > 0) {
                     Msg.important(player, "message.contract_spirit.hatred_slain_blood_debt");
                     level.playSound((Player)null, player.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.6F, 0.6F);
                  }

               }
            }
         }
      }
   }

   private static boolean isProtectedDrop(ItemStack s) {
      if (s != null && !s.isEmpty()) {
         if (ItemCompat.isContractBlade(s)) {
            return true;
         } else {
            String key = ExtremeBladeHandler.keyOf(s);
            if (!"item.contract_spirit.hatred_slain".equals(key) && !"item.contract_spirit.extreme_loyalty".equals(key) && !"item.contract_spirit.supreme_blade".equals(key)) {
               return !ExtremeBladeHandler.formOf(s).isEmpty();
            } else {
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static void tickDroppedBlades(ServerPlayer player, CompoundTag pd, long now) {
      if (now % 100L == 0L) {
         if (!pd.contains("cti_hate_ritual", 10)) {
            Level var5 = player.level();
            if (var5 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var5;

               for(ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate((double)24.0F))) {
                  if (!e.isRemoved() && !e.getItem().isEmpty()) {
                     ItemStack st = e.getItem();
                     if (HatredBladeData.isHatredBlade(st)) {
                        CompoundTag b = HatredBladeData.bossTag(st);
                        if (b != null && "pending".equals(b.getString("boss_state")) && HatredBladeData.hateValue(st) >= 100 && auxOk(st)) {
                           CompoundTag epd = e.getPersistentData();
                           int wait = epd.getInt("cti_ritual_wait") + 1;
                           epd.putInt("cti_ritual_wait", wait);
                           level.sendParticles(HatredBossAI.DARK_DUST, e.getX(), e.getY() + 0.3, e.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
                           if (wait >= 4 && ritualBlockReason(player, pd, st) == null) {
                              Vec3 spot = HatredBossAI.findGround(level, e.getX(), e.getY(), e.getZ(), 2, 1, 3);
                              if (spot != null) {
                                 ItemStack copy = st.copy();
                                 ItemStack single = copy.split(1);
                                 if (!single.isEmpty()) {
                                    if (copy.isEmpty()) {
                                       e.discard();
                                    } else {
                                       e.setItem(copy);
                                    }

                                    if (beginRitual(player, single, spot, level)) {
                                       return;
                                    }

                                    level.addFreshEntity(new ItemEntity(level, e.getX(), e.getY() + 0.3, e.getZ(), single));
                                    return;
                                 }
                              }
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
   public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
      handleRightClick(event);
   }

   @SubscribeEvent
   public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
      handleRightClick(event);
   }

   private static void handleRightClick(PlayerInteractEvent event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getHand() == InteractionHand.MAIN_HAND) {
            Player var2 = event.getEntity();
            if (var2 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var2;
               if (player.isShiftKeyDown()) {
                  ItemStack stack = player.getMainHandItem();
                  if (HatredBladeData.isHatredBlade(stack)) {
                     event.setCanceled(true);
                     event.setCancellationResult(InteractionResult.SUCCESS);
                     tryStartRitual(player, stack);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingAttack(LivingAttackEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof HatredBossEntity boss) {
         if (!boss.level().isClientSide()) {
            if (!boss.isDefeated() && !boss.isShattering() && boss.getInvulnerableTicks() <= 0) {
               if (boss.isVeiled() && event.getSource().getEntity() instanceof Player && boss.getRandom().nextFloat() < 0.6F) {
                  event.setCanceled(true);
                  Level var3 = boss.level();
                  if (var3 instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)var3;
                     level.playSound((Player)null, boss.getX(), boss.getY() + (double)1.0F, boss.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.35F, 1.7F);
                     level.sendParticles(ParticleTypes.SMOKE, boss.getX(), boss.getY() + 1.2, boss.getZ(), 8, 0.4, (double)0.5F, 0.4, 0.02);
                     level.sendParticles(HatredBossAI.DARK_DUST, boss.getX(), boss.getY() + 1.2, boss.getZ(), 10, 0.4, (double)0.5F, 0.4, 0.05);
                     level.sendParticles(ParticleTypes.SCULK_SOUL, boss.getX(), boss.getY() + 1.2, boss.getZ(), 4, 0.4, 0.6, 0.4, 0.02);
                  }

                  if (boss.tickCount % 30 == 0) {
                     Entity var6 = event.getSource().getEntity();
                     if (var6 instanceof ServerPlayer) {
                        ServerPlayer p = (ServerPlayer)var6;
                        Msg.action(p, "message.contract_spirit.hatred_veil_miss");
                     }
                  }
               }

            } else {
               event.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity le = event.getEntity();
      if (le instanceof HatredBossEntity boss) {
         if (!boss.level().isClientSide()) {
            if (!boss.isDefeated() && !boss.isShattering() && boss.getInvulnerableTicks() <= 0) {
               float ratio = boss.getHealth() / Math.max(1.0F, boss.getMaxHealth());
               if (boss.getPhase() >= 3 && ratio < 0.35F) {
                  float k = 1.0F + 0.3F * (1.0F - Math.max(0.0F, ratio) / 0.35F);
                  event.setAmount(event.getAmount() * k);
               }

               Level var4 = boss.level();
               if (var4 instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)var4;
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 1.1, boss.getZ(), 8, 0.4, 0.7, 0.4, 0.05);
                  level.sendParticles(HatredBossAI.DARK_DUST, boss.getX(), boss.getY() + 1.1, boss.getZ(), 14, (double)0.5F, 0.8, (double)0.5F, 0.1);
               }

               Entity attacker = event.getSource().getEntity();
               if (boss.getPhase() >= 3 && attacker != null && !(attacker instanceof HatredBossEntity)) {
                  boss.getHatredBrain().requestCounter(boss);
               }

            } else {
               event.setCanceled(true);
            }
         }
      } else {
         le = event.getEntity();
         if (le instanceof ServerPlayer player) {
            if (!(player.level() instanceof ServerLevel)) {
               return;
            }

            CompoundTag pd = player.getPersistentData();
            int marks = pd.getInt("cti_hate_mark");
            if (marks > 0 && !player.isCreative() && !player.isSpectator()) {
               event.setAmount(event.getAmount() * (1.0F + 0.04F * (float)marks));
            }

            if (HatredBladeData.isSlainBlade(player.getMainHandItem())) {
               pd.putLong("cti_slain_last_hurt", player.level().getGameTime());
            }
         }

      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            onPlayerDeath(player);
         } else {
            Entity var4 = event.getSource().getEntity();
            if (var4 instanceof ServerPlayer) {
               ServerPlayer killer = (ServerPlayer)var4;
               ItemStack main = killer.getMainHandItem();
               if (HatredBladeData.isHatredBlade(main) && "pending".equals(HatredBladeData.state(main))) {
                  HatredBladeData.addHate(main, 2);
               }
            }

         }
      }
   }

   private static void onPlayerDeath(ServerPlayer player) {
      CompoundTag pd = player.getPersistentData();
      ServerLevel level = player.serverLevel();
      long now = level.getGameTime();
      boolean hasSlain = HatredBladeData.isSlainBlade(player.getOffhandItem());
      if (!hasSlain) {
         for(ItemStack s : player.getInventory().items) {
            if (HatredBladeData.isSlainBlade(s)) {
               hasSlain = true;
               break;
            }
         }
      }

      if (hasSlain) {
         CompoundTag d = new CompoundTag();
         d.putDouble("x", player.getX());
         d.putDouble("y", player.getY());
         d.putDouble("z", player.getZ());
         d.putString("dim", level.dimension().location().toString());
         pd.put("cti_slain_debt_pos", d);
         pd.putLong("cti_slain_debt_due", now + 3L);
         if (player.experienceLevel > 0) {
            player.giveExperienceLevels(-(player.experienceLevel / 2));
         }
      }

      for(ItemStack s : player.getInventory().items) {
         if (isPreHatredBlade(s)) {
            HatredBladeData.addNeglect(s, 5);
         }
      }

      if (isPreHatredBlade(player.getOffhandItem())) {
         HatredBladeData.addNeglect(player.getOffhandItem(), 5);
      }

      pd.remove("cti_hate_mark");
      pd.remove("cti_hate_mark_decay");
      pd.remove("cti_hate_domain_stack");
      pd.remove("cti_hate_domain_time");
      pd.remove("cti_hate_domain_decay");
      pd.remove("cti_hate_domain_dmg");
      pd.putInt("cti_hate_away", 0);
   }

   public static void onBossDefeated(HatredBossEntity boss, DamageSource source) {
      if (boss != null && !boss.level().isClientSide()) {
         Level var3 = boss.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            CompoundTag bladeTag = boss.getBladeTag() == null ? new CompoundTag() : boss.getBladeTag().copy();
            CompoundTag rec = HatredBladeData.recordOf(bladeTag);
            if (!rec.getBoolean("drops_cursed_blade")) {
               rec.putBoolean("drops_cursed_blade", true);
               rec.putBoolean("soul_dead", true);
               rec.putString("boss_state", "defeated");
               rec.putInt("phase", 3);
               Vec3 c = boss.position().add((double)0.0F, 1.2, (double)0.0F);
               ItemStack sword = makeCursedBlade(bladeTag);
               UUID ownerId = boss.getOwnerUuid();
               ServerPlayer owner = ownerId != null && boss.getServer() != null ? boss.getServer().getPlayerList().getPlayer(ownerId) : null;
               if (owner != null) {
                  CompoundTag pd = owner.getPersistentData();
                  pd.putBoolean("cti_hatred_slain", true);
                  clearFight(owner, pd);
                  owner.getInventory().placeItemBackInInventory(sword);
                  StoryJournal.advance(sword, "branch");
                  StoryDirector.play(owner, sword, "hatred_end");
                  Msg.important(owner, "message.contract_spirit.hatred_boss_slain");
                  giveOptionalMaterials(level, c, owner);
               } else {
                  ItemEntity sw = new ItemEntity(level, c.x, c.y, c.z, sword);
                  sw.setPickUpDelay(20);
                  level.addFreshEntity(sw);
                  giveOptionalMaterials(level, c, (ServerPlayer)null);
               }

               level.playSound((Player)null, c.x, c.y, c.z, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 0.45F, 0.5F);
               level.playSound((Player)null, c.x, c.y, c.z, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.HOSTILE, 0.8F, 0.5F);
               level.playSound((Player)null, c.x, c.y, c.z, SoundEvents.ALLAY_DEATH, SoundSource.HOSTILE, 0.35F, 0.8F);
               level.playSound((Player)null, c.x, c.y, c.z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.0F, 0.6F);
               level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 90, 1.2, 1.3, 1.2, 0.12);
               level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 50, (double)1.0F, 1.2, (double)1.0F, 0.08);
               level.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 40, (double)1.0F, 1.2, (double)1.0F, 0.06);
               level.sendParticles(HatredBossAI.DARK_DUST, c.x, c.y, c.z, 70, 1.6, 1.4, 1.6, 0.2);
               level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 40, 2.2, 1.2, 2.2, 0.05);
            }
         }
      }
   }

   public static ItemStack makeCursedBlade(CompoundTag bladeTag) {
      CompoundTag root = bladeTag == null ? new CompoundTag() : bladeTag.copy();
      HatredBladeData.markDefeated(root);
      root.putBoolean("cti_no_spirit", true);
      ItemStack sword = ExtremeBladeHandler.makeSlainSword(root);
      CompoundTag sr = sword.getOrCreateTag();
      sr.putBoolean("cti_no_spirit", true);
      sr.remove("ContractTetra");
      sr.remove("CTEmo");
      sr.remove("CTEmoPinned");
      HatredBladeData.markDefeated(sr);
      SoulAppearance.refresh(sword);
      return sword;
   }

   private static void giveOptionalMaterials(ServerLevel level, Vec3 at, ServerPlayer owner) {
      RandomSource rnd = level.getRandom();
      List<ItemStack> mats = new ArrayList();
      mats.add(new ItemStack((ItemLike)ModItems.SPIRIT_EMBER.get(), 1 + rnd.nextInt(2)));
      mats.add(new ItemStack((ItemLike)ModItems.MEMORY_SHARD.get(), 1));
      mats.add(new ItemStack((ItemLike)ModItems.SOUL_BLADE_CORE.get(), 1));

      for(ItemStack s : mats) {
         if (!s.isEmpty()) {
            if (owner != null) {
               owner.getInventory().placeItemBackInInventory(s);
            } else {
               ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, s);
               e.setPickUpDelay(20);
               level.addFreshEntity(e);
            }
         }
      }

   }

   private static HatredBossEntity findBoss(MinecraftServer server, UUID id) {
      if (server != null && id != null) {
         for(ServerLevel lv : server.getAllLevels()) {
            Entity var5 = lv.getEntity(id);
            if (var5 instanceof HatredBossEntity) {
               HatredBossEntity b = (HatredBossEntity)var5;
               return b;
            }
         }

         return null;
      } else {
         return null;
      }
   }

}
