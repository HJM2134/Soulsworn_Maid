package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SoulCoreInteractHandler {
   public static final String SOUL_CORE_ID = "contract_spirit:soul_blade_core";
   private static final String LEGACY_SOUL_CORE_ID = "contract_tetra_integ:soul_blade_core";

   private SoulCoreInteractHandler() {
   }

   private static boolean isSoulCore(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String id = ItemCompat.id(stack);
         return "contract_spirit:soul_blade_core".equals(id) || "contract_tetra_integ:soul_blade_core".equals(id);
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         ItemStack var9 = event.getItemStack();
         ItemStack main = player.getMainHandItem();
         ItemStack off = player.getOffhandItem();
         boolean coreHeld = isSoulCore(var9);
         boolean bladeWithCoreOff = ItemCompat.isContractBlade(main) && isSoulCore(off);
         if (coreHeld || bladeWithCoreOff) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            ItemStack weapon;
            ItemStack core;
            if (coreHeld) {
               core = var9;
               weapon = player.getMainHandItem() == var9 ? off : main;
            } else {
               weapon = main;
               core = off;
            }

            if (!weapon.isEmpty() && ItemCompat.isContractBlade(weapon)) {
               if (!TwinBladeHandler.isTwin(weapon) || !TwinBladeHandler.tryAwakenSecond(player, weapon, core)) {
                  SpiritRitualManager.useCore(player, weapon, core);
               }
            } else {
               Msg.important(player, "message.contract_spirit.need_offhand_blade");
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
      Player var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         ServerLevel var8 = player.serverLevel();
         BlockPos pos = event.getPos();
         if (BloodSacrificeManager.isAltar(var8, pos)) {
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            ItemStack core = isSoulCore(main) ? main : (isSoulCore(off) ? off : ItemStack.EMPTY);
            if (!core.isEmpty()) {
               event.setCanceled(true);
               event.setCancellationResult(InteractionResult.SUCCESS);
               BloodSacrificeManager.tryStart(player, pos, core);
            } else {
               if (!player.isShiftKeyDown() && BloodSacrificeManager.isAltarCenter(var8, pos)) {
                  ItemStack blade = ItemCompat.isContractBlade(main) ? main : (ItemCompat.isContractBlade(off) ? off : ItemStack.EMPTY);
                  if (!blade.isEmpty()) {
                     event.setCanceled(true);
                     event.setCancellationResult(InteractionResult.SUCCESS);
                     BloodSacrificeManager.placeBladeAtCenter(player, pos, blade);
                     return;
                  }
               }

               BloodSacrificeManager.scheduleCheck(player, pos);
            }
         }
      }
   }
}
