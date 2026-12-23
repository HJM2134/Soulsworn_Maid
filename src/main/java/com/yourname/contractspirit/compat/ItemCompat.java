package com.yourname.contractspirit.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class ItemCompat {
   private ItemCompat() {
   }

   public static String id(ItemStack stack) {
      return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
   }

   public static boolean isSlashBlade(ItemStack stack) {
      String id = id(stack);
      return id.startsWith("slashblade:") && id.contains("slashblade");
   }

   public static boolean isMurasame(ItemStack stack) {
      return id(stack).startsWith("murasame:");
   }

   public static boolean isAnnihilationBlade(ItemStack stack) {
      String id = id(stack);
      return id.startsWith("annihilationblade:") && id.contains("annihilation_blade");
   }

   public static boolean isBladeTetraModular(ItemStack stack) {
      String id = id(stack);
      return id.equals("blade_tetra:modular_slashblade") || id.startsWith("blade_tetra:modular") || id.startsWith("tetra:") && id.contains("slashblade");
   }

   public static boolean isTetraModular(ItemStack stack) {
      return id(stack).startsWith("tetra:modular");
   }

   public static boolean isSoulForgedBlade(ItemStack stack) {
      return id(stack).equals("contract_tetra_integ:soul_forged_blade");
   }

   public static boolean isContractBlade(ItemStack stack) {
      return !stack.isEmpty() && (isSlashBlade(stack) || isMurasame(stack) || isBladeTetraModular(stack) || isTetraModular(stack) || isSoulForgedBlade(stack));
   }

   public static boolean isContractWeapon(ItemStack stack) {
      return isContractBlade(stack);
   }
}
