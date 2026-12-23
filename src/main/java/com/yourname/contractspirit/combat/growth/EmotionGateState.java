package com.yourname.contractspirit.combat.growth;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class EmotionGateState {
   public static final String GATE_KEY = "CTEmoGate";
   public static final int VERSION = 2;
   public static final String K_UID = "uid";
   public static final String K_LAST_USE = "lastUse";
   public static final String K_DROP_AT = "dropAt";
   public static final String K_SEP_TOTAL = "sepTotal";
   public static final String K_LAST_OPP = "lastOppAt";
   public static final String K_LAST_SWAP = "lastSwap";
   public static final String K_JOURNEY = "journeyStart";
   public static final String K_DECAY_DAY = "decayDay";
   public static final String K_FOOD_LAST = "foodLast";
   public static final String K_FOOD_REP = "foodRep";
   public static final String K_GUARD_PENDING = "guardPending";
   public static final String K_GUARD_AT = "guardAt";
   public static final String K_MEM_AT = "memAt";
   public static final String K_MEM_X = "memX";
   public static final String K_MEM_Y = "memY";
   public static final String K_MEM_Z = "memZ";
   public static final String K_MEM_DIM = "memDim";
   public static final String K_OBS_DEAD = "obsDead";
   public static final String K_OBS_ROSE = "obsRose";
   public static final String K_ANCHOR_X = "anchorX";
   public static final String K_ANCHOR_Y = "anchorY";
   public static final String K_ANCHOR_Z = "anchorZ";
   public static final String K_ANCHOR_DIM = "anchorDim";
   public static final String K_TRIP_FAR = "tripFar";
   public static final String K_TRIP_HARVEST = "tripHarvest";
   public static final String K_SLEEP_AT = "sleepAt";
   public static final String K_SLEEP_DIM = "sleepDim";

   private EmotionGateState() {
   }

   public static CompoundTag of(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("CTEmoGate", 10)) {
         root.put("CTEmoGate", new CompoundTag());
      }

      return root.getCompound("CTEmoGate");
   }

   public static CompoundTag peek(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         if (!stack.getTag().contains("CTEmoGate", 10)) {
            return null;
         } else {
            CompoundTag g = stack.getTag().getCompound("CTEmoGate");
            return g.isEmpty() ? null : g;
         }
      } else {
         return null;
      }
   }

   public static int count(ItemStack stack, String eventId) {
      CompoundTag g = peek(stack);
      return g == null ? 0 : g.getInt("c_" + eventId);
   }

   public static int streak(ItemStack stack, String name) {
      CompoundTag g = peek(stack);
      return g == null ? 0 : g.getInt("s_" + name);
   }

   public static String uid(ItemStack stack) {
      CompoundTag g = peek(stack);
      return g == null ? "" : g.getString("uid");
   }

   public static boolean flag(ItemStack stack, String key) {
      CompoundTag g = peek(stack);
      return g != null && g.getBoolean(key);
   }

   public static long time(ItemStack stack, String key) {
      CompoundTag g = peek(stack);
      return g == null ? 0L : g.getLong(key);
   }

   public static void ensureInit(ItemStack stack, long now) {
      CompoundTag g = of(stack);
      if (g.getInt("v") < 2) {
         g.putInt("v", 2);
      }

      if (g.getString("uid").isEmpty()) {
         g.putString("uid", UUID.randomUUID().toString());
      }

      if (g.getLong("lastUse") == 0L) {
         g.putLong("lastUse", now);
      }

      if (g.getLong("journeyStart") == 0L) {
         g.putLong("journeyStart", now);
      }

      if (g.getLong("lastSwap") == 0L) {
         g.putLong("lastSwap", g.getLong("journeyStart"));
      }

      if (g.getLong("decayDay") == 0L) {
         g.putLong("decayDay", now / 24000L);
      }

   }

   public static void markUsed(ItemStack stack, long now) {
      if (stack != null && !stack.isEmpty()) {
         of(stack).putLong("lastUse", now);
      }
   }
}
