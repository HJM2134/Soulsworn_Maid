package com.yourname.contractspirit.maid;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.combat.SoulAppearance;
import com.yourname.contractspirit.combat.StoryDirector;
import com.yourname.contractspirit.combat.StoryJournal;
import com.yourname.contractspirit.combat.UnionHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class MaidEntityManager {
   public static final String DEPLOY_TAG = "contract_spirit_deploy";

   private MaidEntityManager() {
   }

   private static ItemStack findBlade(Player player) {
      ItemStack main = player.getMainHandItem();
      if (!main.isEmpty() && ItemCompat.isContractBlade(main)) {
         return main;
      } else {
         ItemStack off = player.getOffhandItem();
         return !off.isEmpty() && ItemCompat.isContractBlade(off) ? off : ItemStack.EMPTY;
      }
   }

   public static void cycleSummonMode(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null) {
            if (UnionHandler.isActive(cw)) {
               Msg.important(player, "message.contract_spirit.union_locked");
            } else if (!cw.hasInjectedSpirit()) {
               Msg.important(player, "message.contract_spirit.no_spirit");
            } else if (cw.getSpiritLevel() < 2) {
               Msg.important(player, "message.contract_spirit.need_awakened");
            } else {
               SummonMode mode = cw.getSummonMode();
               if (mode == SummonMode.OFF) {
                  cw.setSummonMode(SummonMode.SHADOW_COATTACK);
                  Msg.important(player, "message.contract_spirit.mode.shadow");
               } else if (mode == SummonMode.SHADOW_COATTACK) {
                  if (cw.getStoredMaidData().isEmpty()) {
                     Msg.important(player, "message.contract_spirit.need_maid");
                     return;
                  }

                  if (cw.isRealMaidOut()) {
                     Msg.important(player, "message.contract_spirit.already_out");
                     return;
                  }

                  if (cw.getSpiritLevel() < 3) {
                     Msg.important(player, "message.contract_spirit.summon_need_manifest", cw.getSpiritLevel());
                     return;
                  }

                  if (!releaseRealMaid(player, cw)) {
                     Msg.important(player, "message.contract_spirit.release_failed");
                     return;
                  }

                  cw.setSummonMode(SummonMode.REAL_MAID);
                  Msg.important(player, "message.contract_spirit.maid_released");
               } else {
                  if (cw.isRealMaidOut()) {
                     recallRealMaid(player, cw);
                  }

                  cw.setSummonMode(SummonMode.OFF);
                  Msg.important(player, "message.contract_spirit.maid_recalled");
               }

               Msg.sync(player);
            }
         }
      } else {
         Msg.important(player, "message.contract_spirit.need_blade");
      }
   }

   public static boolean releaseRealMaid(ServerPlayer player, IContractWeapon cw) {
      if (player != null && cw != null) {
         if (cw.getSpiritLevel() < 2) {
            Msg.important(player, "message.contract_spirit.need_awakened");
            return false;
         } else if (cw.getSpiritLevel() < 3) {
            Msg.important(player, "message.contract_spirit.summon_need_manifest", cw.getSpiritLevel());
            return false;
         } else if (cw.isRealMaidOut()) {
            return false;
         } else {
            CompoundTag tag = cw.getStoredMaidData();
            if (tag != null && !tag.isEmpty()) {
               ServerLevel level = player.serverLevel();
               Vec3 look = player.getLookAngle();
               Vec3 pos = new Vec3(player.getX() + look.x * 1.6, player.getY(), player.getZ() + look.z * 1.6);
               Entity maid = TlmMaidCompat.spawnFromTag(level, player, tag.copy(), pos);
               if (maid == null) {
                  return false;
               } else {
                  maid.addTag("contract_spirit_deploy");
                  cw.setDeployedMaidUuid(maid.getUUID());
                  cw.setRealMaidOut(true);
                  cw.setStoredMaidData(TlmMaidCompat.stripCarriedItems(tag));
                  Advancements.award(player, "maid_manifest");
                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static void recallRealMaid(ServerPlayer player, IContractWeapon cw) {
      if (player != null && cw != null) {
         Entity maid = getDeployedMaid(player, cw);
         if (maid != null) {
            CompoundTag rec = TlmMaidCompat.capture(maid);
            if (!rec.isEmpty()) {
               cw.setStoredMaidData(rec);
            }

            maid.discard();
         }

         cw.setRealMaidOut(false);
         cw.setDeployedMaidUuid((UUID)null);
      }
   }

   public static Entity getDeployedMaid(Player player, IContractWeapon cw) {
      if (player != null && cw != null) {
         UUID id = cw.getDeployedMaidUuid();
         if (id == null) {
            return null;
         } else {
            Level var4 = player.level();
            if (var4 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var4;
               Entity e = level.getEntity(id);
               return e != null && e.isAlive() ? e : null;
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static void onPlayerTick(ServerPlayer player) {
      if (player != null) {
         ItemStack stack = findBlade(player);
         if (!stack.isEmpty()) {
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
            if (cw != null && cw.isRealMaidOut()) {
               if (getDeployedMaid(player, cw) == null) {
                  cw.setRealMaidOut(false);
                  cw.setDeployedMaidUuid((UUID)null);
                  if (cw.getSummonMode() == SummonMode.REAL_MAID) {
                     cw.setSummonMode(SummonMode.SHADOW_COATTACK);
                  }

                  Msg.important(player, "message.contract_spirit.maid_auto_recalled");
               }

            }
         }
      }
   }

   public static boolean bindMaid(ServerPlayer player, Entity maid, IContractWeapon cw) {
      if (player != null && maid != null && cw != null) {
         if (TlmMaidCompat.isDisplayMaid(maid)) {
            return false;
         } else if (!cw.hasInjectedSpirit()) {
            Msg.important(player, "message.contract_spirit.no_spirit");
            return false;
         } else if (cw.getStoredMaidData().isEmpty() && !cw.isRealMaidOut()) {
            if (!TlmMaidCompat.isOwnedBy(maid, player)) {
               Msg.important(player, "message.contract_spirit.not_owner");
               return false;
            } else {
               CompoundTag tag = TlmMaidCompat.capture(maid);
               tag.remove("UUID");
               String name = TlmMaidCompat.nameOf(maid);
               cw.setStoredMaidData(tag);
               cw.setBoundMaidUuid(maid.getUUID());
               cw.setBoundMaidName(name);
               maid.discard();
               Msg.important(player, "message.contract_spirit.maid_bound", name);
               if (cw.getSpiritLevel() < 2) {
                  Msg.important(player, "message.contract_spirit.bind_awakens_hint", name);
               }

               Msg.sync(player);
               return true;
            }
         } else {
            Msg.important(player, "message.contract_spirit.already_bound");
            return false;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
      if (!event.getLevel().isClientSide) {
         Player var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            Entity target = event.getTarget();
            if (TlmMaidCompat.isMaidEntity(target)) {
               if (player.isShiftKeyDown()) {
                  ItemStack stack = player.getMainHandItem();
                  if (!stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
                     IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
                     if (cw != null) {
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        if (bindMaid(player, target, cw)) {
                           SoulAppearance.refresh(stack);
                           StoryJournal.advance(stack, "bond");
                           StoryDirector.play(player, stack, "bond");
                        }

                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDisplayInteract(PlayerInteractEvent.EntityInteract event) {
      if (!event.getEntity().level().isClientSide) {
         if (TlmMaidCompat.isDisplayMaid(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
         }
      }
   }

   @SubscribeEvent
   public static void onDisplayInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
      if (!event.getEntity().level().isClientSide) {
         if (TlmMaidCompat.isDisplayMaid(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
         }
      }
   }

   @SubscribeEvent
   public static void onDisplayMaidAttack(LivingAttackEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity src = event.getSource().getEntity();
         if (src == null) {
            src = event.getSource().getDirectEntity();
         }

         if (TlmMaidCompat.isDisplayMaid(src)) {
            event.setCanceled(true);
         }

      }
   }
}
