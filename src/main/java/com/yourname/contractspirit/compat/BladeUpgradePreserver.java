package com.yourname.contractspirit.compat;

import com.yourname.contractspirit.util.Advancements;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class BladeUpgradePreserver {
   private BladeUpgradePreserver() {
   }

   @SubscribeEvent
   public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
      ItemStack result = event.getCrafting();
      if (!result.isEmpty() && ItemCompat.isContractBlade(result)) {
         CompoundTag best = null;
         int bestSpirit = 0;

         for(int i = 0; i < event.getInventory().getContainerSize(); ++i) {
            ItemStack in = event.getInventory().getItem(i);
            if (!in.isEmpty()) {
               CompoundTag tag = in.getTag();
               if (tag != null && tag.contains("ContractTetra", 10)) {
                  CompoundTag root = tag.getCompound("ContractTetra");
                  int spirit = root.getInt("spirit");
                  if (spirit > bestSpirit) {
                     bestSpirit = spirit;
                     best = root;
                  }
               }
            }
         }

         if (best != null) {
            CompoundTag out = result.getOrCreateTag();
            if (out.contains("ContractTetra", 10)) {
               CompoundTag merged = best.copy();
               CompoundTag existing = out.getCompound("ContractTetra");

               for(String key : existing.getAllKeys()) {
                  merged.put(key, existing.get(key).copy());
               }

               out.put("ContractTetra", merged);
            } else {
               out.put("ContractTetra", best.copy());
            }

            Player var13 = event.getEntity();
            if (var13 instanceof ServerPlayer) {
               ServerPlayer sp = (ServerPlayer)var13;
               Advancements.award(sp, "inherit");
            }

         }
      }
   }
}
