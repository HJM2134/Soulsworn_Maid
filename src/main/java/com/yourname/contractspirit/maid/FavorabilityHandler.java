package com.yourname.contractspirit.maid;

import net.minecraft.world.entity.Entity;

public final class FavorabilityHandler {
   private FavorabilityHandler() {
   }

   public static double resonanceMultiplier(Entity maid) {
      int tier = TlmMaidCompat.favorabilityLevel(maid);
      return (double)1.0F + 0.08 * (double)tier;
   }
}
