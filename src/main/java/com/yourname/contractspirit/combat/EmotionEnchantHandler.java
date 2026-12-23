package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public final class EmotionEnchantHandler {
   public static final String[] ENCH = new String[]{"yearning", "love", "obsession", "loyalty", "hatred", "fear", "joy"};
   public static final String[] COMBOS = new String[]{"ainian", "chiniao", "qiannian", "yuannian", "niai", "shenqing", "aihen", "buyu", "piankuang", "zhonglie", "aihenjiaojia"};

   private EmotionEnchantHandler() {
   }

   public static boolean isMurasameBlade(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         CompoundTag tag = stack.getTag();
         return tag != null && tag.contains("bladeState", 10) ? tag.getCompound("bladeState").getString("translationKey").startsWith("item.murasame.") : false;
      } else {
         return false;
      }
   }

   private static double boost(ItemStack stack) {
      return isMurasameBlade(stack) ? (double)1.5F : (double)1.0F;
   }

   private static boolean hasSpirit(ItemStack stack) {
      return SpiritPresence.hasMaidInside(stack);
   }

   public static int lvl(ItemStack stack, String name) {
      if (stack != null && !stack.isEmpty() && hasSpirit(stack)) {
         if ("yearning".equals(name)) {
            CompoundTag st = stack.getTag();
            return st == null ? 0 : Math.max(0, Math.min(5, st.getCompound("ContractTetra").getInt("spirit")));
         }
         int idx = emotionIndex(name);
         return idx <= 0 ? 0 : EmotionDynamics.levelOf(EmotionDynamics.progress(stack, idx));
      }
      return 0;
   }

   public static int emotionIndex(String name) {
      if (name == null) {
         return -1;
      }
      switch (name) {
         case "love": return 1;
         case "obsession": return 2;
         case "loyalty": return 3;
         case "hatred": return 4;
         case "fear": return 5;
         case "joy": return 6;
         default: return -1;
      }
   }

   public static ChatFormatting colorOf(String name) {
      if (name == null) {
         return null;
      }
      switch (name) {
         case "love": return ChatFormatting.LIGHT_PURPLE;
         case "hatred": return ChatFormatting.DARK_RED;
         case "loyalty": return ChatFormatting.GOLD;
         case "obsession": return ChatFormatting.RED;
         case "joy": return ChatFormatting.YELLOW;
         case "fear": return ChatFormatting.GRAY;
         case "yearning": return ChatFormatting.AQUA;
         default: return null;
      }
   }

   public static boolean stripLegacy(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }
      CompoundTag root = stack.getTag();
      if (root == null || !root.contains("Enchantments", 9)) {
         return false;
      }
      ListTag list = root.getList("Enchantments", 10);
      ListTag out = new ListTag();
      for (int i = 0; i < list.size(); ++i) {
         CompoundTag e = list.getCompound(i);
         String id = e.getString("id");
         boolean legacy = false;
         for (String n : ENCH) {
            if (("contract_spirit:" + n).equals(id)) {
               legacy = true;
               break;
            }
         }
         if (!legacy) {
            out.add(e);
         }
      }
      if (out.size() == list.size()) {
         return false;
      }
      if (out.isEmpty()) {
         root.remove("Enchantments");
      } else {
         root.put("Enchantments", out);
      }
      return true;
   }

   public static boolean hasAny(ItemStack stack) {
      int sum = 0;

      for(String name : ENCH) {
         sum += lvl(stack, name);
      }

      return sum > 0;
   }

   public static boolean combo(ItemStack stack, String id) {
      boolean y = lvl(stack, "yearning") > 0;
      boolean l = lvl(stack, "love") > 0;
      boolean o = lvl(stack, "obsession") > 0;
      boolean lo = lvl(stack, "loyalty") > 0;
      boolean h = lvl(stack, "hatred") > 0;
      boolean var10000;
      switch (id) {
         case "aihenjiaojia" -> var10000 = y && l && h;
         case "ainian" -> var10000 = y && l && !h;
         case "yuannian" -> var10000 = y && h && !l;
         case "aihen" -> var10000 = l && h && !y;
         case "chiniao" -> var10000 = y && o && !h && !l;
         case "qiannian" -> var10000 = y && lo && !h && !l;
         case "niai" -> var10000 = l && o && !h && !y;
         case "shenqing" -> var10000 = l && lo && !h && !y;
         case "buyu" -> var10000 = o && lo && !h;
         case "piankuang" -> var10000 = o && h;
         case "zhonglie" -> var10000 = lo && h;
         default -> var10000 = false;
      }

      return var10000;
   }

   private static double synergyOut(ItemStack s) {
      double b = boost(s);
      double m = (double)0.0F;
      if (combo(s, "chiniao")) {
         m += 0.06;
      }

      if (combo(s, "yuannian")) {
         m += 0.08;
      }

      if (combo(s, "aihen")) {
         m += 0.1;
      }

      if (combo(s, "piankuang")) {
         m += 0.12;
      }

      if (combo(s, "zhonglie")) {
         m += 0.08;
      }

      if (combo(s, "aihenjiaojia")) {
         m += 0.14;
      }

      return m * b;
   }

   private static double synergyIn(ItemStack s) {
      double b = boost(s);
      double m = (double)1.0F;
      if (combo(s, "ainian")) {
         m *= (double)1.0F - 0.06 * b;
      }

      if (combo(s, "qiannian")) {
         m *= (double)1.0F - 0.08 * b;
      }

      if (combo(s, "niai")) {
         m *= (double)1.0F + 0.05 * b;
      }

      if (combo(s, "shenqing")) {
         m *= (double)1.0F - 0.12 * b;
      }

      if (combo(s, "aihen")) {
         m *= (double)1.0F + 0.06 * b;
      }

      if (combo(s, "buyu")) {
         m *= (double)1.0F - 0.06 * b;
      }

      if (combo(s, "piankuang")) {
         m *= (double)1.0F + 0.08 * b;
      }

      if (combo(s, "zhonglie")) {
         m *= (double)1.0F - 0.06 * b;
      }

      if (combo(s, "aihenjiaojia")) {
         m *= (double)1.0F + 0.04 * b;
      }

      return m;
   }

   public static float outgoingMult(ItemStack stack) {
      if (!hasAny(stack)) {
         return 1.0F;
      } else {
         int y = lvl(stack, "yearning");
         int o = lvl(stack, "obsession");
         int h = lvl(stack, "hatred");
         int joy = lvl(stack, "joy");
         double m = (double)1.0F + 0.04 * (double)y + 0.08 * (double)o + 0.1 * (double)h + 0.02 * (double)joy + synergyOut(stack);
         return (float)m;
      }
   }

   public static float incomingMult(ItemStack stack) {
      if (!hasAny(stack)) {
         return 1.0F;
      } else {
         int l = lvl(stack, "love");
         int o = lvl(stack, "obsession");
         int lo = lvl(stack, "loyalty");
         int h = lvl(stack, "hatred");
         double m = ((double)1.0F - 0.03 * (double)l) * ((double)1.0F - 0.05 * (double)lo) * ((double)1.0F + 0.04 * (double)o) * ((double)1.0F + 0.06 * (double)h) * synergyIn(stack);
         return (float)Math.max(0.05, m);
      }
   }

   public static float healBonus(ItemStack stack) {
      if (!hasAny(stack)) {
         return 0.0F;
      } else {
         double b = boost(stack);
         double m = (double)0.25F * (double)lvl(stack, "yearning") + (double)0.5F * (double)lvl(stack, "love") + 0.15 * (double)lvl(stack, "joy");
         if (combo(stack, "ainian")) {
            m += (double)0.5F * b;
         }

         if (combo(stack, "niai")) {
            m += 0.6 * b;
         }

         if (combo(stack, "shenqing")) {
            m += (double)0.5F * b;
         }

         if (combo(stack, "aihenjiaojia")) {
            m += (double)0.5F * b;
         }

         return (float)m;
      }
   }

   public static float vampRate(ItemStack stack) {
      if (!hasAny(stack)) {
         return 0.0F;
      } else {
         double b = boost(stack);
         double m = 0.04 * (double)lvl(stack, "love");
         if (combo(stack, "ainian")) {
            m += 0.04 * b;
         }

         if (combo(stack, "niai")) {
            m += 0.06 * b;
         }

         if (combo(stack, "aihen")) {
            m += 0.05 * b;
         }

         if (combo(stack, "aihenjiaojia")) {
            m += 0.06 * b;
         }

         return (float)m;
      }
   }

   public static double expMultiplier(ItemStack stack, String kind) {
      if (stack != null && !stack.isEmpty()) {
         int y = lvl(stack, "yearning");
         int l = lvl(stack, "love");
         int o = lvl(stack, "obsession");
         int lo = lvl(stack, "loyalty");
         int h = lvl(stack, "hatred");
         double m = (double)1.0F + 0.15 * (double)y;
         if ("battle".equals(kind)) {
            m *= ((double)1.0F + 0.3 * (double)o) * ((double)1.0F + (double)0.5F * (double)h);
         } else if ("guard".equals(kind)) {
            m *= ((double)1.0F + 0.3 * (double)lo) * Math.max(0.2, (double)1.0F - 0.3 * (double)h);
         } else if ("soul".equals(kind)) {
            m *= ((double)1.0F + 0.3 * (double)l) * Math.max(0.2, (double)1.0F - 0.3 * (double)h);
         }

         double b = boost(stack);
         double syn = (double)0.0F;
         if (combo(stack, "ainian") && "soul".equals(kind)) {
            syn += 0.2;
         }

         if (combo(stack, "chiniao")) {
            if ("battle".equals(kind)) {
               syn += 0.15;
            } else if ("soul".equals(kind)) {
               syn += 0.1;
            }
         }

         if (combo(stack, "qiannian") && "guard".equals(kind)) {
            syn += 0.2;
         }

         if (combo(stack, "yuannian") && "battle".equals(kind)) {
            syn += 0.1;
         }

         if (combo(stack, "niai") && "soul".equals(kind)) {
            syn += 0.1;
         }

         if (combo(stack, "shenqing") && "guard".equals(kind)) {
            syn += 0.15;
         }

         if (combo(stack, "aihen") && "battle".equals(kind)) {
            syn += 0.15;
         }

         if (combo(stack, "buyu") && ("battle".equals(kind) || "guard".equals(kind))) {
            syn += 0.1;
         }

         if (combo(stack, "piankuang") && "battle".equals(kind)) {
            syn += 0.2;
         }

         if (combo(stack, "zhonglie") && "guard".equals(kind)) {
            syn += 0.1;
         }

         if (combo(stack, "aihenjiaojia")) {
            syn += "battle".equals(kind) ? 0.15 : ("soul".equals(kind) ? 0.2 : ("guard".equals(kind) ? 0.1 : (double)0.0F));
         }

         m *= (double)1.0F + syn * b;
         CompoundTag root = stack.getTag();
         if (root != null && root.getCompound("ContractTetra").getBoolean("eternal_bond")) {
            m *= (double)2.0F;
         }

         return m;
      } else {
         return (double)1.0F;
      }
   }

   public static String moodKey(ItemStack stack) {
      String best = "";
      int bestLvl = 0;

      for(String name : ENCH) {
         if (!name.equals("yearning")) {
            int l = lvl(stack, name);
            if (l > bestLvl) {
               bestLvl = l;
               best = name;
            }
         }
      }

      return best;
   }

   public static void appendTooltip(ItemStack stack, List<Component> tip) {
      if (hasAny(stack)) {
         tip.add(Component.translatable("tooltip.contract_spirit.emotion_header").withStyle(ChatFormatting.DARK_PURPLE));
         tip.add(Component.translatable("tooltip.contract_spirit.emotion_resistance").withStyle(ChatFormatting.GRAY));
         tip.add(Component.translatable("tooltip.contract_spirit.emotion_merged").withStyle(ChatFormatting.GRAY));

         for(String name : ENCH) {
            int l = lvl(stack, name);
            if (l > 0) {
               ChatFormatting color = colorOf(name);
               if (color == null) {
                  color = ChatFormatting.LIGHT_PURPLE;
               }
               tip.add(Component.translatable("tooltip.contract_spirit.emotion_line", new Object[]{Component.translatable("enchantment.contract_spirit." + name).withStyle(color), Component.translatable("enchantment.level." + l).withStyle(ChatFormatting.WHITE)}).withStyle(color));
            }
         }

         String mood = moodKey(stack);
         if (!mood.isEmpty()) {
            tip.add(Component.translatable("tooltip.contract_spirit.mood_" + mood).withStyle(ChatFormatting.GRAY));
         }

         boolean anyCombo = false;
         boolean isMurasame = isMurasameBlade(stack);

         for(String id : COMBOS) {
            if (combo(stack, id)) {
               anyCombo = true;
               tip.add(Component.translatable("tooltip.contract_spirit.combo_" + id).withStyle(ChatFormatting.GOLD));
            }
         }

         if (anyCombo && isMurasame) {
            tip.add(Component.translatable("tooltip.contract_spirit.combo_murasame").withStyle(ChatFormatting.LIGHT_PURPLE));
         }

      }
   }

   public static void emitComboParticles(ItemStack stack, ServerLevel level, double x, double y, double z) {
      if (hasAny(stack)) {
         if (combo(stack, "ainian") || combo(stack, "aihenjiaojia") || combo(stack, "shenqing") || combo(stack, "niai")) {
            level.sendParticles(ParticleTypes.HEART, x, y, z, 3, 0.3, 0.3, 0.3, (double)0.0F);
         }

         if (combo(stack, "yuannian") || combo(stack, "aihen") || combo(stack, "piankuang") || combo(stack, "chiniao")) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 4, 0.3, 0.3, 0.3, 0.02);
         }

         if (combo(stack, "buyu") || combo(stack, "zhonglie") || combo(stack, "qiannian")) {
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 3, 0.3, 0.3, 0.3, 0.02);
         }

      }
   }
}
