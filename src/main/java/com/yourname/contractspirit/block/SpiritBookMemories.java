package com.yourname.contractspirit.block;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.EternalBond;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.imbue.SpiritImprints;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.tetra.registration.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

/**
 * 契灵书里的「记忆点」：按旅程顺序排列的攻略条目。
 * 条件达成后条目亮起，由玩家在书页上亲手点亮；点亮状态跟随玩家存档。
 */
public final class SpiritBookMemories {
   public static final String[] IDS = {
      "between_pages", "first_bond", "seven_emotions", "manifest", "naming_polar",
      "first_imprint", "soul_materials", "forge_works", "eternal_bond", "supreme"
   };
   public static final int COUNT = IDS.length;
   private static final String KEY = "ct_memories";

   private SpiritBookMemories() {
   }

   public static int litMask(Player player) {
      return player.getPersistentData().getInt(KEY);
   }

   public static boolean isLit(Player player, int idx) {
      return idx >= 0 && idx < COUNT && (litMask(player) & 1 << idx) != 0;
   }

   public static String nameKey(int idx) {
      return "book.contract_spirit.memory." + IDS[idx] + ".name";
   }

   public static String clueKey(int idx) {
      return "book.contract_spirit.memory." + IDS[idx] + ".clue";
   }

   public static String textKey(int idx) {
      return "book.contract_spirit.memory." + IDS[idx] + ".text";
   }

   public static Component name(int idx) {
      return Component.translatable(nameKey(idx));
   }

   /** 展示用的契约刀：主手优先，否则取背包里第一把。 */
   public static ItemStack findBlade(Player player) {
      ItemStack main = player.getMainHandItem();
      if (ItemCompat.isContractBlade(main)) {
         return main;
      }
      Inventory inv = player.getInventory();
      for (ItemStack st : inv.items) {
         if (ItemCompat.isContractBlade(st)) {
            return st;
         }
      }
      for (ItemStack st : inv.offhand) {
         if (ItemCompat.isContractBlade(st)) {
            return st;
         }
      }
      return ItemStack.EMPTY;
   }

   private static void forEachBlade(Player player, java.util.function.Consumer<ItemStack> fn) {
      Inventory inv = player.getInventory();
      for (ItemStack st : inv.items) {
         if (ItemCompat.isContractBlade(st)) {
            fn.accept(st);
         }
      }
      for (ItemStack st : inv.offhand) {
         if (ItemCompat.isContractBlade(st)) {
            fn.accept(st);
         }
      }
   }

   public static boolean canReach(Player player, ItemStack blade, int idx) {
      switch (idx) {
         case 0:
            return true;
         case 1:
            return ItemCompat.isContractBlade(blade) || !findBlade(player).isEmpty();
         case 2: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               for (int i = 0; i < 7; i++) {
                  if (EmotionDynamics.levelOf(EmotionDynamics.progress(st, i)) >= 2) {
                     hit[0] = true;
                  }
               }
            });
            return hit[0];
         }
         case 3: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               if (SpiritImprints.spiritLevel(st) >= 2) {
                  hit[0] = true;
               }
            });
            return hit[0];
         }
         case 4: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               if (!ExtremeBladeHandler.formOf(st).isEmpty() || !ExtremeBladeHandler.normalTarget(st).isEmpty()) {
                  hit[0] = true;
               }
            });
            return hit[0];
         }
         case 5: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               if (SpiritImprints.branchCount(st) > 0) {
                  hit[0] = true;
               }
            });
            return hit[0];
         }
         case 6: {
            RegistryObject<Item>[] mats = new RegistryObject[]{
               ModItems.WARM_JADE_DEW, ModItems.GRUDGE_SAND, ModItems.FROST_ESSENCE, ModItems.RING_BRONZE,
               ModItems.MEMORY_JADE, ModItems.BINDING_ROPE, ModItems.BELL_PETAL, ModItems.TEAR_CRYSTAL,
               ModItems.HARVEST_EAR, ModItems.CORRODED_IRON, ModItems.FELLOWSHIP_WOOD, ModItems.SWORD_MARROW,
               ModItems.RADIANCE_MARROW, ModItems.TWIN_PACT_SHARD, ModItems.FRENZY_SHARD, ModItems.PACT_PAPER,
               ModItems.SOUL_SILK, ModItems.SPIRIT_RESIN, ModItems.SOUL_IRON, ModItems.REPOSE_WOOD
            };
            for (RegistryObject<Item> ro : mats) {
               if (player.getInventory().contains(ro.get().getDefaultInstance())) {
                  return true;
               }
            }
            return false;
         }
         case 7: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               if (SpiritImprints.coreStable(st) || SpiritImprints.forgeTier(st) > 0) {
                  hit[0] = true;
               }
            });
            return hit[0];
         }
         case 8:
            return EternalBond.bonded(player);
         case 9: {
            boolean[] hit = {false};
            forEachBlade(player, st -> {
               if ("supreme".equals(ExtremeBladeHandler.formOf(st))) {
                  hit[0] = true;
               }
            });
            return hit[0];
         }
         default:
            return false;
      }
   }

   public static int availableMask(ServerPlayer player, ItemStack blade) {
      int m = 0;
      int lit = litMask(player);
      for (int i = 0; i < COUNT; i++) {
         if ((lit & 1 << i) == 0 && canReach(player, blade, i)) {
            m |= 1 << i;
         }
      }
      return m;
   }

   public static boolean tryLight(ServerPlayer player, int idx) {
      if (idx < 0 || idx >= COUNT || isLit(player, idx)) {
         return false;
      }
      ItemStack blade = findBlade(player);
      if (!canReach(player, blade, idx)) {
         return false;
      }
      CompoundTag tag = player.getPersistentData();
      tag.putInt(KEY, litMask(player) | 1 << idx);
      return true;
   }
}
