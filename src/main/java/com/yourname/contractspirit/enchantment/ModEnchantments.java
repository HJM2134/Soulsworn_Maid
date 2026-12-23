package com.yourname.contractspirit.enchantment;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModEnchantments {
   public static final DeferredRegister<Enchantment> ENCHANTMENTS;
   public static final RegistryObject<Enchantment> YEARNING;
   public static final RegistryObject<Enchantment> LOVE;
   public static final RegistryObject<Enchantment> OBSESSION;
   public static final RegistryObject<Enchantment> LOYALTY;
   public static final RegistryObject<Enchantment> HATRED;
   public static final RegistryObject<Enchantment> FEAR;
   public static final RegistryObject<Enchantment> JOY;
   public static final RegistryObject<Enchantment> SATIETY;
   public static final RegistryObject<Enchantment> HUNGER;
   public static final RegistryObject<Enchantment> XIANGSI_BING;
   public static final RegistryObject<Enchantment> LI_CHOU;
   public static final RegistryObject<Enchantment> ZHI_NIAN_CHENG_SHANG;
   public static final RegistryObject<Enchantment> YUAN_OU;
   public static final RegistryObject<Enchantment> SHI_XIN;
   public static final RegistryObject<Enchantment> TONG_MING;
   public static final RegistryObject<Enchantment> JI_HUN_CHAN_REN;
   public static final RegistryObject<Enchantment> NIE_YUAN;
   public static final RegistryObject<Enchantment> JING_YUAN;

   public ModEnchantments() {
   }

   public static int level(RegistryObject<Enchantment> enchant, ItemStack stack) {
      return stack != null && !stack.isEmpty() && enchant.get() != null ? EnchantmentHelper.getItemEnchantmentLevel((Enchantment)enchant.get(), stack) : 0;
   }

   static {
      ENCHANTMENTS = DeferredRegister.create(Registries.ENCHANTMENT, "contract_spirit");
      YEARNING = ENCHANTMENTS.register("yearning", () -> new EmotionEnchantment(Rarity.UNCOMMON, 5, 1, 10));
      LOVE = ENCHANTMENTS.register("love", () -> new EmotionEnchantment(Rarity.UNCOMMON, 5, 1, 12));
      OBSESSION = ENCHANTMENTS.register("obsession", () -> new EmotionEnchantment(Rarity.COMMON, 5, 1, 8));
      LOYALTY = ENCHANTMENTS.register("loyalty", () -> new EmotionEnchantment(Rarity.COMMON, 5, 1, 8));
      HATRED = ENCHANTMENTS.register("hatred", () -> new EmotionEnchantment(Rarity.RARE, 5, 1, 16));
      FEAR = ENCHANTMENTS.register("fear", () -> new EmotionEnchantment(Rarity.UNCOMMON, 5, 1, 10));
      JOY = ENCHANTMENTS.register("joy", () -> new EmotionEnchantment(Rarity.COMMON, 5, 1, 10));
      SATIETY = ENCHANTMENTS.register("satiety", () -> new EmotionEnchantment(Rarity.UNCOMMON, 10, 1, 10));
      HUNGER = ENCHANTMENTS.register("hunger", () -> new EmotionEnchantment(Rarity.RARE, 1, 1, 12));
      XIANGSI_BING = ENCHANTMENTS.register("xiangsi_bing", () -> new SpecialEnchantment(Rarity.RARE, 14));
      LI_CHOU = ENCHANTMENTS.register("li_chou", () -> new SpecialEnchantment(Rarity.UNCOMMON, 10));
      ZHI_NIAN_CHENG_SHANG = ENCHANTMENTS.register("zhi_nian_cheng_shang", () -> new SpecialEnchantment(Rarity.RARE, 14));
      YUAN_OU = ENCHANTMENTS.register("yuan_ou", () -> new SpecialEnchantment(Rarity.RARE, 14));
      SHI_XIN = ENCHANTMENTS.register("shi_xin", () -> new SpecialEnchantment(Rarity.VERY_RARE, 20));
      TONG_MING = ENCHANTMENTS.register("tong_ming", () -> new SpecialEnchantment(Rarity.RARE, 16));
      JI_HUN_CHAN_REN = ENCHANTMENTS.register("ji_hun_chan_ren", () -> new SpecialEnchantment(Rarity.UNCOMMON, 10));
      NIE_YUAN = ENCHANTMENTS.register("nie_yuan", () -> new SpecialEnchantment(Rarity.RARE, 14));
      JING_YUAN = ENCHANTMENTS.register("jing_yuan", () -> new SpecialEnchantment(Rarity.RARE, 16));
   }
}
