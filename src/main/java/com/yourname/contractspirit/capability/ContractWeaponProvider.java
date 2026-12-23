package com.yourname.contractspirit.capability;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;

public final class ContractWeaponProvider implements ICapabilityProvider {
   public static final Capability<IContractWeapon> CAP = CapabilityManager.get(new CapabilityToken<IContractWeapon>() {
   });
   private final LazyOptional<IContractWeapon> holder;

   public ContractWeaponProvider(ItemStack stack) {
      ContractWeaponCapability impl = new ContractWeaponCapability(stack);
      this.holder = LazyOptional.of(() -> impl);
   }

   @Nonnull
   public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
      return cap == CAP ? this.holder.cast() : LazyOptional.empty();
   }

   public static LazyOptional<IContractWeapon> get(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? stack.getCapability(CAP) : LazyOptional.empty();
   }

   public void invalidate() {
      this.holder.invalidate();
   }
}
