package com.yourname.contractspirit.capability;

public enum SummonMode {
   OFF,
   SHADOW_COATTACK,
   REAL_MAID;

   private SummonMode() {
   }

   public static SummonMode fromName(String name) {
      try {
         return valueOf(name);
      } catch (Exception var2) {
         return OFF;
      }
   }
}
