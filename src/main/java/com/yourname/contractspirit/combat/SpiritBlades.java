package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.compat.ItemCompat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class SpiritBlades {
   public static final String GUIDE_KEY = "item.contract_spirit.guide_blade";
   public static final String MOON_KEY = "item.contract_spirit.moon_blade";
   public static final String OATH_KEY = "item.contract_spirit.oath_blade";
   public static final String TRINE_KEY = "item.contract_spirit.trine_blade";

   private SpiritBlades() {
   }

   public static String keyOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         return tag != null && tag.contains("bladeState", 10) ? tag.getCompound("bladeState").getString("translationKey") : "";
      } else {
         return "";
      }
   }

   public static boolean isGuide(ItemStack s) {
      return "item.contract_spirit.guide_blade".equals(keyOf(s));
   }

   public static boolean isMoon(ItemStack s) {
      return "item.contract_spirit.moon_blade".equals(keyOf(s));
   }

   public static boolean isOath(ItemStack s) {
      return "item.contract_spirit.oath_blade".equals(keyOf(s));
   }

   public static boolean isTrine(ItemStack s) {
      return "item.contract_spirit.trine_blade".equals(keyOf(s));
   }

   public static boolean isSpecial(ItemStack s) {
      return isGuide(s) || isMoon(s) || isOath(s) || isTrine(s);
   }

   public static String shortKey(ItemStack s) {
      if (isGuide(s)) {
         return "guide";
      } else if (isMoon(s)) {
         return "moon";
      } else if (isOath(s)) {
         return "oath";
      } else {
         return isTrine(s) ? "trine" : "none";
      }
   }

   public static String tooltipKey(ItemStack s) {
      if (isGuide(s)) {
         return "tooltip.contract_spirit.guide_blade";
      } else if (isMoon(s)) {
         return "tooltip.contract_spirit.moon_blade";
      } else if (isOath(s)) {
         return "tooltip.contract_spirit.oath_blade";
      } else {
         return isTrine(s) ? "tooltip.contract_spirit.trine_blade" : "";
      }
   }

   public static int expMult(ItemStack s) {
      return !isGuide(s) && !isTrine(s) ? 1 : 2;
   }

   public static int guardExtra(ItemStack s) {
      return !isMoon(s) && !isTrine(s) ? 0 : 1;
   }

   public static float killHealBonus(ItemStack s) {
      if (isTrine(s)) {
         return 0.75F;
      } else if (isOath(s)) {
         return 0.5F;
      } else {
         return isGuide(s) ? 0.25F : 0.0F;
      }
   }

   public static int nightTicksMult(ItemStack s) {
      return !isTrine(s) && !isMoon(s) ? 1 : 2;
   }

   public static float formPowerMult(ItemStack s) {
      if (isTrine(s)) {
         return 1.3F;
      } else {
         return isOath(s) ? 1.05F : 1.0F;
      }
   }

   public static double incomingMult(ItemStack s) {
      if (isTrine(s)) {
         return 0.95;
      } else {
         return isOath(s) ? 0.97 : (double)1.0F;
      }
   }

   public static int liberationTicksBonus(ItemStack s) {
      if (isTrine(s)) {
         return 90;
      } else {
         return isOath(s) ? 40 : 0;
      }
   }

   public static int liberationCostReduction(ItemStack s) {
      if (isTrine(s)) {
         return 6;
      } else {
         return isOath(s) ? 4 : 0;
      }
   }

   public static double liberationBonus(ItemStack s) {
      if (isTrine(s)) {
         return 0.18;
      } else {
         return isOath(s) ? 0.1 : (double)0.0F;
      }
   }

   public static boolean transformToOath(ServerPlayer player) {
      ItemStack target = null;
      ItemStack main = player.getMainHandItem();
      if (!main.isEmpty() && ItemCompat.isContractBlade(main) && !isOath(main) && !isTrine(main)) {
         target = main;
      }

      if (target == null) {
         ItemStack off = player.getOffhandItem();
         if (!off.isEmpty() && ItemCompat.isContractBlade(off) && !isOath(off) && !isTrine(off)) {
            target = off;
         }
      }

      if (target == null) {
         return false;
      } else {
         CompoundTag tag = target.getOrCreateTag();
         if (!tag.contains("bladeState", 10)) {
            return false;
         } else {
            CompoundTag bs = tag.getCompound("bladeState");
            bs.putString("translationKey", "item.contract_spirit.oath_blade");
            bs.putDouble("baseAttackModifier", (double)5.0F);
            bs.putInt("maxDamage", 150);
            bs.putString("ModelName", "contract_spirit:model/named/oath.obj");
            bs.putString("TextureName", "contract_spirit:model/named/oath.png");
            bs.putInt("SummonedSwordColor", 16767936);
            tag.put("bladeState", bs);
            SoulAppearance.refresh(target);
            StoryJournal.advance(target, "bond");
            StoryDirector.play(player, target, "oath");
            return true;
         }
      }
   }

   public static void ambient(ServerLevel level, ServerPlayer player, ItemStack held) {
      if (held != null && !held.isEmpty() && isSpecial(held)) {
         double x = player.getX();
         double y = player.getY() + 1.1;
         double z = player.getZ();
         if (isGuide(held)) {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 2, 0.35, 0.4, 0.35, 0.01);
         }

         if (isMoon(held)) {
            level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 3, 0.45, 0.45, 0.45, 0.4);
         }

         if (isOath(held)) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 2, 0.35, 0.4, 0.35, 0.01);
         }

         if (isTrine(held)) {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 2, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
            level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 2, (double)0.5F, (double)0.5F, (double)0.5F, (double)0.5F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 2, (double)0.5F, (double)0.5F, (double)0.5F, 0.02);
         }

      }
   }
}
