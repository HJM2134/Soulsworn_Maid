package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.maid.TlmMaidCompat;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import mods.flammpfeil.slashblade.SlashBlade.RegistryEvents;
import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import mods.flammpfeil.slashblade.util.AttackManager;
import mods.flammpfeil.slashblade.util.KnockBacks;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class ShadowMaidService {
   private static final List<Entry> ACTIVE = new ArrayList();
   private static final String SHADOW_TAG = "cti_shadow_projection";
   private static final int[] SLASH_COLOR_FALLBACK = new int[]{6742271};

   private ShadowMaidService() {
   }

   public static Entity spawn(ServerLevel level, ServerPlayer player, IContractWeapon cw, LivingEntity target) {
      Vec3 pos = findVisiblePosition(level, player);
      return spawnAt(level, player, cw, target, pos, true);
   }

   public static Entity spawnAt(ServerLevel level, Player player, IContractWeapon cw, LivingEntity target, Vec3 pos) {
      return spawnAt(level, player, cw, target, pos, false);
   }

   private static Entity spawnAt(ServerLevel level, Player player, IContractWeapon cw, LivingEntity target, Vec3 pos, boolean attackMode) {
      if (level != null && player != null) {
         CompoundTag tag = findMaidTag(player, cw);
         Entity maid = null;
         if (tag != null && !tag.isEmpty()) {
            maid = TlmMaidCompat.spawnDisplayFromTag(level, player, tag, pos);
         }

         if (maid == null) {
            maid = TlmMaidCompat.spawnNewMaid(level, pos);
         }

         if (maid == null) {
            return null;
         } else {
            if (maid instanceof Mob) {
               Mob mob = (Mob)maid;
               mob.setNoAi(true);
               mob.setNoGravity(true);
               mob.setInvulnerable(true);
               mob.setSilent(true);
               mob.setDeltaMovement(Vec3.ZERO);
            }

            maid.setInvulnerable(true);
            maid.setSilent(true);
            maid.getPersistentData().putBoolean("cti_shadow_projection", true);
            if (attackMode) {
               maid.setYRot(player.getYRot());
               maid.setYHeadRot(player.getYHeadRot());
               maid.setXRot(player.getXRot());
               if (maid instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)maid;
                  living.setItemSlot(EquipmentSlot.MAINHAND, player.getMainHandItem().copy());
               }
            } else if (target != null) {
               maid.lookAt(Anchor.EYES, target.getEyePosition());
            } else {
               maid.setYRot(player.getYRot());
               maid.setYHeadRot(player.getYHeadRot());
               maid.setXRot(0.0F);
            }

            try {
               Method m = maid.getClass().getMethod("setSwingingArms", Boolean.TYPE);
               m.invoke(maid, true);
            } catch (Throwable var9) {
            }

            if (maid instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)maid;
               living.swing(InteractionHand.MAIN_HAND, true);
            }

            if (attackMode && maid instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)maid;
               spawnSlash(level, living);
            }

            ACTIVE.add(new Entry(level.dimension(), maid.getUUID(), level.getGameTime() + 5L + (long)level.random.nextInt(5)));
            return maid;
         }
      } else {
         return null;
      }
   }

   private static void spawnSlash(ServerLevel level, LivingEntity maid) {
      ItemStack original = maid.getMainHandItem();
      EntitySlashEffect effect = null;

      try {
         effect = AttackManager.doSlash(maid, 90.0F);
      } catch (Throwable var14) {
      }

      if (effect == null) {
         Item fallback = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("slashblade", "slashblade"));
         if (fallback != null && fallback != Items.AIR) {
            try {
               maid.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(fallback));
               effect = AttackManager.doSlash(maid, 90.0F);
            } catch (Throwable var12) {
            } finally {
               maid.setItemSlot(EquipmentSlot.MAINHAND, original);
            }
         }
      }

      if (effect != null) {
         effect.setNoClip(true);
         effect.setDamage((double)0.0F);
         effect.setMute(true);
         effect.setCycleHit(false);
         effect.setLifetime(8);
      } else {
         try {
            EntitySlashEffect direct = new EntitySlashEffect(RegistryEvents.SlashEffect, level);
            Vec3 pos = maid.position().add((double)0.0F, (double)maid.getEyeHeight() * (double)0.75F, (double)0.0F).add(maid.getLookAngle().scale(0.3));
            direct.setPos(pos.x, pos.y, pos.z);
            direct.setShooter(maid);
            direct.setYRot(maid.getYRot());
            direct.setXRot(0.0F);
            direct.setRotationRoll(90.0F);
            direct.setColor(SLASH_COLOR_FALLBACK[0]);
            direct.setIsCritical(false);
            direct.setDamage((double)0.0F);
            direct.setNoClip(true);
            direct.setMute(true);
            direct.setCycleHit(false);
            direct.setLifetime(8);
            direct.setKnockBack(KnockBacks.cancel);
            level.addFreshEntity(direct);
         } catch (Throwable var11) {
         }

      }
   }

   private static Vec3 findVisiblePosition(ServerLevel level, ServerPlayer player) {
      for(int i = 0; i < 16; ++i) {
         float yawOffset = (level.random.nextFloat() * 2.0F - 1.0F) * 45.0F;
         double yaw = Math.toRadians((double)(player.getYRot() + yawOffset));
         Vec3 dir = new Vec3(-Math.sin(yaw), (double)0.0F, Math.cos(yaw));
         double distance = (double)1.25F + level.random.nextDouble() * 0.45;
         Vec3 candidate = player.position().add(dir.scale(distance));
         if (isVisiblePosition(level, player, candidate)) {
            return candidate;
         }
      }

      Vec3 lookForward = new Vec3(-Math.sin(Math.toRadians((double)player.getYRot())), (double)0.0F, Math.cos(Math.toRadians((double)player.getYRot())));
      return player.position().add(lookForward.scale(1.3));
   }

   private static boolean isVisiblePosition(ServerLevel level, ServerPlayer player, Vec3 candidate) {
      AABB box = new AABB(candidate.x - 0.32, candidate.y, candidate.z - 0.32, candidate.x + 0.32, candidate.y + (double)1.75F, candidate.z + 0.32);
      if (!level.noCollision(box)) {
         return false;
      } else {
         Vec3 eye = player.getEyePosition();
         Vec3 chest = new Vec3(candidate.x, candidate.y + 1.15, candidate.z);
         ClipContext clip = new ClipContext(eye, chest, Block.COLLIDER, Fluid.NONE, player);
         return level.clip(clip).getType() == Type.MISS;
      }
   }

   private static CompoundTag findMaidTag(Player player, IContractWeapon cw) {
      if (cw != null) {
         CompoundTag stored = cw.getStoredMaidData();
         if (!stored.isEmpty()) {
            return stored;
         }
      }

      try {
         List<Entity> candidates = player.level().getEntities(player, player.getBoundingBox().inflate((double)32.0F), (ex) -> TlmMaidCompat.isMaidEntity(ex) && TlmMaidCompat.isOwnedBy(ex, player));
         Entity nearest = null;
         double best = Double.MAX_VALUE;

         for(Entity e : candidates) {
            double d = e.distanceToSqr(player);
            if (d < best) {
               best = d;
               nearest = e;
            }
         }

         if (nearest != null) {
            return TlmMaidCompat.capture(nearest);
         }
      } catch (Throwable var10) {
      }

      return null;
   }

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         MinecraftServer server = event.getServer();
         ACTIVE.removeIf((entry) -> {
            ServerLevel level = server.getLevel(entry.dimension);
            if (level == null) {
               return true;
            } else if (level.getGameTime() < entry.expireGameTime) {
               return false;
            } else {
               Entity e = level.getEntity(entry.uuid);
               if (e != null) {
                  e.discard();
               }

               return true;
            }
         });
      }
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide && event.getEntity().getPersistentData().getBoolean("cti_shadow_projection")) {
         event.getEntity().discard();
      }

   }

   public static boolean isShadow(Entity entity) {
      return entity != null && entity.getPersistentData().getBoolean("cti_shadow_projection");
   }

   public static void clear() {
      ACTIVE.clear();
   }

   private static record Entry(ResourceKey<Level> dimension, UUID uuid, long expireGameTime) {
   }
}
