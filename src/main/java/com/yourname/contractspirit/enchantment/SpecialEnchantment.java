package com.yourname.contractspirit.enchantment;

import com.yourname.contractspirit.compat.ItemCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class SpecialEnchantment extends Enchantment {
   private final int basePower;

   public SpecialEnchantment(Enchantment.Rarity rarity, int basePower) {
      super(rarity, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
      this.basePower = basePower;
   }

   public int getMinLevel() {
      return 1;
   }

   public int getMaxLevel() {
      return 1;
   }

   public int getMinCost(int level) {
      return this.basePower;
   }

   public int getMaxCost(int level) {
      return this.basePower + 30;
   }

   public boolean canEnchant(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (!ItemCompat.isContractBlade(stack)) {
            return false;
         } else {
            CompoundTag tag = stack.getTag();
            return tag != null && tag.getCompound("ContractTetra").getInt("spirit") >= 1;
         }
      } else {
         return false;
      }
   }

   public boolean canApplyAtEnchantingTable(ItemStack stack) {
      return false;
   }

   public boolean isTreasureOnly() {
      return true;
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }

   public boolean isAllowedOnBooks() {
      return false;
   }

   public boolean isCurse() {
      return false;
   }
}
