package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.combat.special.SpecialEnchantHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.maid.TlmMaidCompat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SpiritProjectionService {
   public static final String PROJ_TAG = "cti_spirit_projection";
   private static final Map<UUID, Track> TRACK = new HashMap();
   private static final Map<UUID, Integer> RETRY = new HashMap();

   private SpiritProjectionService() {
   }

   private static IContractWeapon resolve(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   private static boolean wantsProjection(IContractWeapon cw) {
      return cw != null && cw.getSpiritLevel() >= 2 && !cw.isRealMaidOut() && !cw.isUnionActive() && !cw.getStoredMaidData().isEmpty();
   }

   private static ItemStack findHeld(Player player) {
      ItemStack main = player.getMainHandItem();
      if (wantsProjection(resolve(main))) {
         return main;
      } else {
         ItemStack off = player.getOffhandItem();
         return wantsProjection(resolve(off)) ? off : ItemStack.EMPTY;
      }
   }

   private static String identityOf(ItemStack stack, IContractWeapon cw) {
      SoulAppearance.Spec spec = SoulAppearance.specOf(stack);
      if (spec != null && spec.portraitKey != null && !spec.portraitKey.isEmpty()) {
         return spec.portraitKey;
      } else {
         CompoundTag tag = cw.getStoredMaidData();
         String var10000 = tag.getString("ModelId");
         return var10000 + "|" + tag.hashCode();
      }
   }

   private static Entity getProjection(Player player) {
      Track track = (Track)TRACK.get(player.getUUID());
      if (track == null) {
         return null;
      } else {
         Level var3 = player.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            Entity e = level.getEntity(track.entityId);
            if (e != null && e.isAlive() && e.getTags().contains("cti_spirit_projection")) {
               return e;
            } else {
               TRACK.remove(player.getUUID());
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static void clearProjection(ServerPlayer player) {
      Entity proj = getProjection(player);
      if (proj != null) {
         proj.discard();
      }

      TRACK.remove(player.getUUID());
      RETRY.remove(player.getUUID());
   }

   public static void tick(ServerPlayer player) {
      ItemStack held = findHeld(player);
      IContractWeapon cw = held.isEmpty() ? null : resolve(held);
      if (cw != null && wantsProjection(cw)) {
         String key = identityOf(held, cw);
         Track track = (Track)TRACK.get(player.getUUID());
         Entity proj = getProjection(player);
         if (proj != null && (track == null || !key.equals(track.key))) {
            proj.discard();
            TRACK.remove(player.getUUID());
            proj = null;
         }

         if (proj == null) {
            int retry = (Integer)RETRY.getOrDefault(player.getUUID(), 0);
            if (retry > 0) {
               RETRY.put(player.getUUID(), retry - 1);
               return;
            }

            proj = spawnProjection(player, cw, held, key);
            if (proj == null) {
               RETRY.put(player.getUUID(), 60);
               return;
            }

            RETRY.remove(player.getUUID());
         }

         follow(player, proj, held);
         trackNearbyThreat(player, proj, held);
         AppearanceFx.projection(player, proj, held, cw);
      } else {
         clearProjection(player);
      }
   }

   private static void trackNearbyThreat(ServerPlayer player, Entity projection, ItemStack held) {
      Track track = (Track)TRACK.get(player.getUUID());
      if (track != null) {
         float bonus = held == player.getMainHandItem() ? SpecialEnchantHandler.perceptionBonus(held) : 0.0F;
         if (bonus <= 0.0F) {
            track.sensedThreat = null;
         } else {
            double range = (double)8.0F * ((double)1.0F + (double)bonus);
            if (player.tickCount % 10 == 0) {
               track.sensedThreat = null;
               double nearest = range * range;

               for(Monster monster : player.serverLevel().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(range), LivingEntity::isAlive)) {
                  double distance = player.distanceToSqr(monster);
                  if (distance < nearest && !player.isAlliedTo(monster) && player.hasLineOfSight(monster)) {
                     nearest = distance;
                     track.sensedThreat = monster;
                  }
               }
            }

            Monster threat = track.sensedThreat;
            if (threat != null && threat.isAlive() && player.distanceToSqr(threat) <= range * range) {
               projection.lookAt(Anchor.EYES, threat.getEyePosition());
            }

         }
      }
   }

   private static Entity spawnProjection(ServerPlayer player, IContractWeapon cw, ItemStack held, String key) {
      ServerLevel level = player.serverLevel();
      Vec3 pos = wantedPos(player);
      Entity e = TlmMaidCompat.spawnDisplayFromTag(level, player, cw.getStoredMaidData(), pos);
      if (e == null) {
         return null;
      } else {
         e.addTag("cti_spirit_projection");
         e.getPersistentData().putBoolean("cti_spirit_projection", true);
         if (e instanceof Mob) {
            Mob mob = (Mob)e;
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setInvulnerable(true);
            mob.setSilent(true);
            mob.setPersistenceRequired();
            mob.setDeltaMovement(Vec3.ZERO);
         }

         e.setInvulnerable(true);
         e.setSilent(true);
         e.setNoGravity(true);
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            le.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
         }

         TRACK.put(player.getUUID(), new Track(e.getUUID(), key));
         SpiritSound.projection(player);
         AppearanceFx.projectionAppear(player, e, held);
         return e;
      }
   }

   private static Vec3 wantedPos(Player player) {
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      Vec3 right = new Vec3(-look.z, (double)0.0F, look.x);
      if (right.lengthSqr() < 1.0E-4) {
         right = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
      }

      right = right.normalize();
      return player.position().add(right.scale(0.95)).subtract(look.scale(0.35));
   }

   private static void follow(Player player, Entity proj, ItemStack held) {
      Vec3 pos = wantedPos(player);
      proj.moveTo(pos.x, player.getY(), pos.z, player.getYRot(), 0.0F);
      proj.setYHeadRot(player.getYHeadRot());
      proj.setDeltaMovement(Vec3.ZERO);
      if (proj instanceof LivingEntity le) {
         if (!ItemStack.matches(le.getMainHandItem(), held)) {
            le.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
         }
      }

   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      Entity ent = event.getEntity();
      if (ent instanceof Player player && !ent.level().isClientSide) {
         Entity proj = getProjection(player);
         if (proj instanceof LivingEntity le) {
            le.swing(InteractionHand.MAIN_HAND, true);
            if (event.getTarget() != null) {
               le.lookAt(Anchor.EYES, event.getTarget().getEyePosition());
            }
         }

      }
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getEntity() instanceof Player) {
            Player player = event.getEntity();
            Entity proj = getProjection(player);
            if (proj != null) {
               proj.discard();
            }

            TRACK.remove(player.getUUID());
            RETRY.remove(player.getUUID());
         }

      }
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide && event.getEntity().getPersistentData().getBoolean("cti_spirit_projection")) {
         event.getEntity().discard();
      }

   }

   public static boolean isProjection(Entity entity) {
      return entity != null && entity.getTags().contains("cti_spirit_projection");
   }

   public static void clear() {
      TRACK.clear();
      RETRY.clear();
   }

   private static final class Track {
      final UUID entityId;
      final String key;
      Monster sensedThreat;

      Track(UUID entityId, String key) {
         this.entityId = entityId;
         this.key = key;
      }
   }
}
