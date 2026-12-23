package com.yourname.contractspirit;

import com.yourname.contractspirit.tetra.registration.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTab {
   public static final DeferredRegister<CreativeModeTab> TABS;
   public static final RegistryObject<CreativeModeTab> CONTRACT_SPIRIT;

   private ModCreativeTab() {
   }

   static {
      TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "contract_spirit");
      CONTRACT_SPIRIT = TABS.register("contract_spirit", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.contract_spirit")).icon(() -> new ItemStack((ItemLike)ModItems.SPIRIT_EMBER.get())).displayItems((params, output) -> {
            output.accept((ItemLike)ModItems.SOUL_BLADE_CORE.get());
            output.accept((ItemLike)ModItems.SPIRIT_LECTERN.get());
            output.accept((ItemLike)ModItems.SPIRIT_BOOK.get());
            output.accept((ItemLike)ModItems.RITUAL_SCROLL_SOUL.get());
            output.accept((ItemLike)ModItems.RITUAL_SCROLL_HEART.get());
            output.accept((ItemLike)ModItems.RITUAL_SCROLL_OATH.get());
            output.accept((ItemLike)ModItems.SPIRIT_EMBER.get());
            output.accept((ItemLike)ModItems.SOUL_SHEATH.get());
            output.accept((ItemLike)ModItems.SOUL_SHEATH_GOLD.get());
            output.accept((ItemLike)ModItems.SOUL_SHEATH_RADIANT.get());
            output.accept((ItemLike)ModItems.MOON_BLOOM.get());
            output.accept((ItemLike)ModItems.TRINE_BLOOM.get());
            output.accept((ItemLike)ModItems.EMOTION_LOCK.get());
            output.accept((ItemLike)ModItems.LOVE_TOKEN.get());
            output.accept((ItemLike)ModItems.BOND_KNOT.get());
            output.accept((ItemLike)ModItems.REJECT_CHAIN.get());
            output.accept((ItemLike)ModItems.CALM_CHARM.get());
            output.accept((ItemLike)ModItems.MEMORY_SHARD.get());
            output.accept((ItemLike)ModItems.OBSESSION_NAIL.get());
            output.accept((ItemLike)ModItems.SOUL_SILK.get());
            output.accept((ItemLike)ModItems.SPIRIT_RESIN.get());
            output.accept((ItemLike)ModItems.SOUL_IRON.get());
            output.accept((ItemLike)ModItems.REPOSE_WOOD.get());
            output.accept((ItemLike)ModItems.WARM_JADE_DEW.get());
            output.accept((ItemLike)ModItems.GRUDGE_SAND.get());
            output.accept((ItemLike)ModItems.FROST_ESSENCE.get());
            output.accept((ItemLike)ModItems.RING_BRONZE.get());
            output.accept((ItemLike)ModItems.MEMORY_JADE.get());
            output.accept((ItemLike)ModItems.BINDING_ROPE.get());
            output.accept((ItemLike)ModItems.BELL_PETAL.get());
            output.accept((ItemLike)ModItems.TEAR_CRYSTAL.get());
            output.accept((ItemLike)ModItems.HARVEST_EAR.get());
            output.accept((ItemLike)ModItems.CORRODED_IRON.get());
            output.accept((ItemLike)ModItems.FELLOWSHIP_WOOD.get());
            output.accept((ItemLike)ModItems.SWORD_MARROW.get());
            output.accept((ItemLike)ModItems.RADIANCE_MARROW.get());
            output.accept((ItemLike)ModItems.TWIN_PACT_SHARD.get());
            output.accept((ItemLike)ModItems.FRENZY_SHARD.get());
            output.accept((ItemLike)ModItems.PACT_PAPER.get());
         }).build());
   }
}
