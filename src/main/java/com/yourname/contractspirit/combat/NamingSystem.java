package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class NamingSystem {
   public static final int TIER_NONE = 0;
   public static final int TIER_RECORD = 1;
   public static final int TIER_ELEGANT = 2;
   public static final int TIER_TITLE = 3;
   public static final int TIER_BLADE = 4;
   public static final String[] TIER_KEYS = new String[]{"none", "record", "elegant", "title", "blade"};
   public static final String K_BLADE = "blade_name";
   public static final String K_SPIRIT = "spirit_name";
   public static final String K_TITLE = "title_prefix";
   public static final String K_SUFFIX = "suffix";
   public static final String K_FORMER = "former_names";
   public static final String K_TIER = "name_tier";
   public static final String K_RENAME = "rename_cd";
   public static final int RENAME_COOLDOWN = 24000;
   private static final String[] BLADE_PREFIX = new String[]{"归忆", "暖光", "执念", "守誓", "怨火", "寒霜", "欣荣"};
   private static final String[] ELEGANT_PREFIX = new String[]{"归忆", "恋心", "执妄", "不渝", "极恨", "惊惶", "欣荣"};
   private static final String[] TITLE_PREFIX = new String[]{"归忆之约", "恋心之契", "执妄之契", "不渝之契", "极恨之誓", "惊惶之约", "欣荣之契"};
   private static final String[] TRIAL_SUFFIX = new String[]{"望月", "安魂", "照影", "听雷", "夜行", "守夜"};

   private NamingSystem() {
   }

   private static CompoundTag root(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      if (!tag.contains("ContractTetra", 10)) {
         tag.put("ContractTetra", new CompoundTag());
      }

      return tag.getCompound("ContractTetra");
   }

   public static int tier(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null && SpiritPresence.hasMaidInside(cw) && cw.getSpiritLevel() >= 2) {
            int maxLvl = 0;

            for(int i = 1; i < EmotionDynamics.KEYS.length; ++i) {
               maxLvl = Math.max(maxLvl, EmotionDynamics.levelOf(EmotionDynamics.progress(stack, i)));
            }

            String form = ExtremeBladeHandler.formOf(stack);
            boolean formDone = !form.isEmpty() || TwinBladeHandler.isTwin(stack) || GluttonyHandler.isGluttony(stack) || MadBladeHandler.isMad(stack);
            if (formDone && maxLvl >= 3) {
               return 4;
            } else if (maxLvl < 4 || Integer.bitCount(cw.getTrialMask() & 63) < 2 && cw.getFormStage() < 2 && !formDone) {
               if (maxLvl < 3 || cw.getTrialMask() == 0 && cw.getFormStage() < 1 && cw.getKillCount() <= 0 && cw.getExpBattle() + cw.getExpGuard() + cw.getExpSoul() <= 0 && !formDone) {
                  boolean experience = cw.getKillCount() > 0 || cw.getTrialMask() != 0 || cw.getFormStage() >= 1 || cw.getExpBattle() + cw.getExpGuard() + cw.getExpSoul() > 0 || formDone;
                  return maxLvl >= 2 && experience ? 1 : 0;
               } else {
                  return 2;
               }
            } else {
               return 3;
            }
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static int dominant(ItemStack stack) {
      int best = 1;
      int bestP = -1;

      for(int i = 1; i < EmotionDynamics.KEYS.length; ++i) {
         int p = EmotionDynamics.progress(stack, i);
         if (p > bestP) {
            bestP = p;
            best = i;
         }
      }

      return best;
   }

   public static String suffix(ItemStack stack) {
      IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
      if (cw == null) {
         return "";
      } else {
         int mask = cw.getTrialMask() & 63;

         for(int i = TRIAL_SUFFIX.length - 1; i >= 0; --i) {
            if ((mask & 1 << i) != 0) {
               return TRIAL_SUFFIX[i];
            }
         }

         return "";
      }
   }

   public static String spiritName(ItemStack stack) {
      IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
      String stored = stack.getTag() != null && stack.getTag().getCompound("ContractTetra").contains("spirit_name", 8) ? stack.getTag().getCompound("ContractTetra").getString("spirit_name") : "";
      if (!stored.isBlank()) {
         return stored;
      } else {
         String maid = cw == null ? "" : cw.getBoundMaidName();
         return maid != null && !maid.isBlank() ? maid : "无名";
      }
   }

   private static String bladeBase(ItemStack stack) {
      if (TwinBladeHandler.isTwin(stack)) {
         return "双子刀";
      } else if (GluttonyHandler.isGluttony(stack)) {
         return "贪食刃";
      } else if (MadBladeHandler.isMad(stack)) {
         return "疯刀";
      } else {
         String var10000;
         switch (ExtremeBladeHandler.formOf(stack)) {
            case "love" -> var10000 = "恋心刀";
            case "loyalty" -> var10000 = "不渝刀";
            case "yearning" -> var10000 = "归忆刀";
            case "fear" -> var10000 = "惧服刀";
            case "dread" -> var10000 = "惊惶刀";
            case "obsession" -> var10000 = "执妄刀";
            case "joy" -> var10000 = "欣荣刀";
            case "supreme" -> var10000 = "至臻刀";
            case "slain" -> var10000 = "亡怨刀";
            default -> var10000 = "名刃";
         }

         return var10000;
      }
   }

   public static String display(ItemStack stack) {
      int t = tier(stack);
      if (t <= 0) {
         return "";
      } else {
         int dom = dominant(stack);
         String spirit = spiritName(stack);
         String suffix = suffix(stack);
         String tail = suffix.isEmpty() ? spirit : suffix;
         String var10000;
         switch (t) {
            case 1 -> var10000 = BLADE_PREFIX[dom] + "·" + spirit;
            case 2 -> var10000 = ELEGANT_PREFIX[dom] + "·" + spirit;
            case 3 -> var10000 = TITLE_PREFIX[dom] + "·" + tail;
            default -> var10000 = bladeBase(stack) + "·" + tail;
         }

         return var10000;
      }
   }

   public static Component displayComponent(ItemStack stack) {
      return Component.literal(display(stack)).withStyle(ChatFormatting.GOLD);
   }

   public static void update(ServerPlayer player, ItemStack stack, boolean announce) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         int req = tier(stack);
         String disp = display(stack);
         if (req > 0 && !disp.isEmpty()) {
            applyHoverName(stack, disp);
            CompoundTag root = root(stack);
            int old = root.getInt("name_tier");
            if (req != old || root.getString("blade_name").isEmpty() || root.getString("spirit_name").isEmpty()) {
               int dom = dominant(stack);
               String spirit = spiritName(stack);
               root.putString("spirit_name", spirit);
               if (req >= 1) {
                  root.putString("blade_name", req == 4 ? bladeBase(stack) : BLADE_PREFIX[dom]);
               }

               if (req >= 2) {
                  root.putString("title_prefix", req == 3 ? TITLE_PREFIX[dom] : ELEGANT_PREFIX[dom]);
               }

               if (req >= 3) {
                  root.putString("suffix", suffix(stack));
               }

               root.putInt("name_tier", req);
               if (req > old) {
                  if (old > 0) {
                     ListTag former = root.getList("former_names", 8);
                     String var10001 = TIER_KEYS[old];
                     var10001 = Component.translatable("tooltip.contract_spirit.name_tier_" + var10001).getString();
                     former.add(StringTag.valueOf(var10001 + "·" + (old == 1 ? BLADE_PREFIX[dom] : ELEGANT_PREFIX[dom]) + "·" + spirit));
                     root.put("former_names", former);
                  }

                  if (announce && player != null) {
                     Object[] var10002 = new Object[2];
                     String var10005 = TIER_KEYS[req];
                     var10002[0] = Component.translatable("tooltip.contract_spirit.name_tier_" + var10005);
                     var10002[1] = disp;
                     Msg.important(player, "message.contract_spirit.naming_up", var10002);
                     player.level().playSound((Player)null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
                     AppearanceFx.namingUp(player, stack, req);
                  }
               }

            }
         } else {
            clearHoverName(stack);
         }
      }
   }

   public static float outgoingMult(ItemStack stack) {
      int t = tier(stack);
      float var10000;
      switch (t) {
         case 1 -> var10000 = 1.03F;
         case 2 -> var10000 = 1.06F;
         case 3 -> var10000 = 1.06F;
         case 4 -> var10000 = 1.1F;
         default -> var10000 = 1.0F;
      }

      float m = var10000;
      if (t == 3 && isOffensive(stack)) {
         m *= 1.1F;
      }

      return m;
   }

   public static float incomingMult(ItemStack stack) {
      int t = tier(stack);
      float var10000;
      switch (t) {
         case 1 -> var10000 = 0.97F;
         case 2 -> var10000 = 0.94F;
         case 3 -> var10000 = 0.94F;
         case 4 -> var10000 = 0.9F;
         default -> var10000 = 1.0F;
      }

      float m = var10000;
      if (t == 3 && !isOffensive(stack)) {
         m *= 0.9F;
      }

      return m;
   }

   private static boolean isOffensive(ItemStack stack) {
      int d = dominant(stack);
      return d == 2 || d == 4 || d == 6;
   }

   public static float saMult(ItemStack stack) {
      return tier(stack) == 4 ? 1.3F : 1.0F;
   }

   public static double growthMult(ItemStack stack, int idx) {
      if (tier(stack) < 2) {
         return (double)1.0F;
      } else {
         return dominant(stack) == idx ? 1.1 : (double)1.0F;
      }
   }

   public static boolean rename(ServerPlayer player, ItemStack stack, String name) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         if (tier(stack) <= 0) {
            Msg.important(player, "message.contract_spirit.naming_not_yet");
            return false;
         } else if (name != null && !name.isBlank() && name.length() <= 12) {
            CompoundTag root = root(stack);
            long now = player.level().getGameTime();
            long cd = root.getLong("rename_cd");
            if (now < cd) {
               Msg.action(player, "message.contract_spirit.naming_cooldown", (int)((cd - now + 19L) / 20L));
               return false;
            } else {
               root.putString("spirit_name", name.trim());
               root.putLong("rename_cd", now + 24000L);
               applyHoverName(stack, display(stack));
               Msg.important(player, "message.contract_spirit.naming_renamed", display(stack));
               player.level().playSound((Player)null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
               return true;
            }
         } else {
            Msg.important(player, "message.contract_spirit.naming_bad_name");
            return false;
         }
      } else {
         return false;
      }
   }

   public static void applyHoverName(ItemStack stack, String disp) {
      if (stack != null && !stack.isEmpty() && disp != null && !disp.isEmpty()) {
         CompoundTag tag = stack.getOrCreateTag();
         tag.putBoolean("ct_named", true);
         Component c = Component.literal(disp).withStyle(ChatFormatting.GOLD);
         if (!c.equals(stack.getHoverName())) {
            stack.setHoverName(c);
         }

      }
   }

   private static void clearHoverName(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null && tag.getBoolean("ct_named")) {
         tag.remove("display");
         tag.remove("ct_named");
      }

   }
}
