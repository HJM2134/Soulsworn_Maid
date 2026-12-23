package com.yourname.contractspirit.util;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import net.minecraft.world.item.ItemStack;

public final class SpiritPresence {
   private SpiritPresence() {
   }

   public static boolean hasMaidInside(IContractWeapon cw) {
      return cw != null && cw.hasInjectedSpirit() && !cw.getStoredMaidData().isEmpty();
   }

   public static boolean hasMaidInside(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? hasMaidInside((IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null)) : false;
   }
}
