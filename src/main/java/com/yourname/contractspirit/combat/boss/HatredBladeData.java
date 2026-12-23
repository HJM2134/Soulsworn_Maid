package com.yourname.contractspirit.combat.boss;

import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class HatredBladeData {
   public static final String K_HATRED = "item.contract_spirit.extreme_hatred";
   public static final String BOSS_KEY = "hate_boss";
   public static final String BOSS_STATE = "boss_state";
   public static final String BOSS_UUID = "boss_uuid";
   public static final String PHASE = "phase";
   public static final String HATE_VALUE = "hate_value";
   public static final String SOUL_DEAD = "soul_dead";
   public static final String DROPS_CURSED = "drops_cursed_blade";
   public static final String BOSS_LOCATION = "boss_location";
   public static final String NEGLECT = "neglect";
   public static final String READY_NOTIFIED = "ready_notified";
   public static final String STATE_PENDING = "pending";
   public static final String STATE_ACTIVE = "active";
   public static final String STATE_ESCAPED = "escaped";
   public static final String STATE_DEFEATED = "defeated";
   public static final int HATE_MAX = 100;
   public static final int NEGLECT_NEEDED = 40;

   private HatredBladeData() {
   }

   public static boolean isHatredBlade(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? "item.contract_spirit.extreme_hatred".equals(ExtremeBladeHandler.keyOf(stack)) : false;
   }

   public static boolean isSlainBlade(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         return "item.contract_spirit.hatred_slain".equals(ExtremeBladeHandler.keyOf(stack)) ? true : "slain".equals(ExtremeBladeHandler.formOf(stack));
      } else {
         return false;
      }
   }

   public static CompoundTag bossTag(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag();
         return root.contains("hate_boss", 10) ? root.getCompound("hate_boss") : null;
      } else {
         return null;
      }
   }

   public static String state(ItemStack stack) {
      CompoundTag b = bossTag(stack);
      return b == null ? "" : b.getString("boss_state");
   }

   public static int hateValue(ItemStack stack) {
      CompoundTag b = bossTag(stack);
      return b == null ? 0 : b.getInt("hate_value");
   }

   public static CompoundTag peek(CompoundTag root) {
      return root != null && root.contains("hate_boss", 10) ? root.getCompound("hate_boss") : null;
   }

   public static int hateValueOfRoot(CompoundTag root) {
      CompoundTag b = peek(root);
      return b == null ? 0 : b.getInt("hate_value");
   }

   public static boolean isReady(ItemStack stack) {
      return hateValue(stack) >= 100;
   }

   public static int neglect(ItemStack stack) {
      CompoundTag b = bossTag(stack);
      return b == null ? 0 : b.getInt("neglect");
   }

   public static int phaseOfRoot(CompoundTag root) {
      CompoundTag b = peek(root);
      int p = b == null ? 1 : b.getInt("phase");
      return Math.max(1, Math.min(3, p));
   }

   public static CompoundTag recordOf(CompoundTag root) {
      CompoundTag b;
      if (root.contains("hate_boss", 10)) {
         b = root.getCompound("hate_boss");
      } else {
         b = new CompoundTag();
         root.put("hate_boss", b);
      }

      if (!b.contains("boss_state")) {
         b.putString("boss_state", "pending");
      }

      if (!b.contains("hate_value")) {
         b.putInt("hate_value", 0);
      }

      if (!b.contains("phase")) {
         b.putInt("phase", 1);
      }

      if (!b.contains("soul_dead")) {
         b.putBoolean("soul_dead", false);
      }

      if (!b.contains("drops_cursed_blade")) {
         b.putBoolean("drops_cursed_blade", false);
      }

      return b;
   }

   public static CompoundTag record(ItemStack stack) {
      return recordOf(stack.getOrCreateTag());
   }

   public static void initRecord(ItemStack stack, int hateValue) {
      CompoundTag b = record(stack);
      b.putString("boss_state", "pending");
      b.putInt("hate_value", clamp(hateValue));
      b.putInt("phase", 1);
      b.putBoolean("soul_dead", false);
      b.putBoolean("drops_cursed_blade", false);
      b.remove("boss_uuid");
      b.remove("boss_location");
      b.remove("ready_notified");
   }

   public static boolean addHate(ItemStack stack, int add) {
      CompoundTag b = bossTag(stack);
      if (b == null) {
         return false;
      } else {
         int before = b.getInt("hate_value");
         int after = clamp(before + add);
         if (after == before) {
            return false;
         } else {
            b.putInt("hate_value", after);
            return true;
         }
      }
   }

   public static void addNeglect(ItemStack stack, int add) {
      CompoundTag b = record(stack);
      b.putInt("neglect", Math.min(100000, Math.max(0, b.getInt("neglect") + add)));
   }

   public static int clamp(int v) {
      return Math.max(0, Math.min(100, v));
   }

   public static void markActive(CompoundTag root, UUID bossId, int phase, double x, double y, double z, String dim) {
      CompoundTag b = recordOf(root);
      b.putString("boss_state", "active");
      if (bossId != null) {
         b.putUUID("boss_uuid", bossId);
      }

      b.putInt("phase", Math.max(1, Math.min(3, phase)));
      CompoundTag loc = new CompoundTag();
      loc.putDouble("x", x);
      loc.putDouble("y", y);
      loc.putDouble("z", z);
      loc.putString("dim", dim == null ? "" : dim);
      b.put("boss_location", loc);
   }

   public static void markPhase(CompoundTag root, int phase) {
      CompoundTag b = recordOf(root);
      b.putInt("phase", Math.max(1, Math.min(3, phase)));
   }

   public static void markDefeated(CompoundTag root) {
      CompoundTag b = recordOf(root);
      b.putString("boss_state", "defeated");
      b.putBoolean("soul_dead", true);
      b.putBoolean("drops_cursed_blade", true);
      b.putInt("phase", 3);
   }

   public static boolean isDefeatedRoot(CompoundTag root) {
      CompoundTag b = peek(root);
      return b != null && "defeated".equals(b.getString("boss_state"));
   }

   public static boolean isPendingRoot(CompoundTag root) {
      CompoundTag b = peek(root);
      return b != null && "pending".equals(b.getString("boss_state"));
   }
}
