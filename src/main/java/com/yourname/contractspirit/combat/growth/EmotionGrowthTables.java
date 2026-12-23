package com.yourname.contractspirit.combat.growth;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EmotionGrowthTables {
   public static final int YEARNING = 0;
   public static final int LOVE = 1;
   public static final int OBSESSION = 2;
   public static final int LOYALTY = 3;
   public static final int HATRED = 4;
   public static final int FEAR = 5;
   public static final int JOY = 6;
   public static final int MAX_PROGRESS = 220;
   public static final int[] THRESHOLD = new int[]{0, 1, 20, 60, 130, 220};
   public static final int[] SPIRIT_CAP = new int[]{0, 19, 59, 129, 219, 220};
   public static final double[] LEVEL_FACTOR = new double[]{(double)1.0F, (double)1.0F, (double)1.0F, (double)0.5F, (double)0.5F, (double)0.5F};
   private static final long[] LEVEL_COOLDOWN = new long[]{0L, 72000L, 216000L, 432000L, 0L, 0L};
   private static final Map<String, Def> DEFS;

   private EmotionGrowthTables() {
   }

   public static Def def(String id) {
      return id == null ? null : (Def)DEFS.get(id);
   }

   public static Collection<Def> all() {
      return DEFS.values();
   }

   public static int levelOf(int progress) {
      if (progress >= THRESHOLD[5]) {
         return 5;
      } else if (progress >= THRESHOLD[4]) {
         return 4;
      } else if (progress >= THRESHOLD[3]) {
         return 3;
      } else if (progress >= THRESHOLD[2]) {
         return 2;
      } else {
         return progress >= THRESHOLD[1] ? 1 : 0;
      }
   }

   public static int thresholdFor(int level) {
      return THRESHOLD[Math.max(0, Math.min(5, level))];
   }

   public static long cooldownForLevel(int level) {
      return LEVEL_COOLDOWN[Math.max(0, Math.min(5, level))];
   }

   public static int spiritCap(int spirit) {
      return SPIRIT_CAP[Math.max(0, Math.min(5, spirit))];
   }

   static {
      Map<String, Def> m = new LinkedHashMap();
      m.put("yearning_memory", new Def("yearning_memory", 0, EmotionGrowthTables.Kind.NORMAL, 1, 12000));
      m.put("yearning_travel", new Def("yearning_travel", 0, EmotionGrowthTables.Kind.NORMAL, 2, 6000));
      m.put("yearning_new_place", new Def("yearning_new_place", 0, EmotionGrowthTables.Kind.NORMAL, 2, 6000));
      m.put("yearning_reunion", new Def("yearning_reunion", 0, EmotionGrowthTables.Kind.KEY, 10, 6000));
      m.put("yearning_long_reunion", new Def("yearning_long_reunion", 0, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("yearning_full_reunion", new Def("yearning_full_reunion", 0, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("love_sleep", new Def("love_sleep", 1, EmotionGrowthTables.Kind.NORMAL, 2, 6000));
      m.put("love_safe_hold", new Def("love_safe_hold", 1, EmotionGrowthTables.Kind.NORMAL, 1, 12000));
      m.put("love_gift", new Def("love_gift", 1, EmotionGrowthTables.Kind.NORMAL, 2, 2400));
      m.put("love_danger_return", new Def("love_danger_return", 1, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("love_guard_full_sleep", new Def("love_guard_full_sleep", 1, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("obsession_death", new Def("obsession_death", 2, EmotionGrowthTables.Kind.NORMAL, 6, 12000));
      m.put("obsession_near_death", new Def("obsession_near_death", 2, EmotionGrowthTables.Kind.NORMAL, 8, 6000));
      m.put("obsession_reclaim", new Def("obsession_reclaim", 2, EmotionGrowthTables.Kind.NORMAL, 6, 6000));
      m.put("obsession_respawn", new Def("obsession_respawn", 2, EmotionGrowthTables.Kind.NORMAL, 2, 12000));
      m.put("obsession_full_rise", new Def("obsession_full_rise", 2, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("loyalty_feed", new Def("loyalty_feed", 3, EmotionGrowthTables.Kind.NORMAL, 2, 2400));
      m.put("loyalty_feed_advanced", new Def("loyalty_feed_advanced", 3, EmotionGrowthTables.Kind.NORMAL, 3, 2400));
      m.put("loyalty_battle", new Def("loyalty_battle", 3, EmotionGrowthTables.Kind.NORMAL, 1, 1200));
      m.put("loyalty_carry", new Def("loyalty_carry", 3, EmotionGrowthTables.Kind.NORMAL, 1, 24000));
      m.put("loyalty_stand", new Def("loyalty_stand", 3, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("loyalty_full_journey", new Def("loyalty_full_journey", 3, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("hatred_struck", new Def("hatred_struck", 4, EmotionGrowthTables.Kind.NORMAL, 1, 1200));
      m.put("hatred_abandoned", new Def("hatred_abandoned", 4, EmotionGrowthTables.Kind.NORMAL, 6, 6000));
      m.put("hatred_neglect", new Def("hatred_neglect", 4, EmotionGrowthTables.Kind.NORMAL, 2, 24000));
      m.put("hatred_avenged", new Def("hatred_avenged", 4, EmotionGrowthTables.Kind.NORMAL, 3, 6000));
      m.put("hatred_long_abandon", new Def("hatred_long_abandon", 4, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("hatred_full_reunion", new Def("hatred_full_reunion", 4, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("fear_struck", new Def("fear_struck", 5, EmotionGrowthTables.Kind.NORMAL, 1, 1200));
      m.put("fear_low_hp", new Def("fear_low_hp", 5, EmotionGrowthTables.Kind.NORMAL, 2, 6000));
      m.put("fear_pressure", new Def("fear_pressure", 5, EmotionGrowthTables.Kind.NORMAL, 1, 6000));
      m.put("fear_standoff", new Def("fear_standoff", 5, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("fear_strong", new Def("fear_strong", 5, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("fear_full_escape", new Def("fear_full_escape", 5, EmotionGrowthTables.Kind.FULL, 15, 0));
      m.put("joy_kill", new Def("joy_kill", 6, EmotionGrowthTables.Kind.NORMAL, 2, 1200));
      m.put("joy_explore", new Def("joy_explore", 6, EmotionGrowthTables.Kind.NORMAL, 2, 2400));
      m.put("joy_loot", new Def("joy_loot", 6, EmotionGrowthTables.Kind.NORMAL, 1, 2400));
      m.put("joy_goal", new Def("joy_goal", 6, EmotionGrowthTables.Kind.NORMAL, 2, 12000));
      m.put("joy_great", new Def("joy_great", 6, EmotionGrowthTables.Kind.KEY, 12, 6000));
      m.put("joy_full_loop", new Def("joy_full_loop", 6, EmotionGrowthTables.Kind.FULL, 15, 0));
      DEFS = Collections.unmodifiableMap(m);
   }

   public static enum Kind {
      NORMAL,
      KEY,
      FULL;

      private Kind() {
      }
   }

   public static record Def(String id, int emotion, Kind kind, int xp, int cooldown) {
   }
}
