package com.yourname.contractspirit.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
   public static final DeferredRegister<Block> REGISTRY;
   public static final RegistryObject<Block> SPIRIT_LECTERN;

   private ModBlocks() {
   }

   static {
      REGISTRY = DeferredRegister.create(ForgeRegistries.BLOCKS, "contract_spirit");
      SPIRIT_LECTERN = REGISTRY.register("spirit_lectern", () -> new SpiritLecternBlock(
         Properties.of().mapColor(MapColor.COLOR_PINK).strength(2.5F, 6.0F).sound(SoundType.WOOD)
            .lightLevel(state -> state.getValue(SpiritLecternBlock.BOOK) ? 9 : 4)));
   }
}
