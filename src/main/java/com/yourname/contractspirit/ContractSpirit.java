package com.yourname.contractspirit;

import com.mojang.logging.LogUtils;
import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.block.ModMenus;
import com.yourname.contractspirit.capability.CapabilityEvents;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.entity.ModEntities;
import com.yourname.contractspirit.keybind.MaidSummonKeybind;
import com.yourname.contractspirit.network.PacketHandler;
import com.yourname.contractspirit.sound.ModSounds;
import com.yourname.contractspirit.tetra.registration.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("contract_spirit")
public class ContractSpirit {
   public static final String MODID = "contract_spirit";
   public static final Logger LOGGER = LogUtils.getLogger();

   public ContractSpirit(FMLJavaModLoadingContext context) {
      IEventBus modBus = context.getModEventBus();
      ModBlocks.REGISTRY.register(modBus);
      ModMenus.REGISTRY.register(modBus);
      ModItems.REGISTRY.register(modBus);
      ModCreativeTab.TABS.register(modBus);
      MaidSummonKeybind.register(modBus);
      ModEnchantments.ENCHANTMENTS.register(modBus);
      ModSounds.REGISTRY.register(modBus);
      ModEntities.register(modBus);
      modBus.addListener(CapabilityEvents::registerCapabilities);
      PacketHandler.register();
      context.registerConfig(Type.COMMON, ModConfigs.SPEC);
      LOGGER.info("loaded 1.33.3 (specialized blade appearances: each of the 17 named/polarized blades now has its own generated OBJ model + PNG texture per design doc 2.5 (five-tier progression, per-emotion palettes and motifs, twin double blades, gluttony wide round blade, mad chipped blade, supreme winged long blade, hatred/slain eroded chain-wrapped blades); fixed slain blade pointing at missing slain.obj/png -> hatred_slain; standalone: built-in soul blade core & soul forge, recipes, named blades and altar recipes; mad blade unlimited & random, gluttony blade: satiety & hunger, emotion resistance by level, love token eternal bond, dynamic emotions, extremes, hatred boss, supreme blade, seven emotions: yearning/love/obsession/loyalty/hatred/fear/joy + combos, spirit blades, Long Night Rite, Yearning 1-5, spirit forms, maid shadow projection, sheaths, anti-proud soul; soul blade appearance: maid skin soul_texture + NBT restore; panel = only the square panel behind the blade (handle/scabbard/guard/ornaments untouched), whole panel square filled by the maid's real in-game humanoid form (contain-fit, 4x4 supersampled, no stretch/crop) + original panel flame kept faint (20% opacity); panel model UV patched at render time for every blade type (incl. yearning/moon/twin/guide: panel faces appended to the item display groups, texture doubled in height), portrait validated (soul_texture/ModelId/spirit, YSM human form only, transient variant states stripped) and fallback to default plain panel on missing data; arts legacy: SA/SB/SE inherit -> purify -> replace/amp on polarization, cooldown & resource records kept, dormant on regression; inclination forms: blade_dance / moon_watch / soul_mercy, exp_battle/exp_guard/exp_soul/form_stage NBT, ritual formation & re-check, stage-scaled passives, branch imprint +5% bonus, preserved on polarization; v1.30.0: blade-soul union (R key, 50 bond + 30 proud soul, tier-IV dominant emotion, high-rank seal, no madness/abandonment, 18s duration/120s cooldown, avatar follows, guardian free during union, weakness and backlash on end, interaction/pickup/summon locks, logout cleanup), spirit sounds & ambience (11 synthesized cues: union start/heartbeat/end, ambient hum, blade draw, liberation, imprint, guardian, three form tones + config switches), layered soul appearance (inclination form & union layers blended into the panel portrait, fallen back to base on missing layers); v1.31.0: native blade arts action layer: SA active arts (Z key, proud-soul costs, per-art cooldowns, 16 blade forms + 7 emotion arts + generic), SB passive refresh, SE hurt/hit/kill triggers, delayed multi-hit strikes, 7.9c cues & configs); v1.31.2: display-maid item-duplication fix: projection/shadow/union-avatar copies strip owner & carried items, temporary maids reject all interactions, real maid's stored copy stripped while out (items travel with her and return on recall); v1.31.3: compact blade tooltip by default (4-6 lines: spirit/form/bond, maid/summon mode, active union/liberation, polar/twin/gluttony/sheath), hold Shift for full details; old companion mod jar removed from packs; v1.31.4: English name changed to Soulsworn Maid; v1.32.0: naming system (five tiers: unnamed/record/elegant/title/named blade; NBT blade_name/spirit_name/title_prefix/suffix/former_names; /contractspirit name <name> with 1-day cooldown; effects: record +3%, elegant +6% & +10% emotion growth of the dominant feeling, title +10% in its direction, named blade +10% & SA x1.3), five emotion-fixation items (bond_knot, reject_chain, calm_charm, memory_shard, obsession_nail) with recipes and tooltip) and tooltip name line; v1.32.1: blade name now becomes the item name itself (custom hover name, reset when unnamed), compact tooltip drops the Tetra header, shows a combined spirit/bond/form line and the dominant emotion, no duplicate polar line; jar file renamed Soulsworn_Maid-<version>.jar to match the English name; v1.33.0: design doc 2.1-2.6 growth overhaul (event-gated growth with own cooldowns, 7x5 emotion progress 20/60/130/220, resets), 21+4 branch imprints on blades, soul-forging overhaul (materials, forge/altar, conversion, upgrade, tier breakpoints), 9 special enchants, named-blade SA/SB/SE all 12 blade types native arts with 7.9f costs/cooldowns + persistence, extreme hatred boss / supreme / mad / twin / gluttony forms, /contractspirit commands: form, trust, union, imprint, status, reset, mad, supreme, named; appearance & particle overhaul (emotion particles by level, naming, polarization, union, projection, form settling, ambient per 20t); v1.33.1: Chinese name changed to 魂誓女仆 (Soulsworn Maid), new logo & UI text");
   }
}
