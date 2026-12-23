package com.yourname.contractspirit.combat.growth;

import com.yourname.contractspirit.combat.EmotionDynamics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class EmotionGates {
   private EmotionGates() {
   }

   public static boolean met(ItemStack stack, int idx, int targetLevel) {
      if (stack != null && !stack.isEmpty()) {
         if (targetLevel >= 2 && targetLevel <= 5) {
            CompoundTag g = EmotionGateState.peek(stack);
            if (g == null) {
               return false;
            } else {
               boolean var10000;
               switch (idx) {
                  case 0 -> var10000 = yearning(g, targetLevel);
                  case 1 -> var10000 = love(g, targetLevel);
                  case 2 -> var10000 = obsession(stack, g, targetLevel);
                  case 3 -> var10000 = loyalty(g, targetLevel);
                  case 4 -> var10000 = hatred(g, targetLevel);
                  case 5 -> var10000 = fear(g, targetLevel);
                  case 6 -> var10000 = joy(g, targetLevel);
                  default -> var10000 = false;
               }

               return var10000;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int c(CompoundTag g, String eventId) {
      return g.getInt("c_" + eventId);
   }

   private static boolean yearning(CompoundTag g, int t) {
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = c(g, "yearning_memory") >= 3;
         case 3 -> var10000 = c(g, "yearning_memory") >= 10 && c(g, "yearning_reunion") >= 1;
         case 4 -> var10000 = c(g, "yearning_long_reunion") >= 1 && c(g, "yearning_new_place") >= 1;
         case 5 -> var10000 = g.getBoolean("full_yearning");
         default -> var10000 = false;
      }

      return var10000;
   }

   private static boolean love(CompoundTag g, int t) {
      int sleep = c(g, "love_sleep");
      int streak = g.getInt("s_love_sleep");
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = streak >= 5;
         case 3 -> var10000 = sleep >= 12 && streak >= 12;
         case 4 -> var10000 = sleep >= 20 && streak >= 20 && c(g, "love_danger_return") >= 1;
         case 5 -> var10000 = g.getBoolean("full_love");
         default -> var10000 = false;
      }

      return var10000;
   }

   private static boolean obsession(ItemStack stack, CompoundTag g, int t) {
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = c(g, "obsession_near_death") >= 1;
         case 3 -> var10000 = c(g, "obsession_reclaim") >= 1;
         case 4 -> var10000 = c(g, "obsession_reclaim") >= 3 && c(g, "obsession_near_death") >= 3;
         case 5 -> var10000 = g.getBoolean("full_obsession");
         default -> var10000 = false;
      }

      if (!var10000 || t <= 2) {
         return var10000;
      } else {
         int need = t - 1;
         int loveLvl = EmotionDynamics.levelOf(EmotionDynamics.progress(stack, 1));
         int fearLvl = EmotionDynamics.levelOf(EmotionDynamics.progress(stack, 5));
         return loveLvl >= need && fearLvl >= need;
      }
   }

   private static boolean loyalty(CompoundTag g, int t) {
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = c(g, "loyalty_feed") >= 8;
         case 3 -> var10000 = c(g, "loyalty_feed_advanced") >= 5 && c(g, "loyalty_battle") >= 10;
         case 4 -> var10000 = c(g, "loyalty_stand") >= 1;
         case 5 -> var10000 = g.getBoolean("full_loyalty");
         default -> var10000 = false;
      }

      return var10000;
   }

   private static boolean hatred(CompoundTag g, int t) {
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = c(g, "hatred_abandoned") >= 1;
         case 3 -> var10000 = g.getLong("sepTotal") >= 144000L && c(g, "hatred_abandoned") >= 3;
         case 4 -> var10000 = c(g, "hatred_long_abandon") >= 1;
         case 5 -> var10000 = g.getBoolean("full_hatred");
         default -> var10000 = false;
      }

      return var10000;
   }

   private static boolean fear(CompoundTag g, int t) {
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = c(g, "fear_struck") >= 5;
         case 3 -> var10000 = c(g, "fear_standoff") >= 1;
         case 4 -> var10000 = c(g, "fear_strong") >= 1;
         case 5 -> var10000 = g.getBoolean("full_fear");
         default -> var10000 = false;
      }

      return var10000;
   }

   private static boolean joy(CompoundTag g, int t) {
      int success = c(g, "joy_kill") + c(g, "joy_explore") + c(g, "joy_loot") + c(g, "joy_goal");
      boolean var10000;
      switch (t) {
         case 2 -> var10000 = success >= 8;
         case 3 -> var10000 = success >= 25 && g.getInt("s_joy") >= 10;
         case 4 -> var10000 = c(g, "joy_great") >= 1;
         case 5 -> var10000 = g.getBoolean("full_joy");
         default -> var10000 = false;
      }

      return var10000;
   }
}
