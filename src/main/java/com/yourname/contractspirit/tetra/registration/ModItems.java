package com.yourname.contractspirit.tetra.registration;

import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.item.EmotionFixItem;
import com.yourname.contractspirit.item.EmotionLockItem;
import com.yourname.contractspirit.item.LoveTokenItem;
import com.yourname.contractspirit.item.RitualScrollItem;
import com.yourname.contractspirit.item.SoulMaterialItem;
import com.yourname.contractspirit.item.SpiritEmberItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
   public static final DeferredRegister<Item> REGISTRY;
   public static final RegistryObject<Item> SOUL_BLADE_CORE;
   public static final RegistryObject<Item> SPIRIT_LECTERN;
   public static final RegistryObject<Item> SPIRIT_BOOK;
   public static final RegistryObject<Item> RITUAL_SCROLL_SOUL;
   public static final RegistryObject<Item> RITUAL_SCROLL_HEART;
   public static final RegistryObject<Item> RITUAL_SCROLL_OATH;
   public static final RegistryObject<Item> SPIRIT_EMBER;
   public static final RegistryObject<Item> SOUL_SHEATH;
   public static final RegistryObject<Item> SOUL_SHEATH_GOLD;
   public static final RegistryObject<Item> SOUL_SHEATH_RADIANT;
   public static final RegistryObject<Item> MOON_BLOOM;
   public static final RegistryObject<Item> TRINE_BLOOM;
   public static final RegistryObject<Item> EMOTION_LOCK;
   public static final RegistryObject<Item> LOVE_TOKEN;
   public static final RegistryObject<Item> BOND_KNOT;
   public static final RegistryObject<Item> REJECT_CHAIN;
   public static final RegistryObject<Item> CALM_CHARM;
   public static final RegistryObject<Item> MEMORY_SHARD;
   public static final RegistryObject<Item> OBSESSION_NAIL;
   public static final RegistryObject<Item> SOUL_SILK;
   public static final RegistryObject<Item> SPIRIT_RESIN;
   public static final RegistryObject<Item> SOUL_IRON;
   public static final RegistryObject<Item> REPOSE_WOOD;
   public static final RegistryObject<Item> WARM_JADE_DEW;
   public static final RegistryObject<Item> GRUDGE_SAND;
   public static final RegistryObject<Item> FROST_ESSENCE;
   public static final RegistryObject<Item> RING_BRONZE;
   public static final RegistryObject<Item> MEMORY_JADE;
   public static final RegistryObject<Item> BINDING_ROPE;
   public static final RegistryObject<Item> BELL_PETAL;
   public static final RegistryObject<Item> TEAR_CRYSTAL;
   public static final RegistryObject<Item> HARVEST_EAR;
   public static final RegistryObject<Item> CORRODED_IRON;
   public static final RegistryObject<Item> FELLOWSHIP_WOOD;
   public static final RegistryObject<Item> SWORD_MARROW;
   public static final RegistryObject<Item> RADIANCE_MARROW;
   public static final RegistryObject<Item> TWIN_PACT_SHARD;
   public static final RegistryObject<Item> FRENZY_SHARD;
   public static final RegistryObject<Item> PACT_PAPER;

   private ModItems() {
   }

   static {
      REGISTRY = DeferredRegister.create(ForgeRegistries.ITEMS, "contract_spirit");
      SOUL_BLADE_CORE = REGISTRY.register("soul_blade_core", () -> new Item((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
      SPIRIT_LECTERN = REGISTRY.register("spirit_lectern", () -> new BlockItem((Block)ModBlocks.SPIRIT_LECTERN.get(), (new Item.Properties()).rarity(Rarity.RARE)));
      SPIRIT_BOOK = REGISTRY.register("spirit_book", () -> new com.yourname.contractspirit.item.SpiritBookItem((new Item.Properties()).stacksTo(1).rarity(Rarity.RARE)));
      RITUAL_SCROLL_SOUL = REGISTRY.register("ritual_scroll_soul", () -> new RitualScrollItem(RitualScrollItem.Scroll.SOUL, (new Item.Properties()).stacksTo(1).rarity(Rarity.UNCOMMON)));
      RITUAL_SCROLL_HEART = REGISTRY.register("ritual_scroll_heart", () -> new RitualScrollItem(RitualScrollItem.Scroll.HEART, (new Item.Properties()).stacksTo(1).rarity(Rarity.UNCOMMON)));
      RITUAL_SCROLL_OATH = REGISTRY.register("ritual_scroll_oath", () -> new RitualScrollItem(RitualScrollItem.Scroll.OATH, (new Item.Properties()).stacksTo(1).rarity(Rarity.RARE)));
      SPIRIT_EMBER = REGISTRY.register("spirit_ember", () -> new SpiritEmberItem((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
      SOUL_SHEATH = REGISTRY.register("soul_sheath", () -> new SoulMaterialItem((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
      SOUL_SHEATH_GOLD = REGISTRY.register("soul_sheath_gold", () -> new SoulMaterialItem((new Item.Properties()).stacksTo(16).rarity(Rarity.RARE)));
      SOUL_SHEATH_RADIANT = REGISTRY.register("soul_sheath_radiant", () -> new SoulMaterialItem((new Item.Properties()).stacksTo(16).rarity(Rarity.EPIC)));
      MOON_BLOOM = REGISTRY.register("moon_bloom", () -> new Item((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      TRINE_BLOOM = REGISTRY.register("trine_bloom", () -> new Item((new Item.Properties()).rarity(Rarity.RARE)));
      EMOTION_LOCK = REGISTRY.register("emotion_lock", () -> new EmotionLockItem((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
      LOVE_TOKEN = REGISTRY.register("love_token", () -> new LoveTokenItem((new Item.Properties()).stacksTo(1).rarity(Rarity.EPIC)));
      BOND_KNOT = REGISTRY.register("bond_knot", () -> new EmotionFixItem(EmotionFixItem.Kind.BOND_KNOT, (new Item.Properties()).stacksTo(4).rarity(Rarity.UNCOMMON)));
      REJECT_CHAIN = REGISTRY.register("reject_chain", () -> new EmotionFixItem(EmotionFixItem.Kind.REJECT_CHAIN, (new Item.Properties()).stacksTo(4).rarity(Rarity.UNCOMMON)));
      CALM_CHARM = REGISTRY.register("calm_charm", () -> new EmotionFixItem(EmotionFixItem.Kind.CALM_CHARM, (new Item.Properties()).stacksTo(4).rarity(Rarity.UNCOMMON)));
      MEMORY_SHARD = REGISTRY.register("memory_shard", () -> new EmotionFixItem(EmotionFixItem.Kind.MEMORY_SHARD, (new Item.Properties()).stacksTo(4).rarity(Rarity.UNCOMMON)));
      OBSESSION_NAIL = REGISTRY.register("obsession_nail", () -> new EmotionFixItem(EmotionFixItem.Kind.OBSESSION_NAIL, (new Item.Properties()).stacksTo(4).rarity(Rarity.UNCOMMON)));
      SOUL_SILK = REGISTRY.register("soul_silk", () -> new SoulMaterialItem(new Item.Properties()));
      SPIRIT_RESIN = REGISTRY.register("spirit_resin", () -> new SoulMaterialItem(new Item.Properties()));
      SOUL_IRON = REGISTRY.register("soul_iron", () -> new SoulMaterialItem(new Item.Properties()));
      REPOSE_WOOD = REGISTRY.register("repose_wood", () -> new SoulMaterialItem(new Item.Properties()));
      WARM_JADE_DEW = REGISTRY.register("warm_jade_dew", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      GRUDGE_SAND = REGISTRY.register("grudge_sand", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      FROST_ESSENCE = REGISTRY.register("frost_essence", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      RING_BRONZE = REGISTRY.register("ring_bronze", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      MEMORY_JADE = REGISTRY.register("memory_jade", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      BINDING_ROPE = REGISTRY.register("binding_rope", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      BELL_PETAL = REGISTRY.register("bell_petal", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.UNCOMMON)));
      TEAR_CRYSTAL = REGISTRY.register("tear_crystal", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.RARE)));
      HARVEST_EAR = REGISTRY.register("harvest_ear", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.RARE)));
      CORRODED_IRON = REGISTRY.register("corroded_iron", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.RARE)));
      FELLOWSHIP_WOOD = REGISTRY.register("fellowship_wood", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.RARE)));
      SWORD_MARROW = REGISTRY.register("sword_marrow", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.EPIC)));
      RADIANCE_MARROW = REGISTRY.register("radiance_marrow", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.EPIC)));
      TWIN_PACT_SHARD = REGISTRY.register("twin_pact_shard", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.EPIC)));
      FRENZY_SHARD = REGISTRY.register("frenzy_shard", () -> new SoulMaterialItem((new Item.Properties()).rarity(Rarity.EPIC)));
      PACT_PAPER = REGISTRY.register("pact_paper", () -> new SoulMaterialItem((new Item.Properties()).stacksTo(16).rarity(Rarity.UNCOMMON)));
   }
}
