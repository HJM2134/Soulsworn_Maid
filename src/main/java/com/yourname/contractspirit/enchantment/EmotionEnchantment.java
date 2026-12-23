package com.yourname.contractspirit.enchantment;

import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.registries.ForgeRegistries;

public class EmotionEnchantment extends Enchantment {
   private final int maxLevel;
   private final int minLevel;
   private final int basePower;

   public EmotionEnchantment(Enchantment.Rarity rarity, int maxLevel, int minLevel, int basePower) {
      super(rarity, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
      this.maxLevel = maxLevel;
      this.minLevel = minLevel;
      this.basePower = basePower;
   }

   public int getMinLevel() {
      return this.minLevel;
   }

   public int getMaxLevel() {
      return this.maxLevel;
   }

   public int getMinCost(int level) {
      return this.basePower + Math.max(0, level - 1) * (this.basePower + 6);
   }

   public int getMaxCost(int level) {
      return this.getMinCost(level) + 30;
   }

   public boolean canEnchant(ItemStack stack) {
      if (this.isLegacyEmotion()) {
         return false;
      }
      if (stack.isEmpty()) {
         return false;
      } else {
         String id = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
         boolean blade = id.startsWith("slashblade:") || id.equals("contract_tetra_integ:soul_forged_blade") || id.equals("blade_tetra:modular_slashblade");
         if (!blade) {
            return false;
         } else {
            CompoundTag tag = stack.getTag();
            return tag != null && tag.getCompound("ContractTetra").getInt("spirit") >= 1;
         }
      }
   }

   private boolean isLegacyEmotion() {
      ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(this);
      return key != null && "contract_spirit".equals(key.getNamespace()) && EmotionEnchantHandler.colorOf(key.getPath()) != null;
   }

   @Override
   public boolean isDiscoverable() {
      return !this.isLegacyEmotion();
   }

   @Override
   public boolean isTradeable() {
      return !this.isLegacyEmotion();
   }

   @Override
   public boolean isTreasureOnly() {
      return this.isLegacyEmotion();
   }

   @Override
   public boolean canApplyAtEnchantingTable(ItemStack stack) {
      return !this.isLegacyEmotion() && super.canApplyAtEnchantingTable(stack);
   }

   @Override
   public Component getFullname(int level) {
      ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(this);
      ChatFormatting color = key != null && "contract_spirit".equals(key.getNamespace()) ? EmotionEnchantHandler.colorOf(key.getPath()) : null;
      if (color != null) {
         return Component.translatable(this.getDescriptionId()).append(" ").append(Component.translatable("enchantment.level." + level)).withStyle(color);
      }
      return super.getFullname(level);
   }
}
