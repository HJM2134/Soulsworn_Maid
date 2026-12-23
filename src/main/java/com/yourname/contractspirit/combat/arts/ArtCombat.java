package com.yourname.contractspirit.combat.arts;

public final class ArtCombat {
   private static int depth = 0;

   private ArtCombat() {
   }

   public static boolean isInArt() {
      return depth > 0;
   }

   public static void begin() {
      ++depth;
   }

   public static void end() {
      if (depth > 0) {
         --depth;
      }

   }

   public static void reset() {
      depth = 0;
   }
}
