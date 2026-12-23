package com.yourname.contractspirit;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfigs {
   public static final ForgeConfigSpec SPEC;
   public static final ForgeConfigSpec.IntValue SUMMON_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.IntValue RESONANCE_PER_KILL;
   public static final ForgeConfigSpec.IntValue GUARDIAN_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.IntValue GUARDIAN_RESONANCE_COST;
   public static final ForgeConfigSpec.IntValue GUARDIAN_CRYSTAL_FALLBACK_COST;
   public static final ForgeConfigSpec.IntValue GUARDIAN_SHIELD_TICKS;
   public static final ForgeConfigSpec.DoubleValue GUARDIAN_SHIELD_AMOUNT;
   public static final ForgeConfigSpec.BooleanValue FORGE_RISK_ENABLED;
   public static final ForgeConfigSpec.DoubleValue FORGE_FAIL_CHANCE;
   public static final ForgeConfigSpec.IntValue RESONANCE_PER_CORE;
   public static final ForgeConfigSpec.DoubleValue SHADOW_DAMAGE_RATIO;
   public static final ForgeConfigSpec.IntValue SHADOW_DAMAGE_FLAT;
   public static final ForgeConfigSpec.BooleanValue DEBUG_MESSAGES;
   public static final ForgeConfigSpec.IntValue LIBERATION_RESONANCE_COST;
   public static final ForgeConfigSpec.IntValue LIBERATION_TICKS;
   public static final ForgeConfigSpec.IntValue LIBERATION_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.DoubleValue LIBERATION_DAMAGE_BONUS;
   public static final ForgeConfigSpec.DoubleValue SUPREME_ATTACK;
   public static final ForgeConfigSpec.DoubleValue SLAIN_ATTACK;
   public static final ForgeConfigSpec.DoubleValue MAD_MIN_MULT;
   public static final ForgeConfigSpec.DoubleValue MAD_MAX_MULT;
   public static final ForgeConfigSpec.DoubleValue SATIETY_DAMAGE_PER_LEVEL;
   public static final ForgeConfigSpec.DoubleValue GLUTTONY_HUNGER_PENALTY;
   public static final ForgeConfigSpec.IntValue UNION_DURATION_TICKS;
   public static final ForgeConfigSpec.IntValue UNION_COOLDOWN_TICKS;
   public static final ForgeConfigSpec.IntValue UNION_RESONANCE_COST;
   public static final ForgeConfigSpec.IntValue UNION_REQUIRED_RESONANCE;
   public static final ForgeConfigSpec.IntValue UNION_REQUIRED_DOMINANT_LEVEL;
   public static final ForgeConfigSpec.IntValue UNION_REQUIRED_TRIALS;
   public static final ForgeConfigSpec.IntValue UNION_PROUD_SOUL_COST;
   public static final ForgeConfigSpec.DoubleValue UNION_OUTGOING;
   public static final ForgeConfigSpec.DoubleValue UNION_INCOMING;
   public static final ForgeConfigSpec.IntValue UNION_END_RESONANCE_LOSS;
   public static final ForgeConfigSpec.IntValue UNION_WEAKNESS_TICKS;
   public static final ForgeConfigSpec.IntValue UNION_BACKLASH_TICKS;
   public static final ForgeConfigSpec.BooleanValue SPIRIT_SOUNDS_ENABLED;
   public static final ForgeConfigSpec.BooleanValue SPIRIT_AMBIENT_ENABLED;
   public static final ForgeConfigSpec.DoubleValue SPIRIT_SOUND_VOLUME;

   private ModConfigs() {
   }

   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      b.comment("Contract-Tetra-Integration").push("contract_tetra");
      SUMMON_COOLDOWN_TICKS = b.comment("cooldown between shadow co-attacks / recalls").defineInRange("summon_cooldown_ticks", 60, 0, 200000);
      RESONANCE_PER_KILL = b.defineInRange("resonance_per_kill", 1, 0, 100000);
      GUARDIAN_COOLDOWN_TICKS = b.defineInRange("guardian_cooldown_ticks", 1200, 0, 2000000);
      GUARDIAN_RESONANCE_COST = b.defineInRange("guardian_resonance_cost", 30, 0, 1000000);
      GUARDIAN_CRYSTAL_FALLBACK_COST = b.defineInRange("guardian_crystal_fallback_cost", 1, 0, 64);
      GUARDIAN_SHIELD_TICKS = b.defineInRange("guardian_shield_ticks", 200, 0, 200000);
      GUARDIAN_SHIELD_AMOUNT = b.defineInRange("guardian_shield_amount", (double)8.0F, (double)0.0F, (double)1000.0F);
      FORGE_RISK_ENABLED = b.comment("disable all forge failure rolls").define("forge_risk_enabled", false);
      FORGE_FAIL_CHANCE = b.defineInRange("forge_fail_chance", (double)0.0F, (double)0.0F, (double)1.0F);
      RESONANCE_PER_CORE = b.comment("resonance gained when using a Soul Blade Core on an already-injected weapon").defineInRange("resonance_per_core", 25, 0, 100000);
      SHADOW_DAMAGE_RATIO = b.comment("shadow co-attack extra damage as a ratio of the player's hit damage (default 1.0 = simultaneous same attack)").defineInRange("shadow_damage_ratio", (double)1.0F, (double)0.0F, (double)5.0F);
      SHADOW_DAMAGE_FLAT = b.comment("flat extra shadow co-attack damage").defineInRange("shadow_damage_flat", 0, 0, 1000);
      DEBUG_MESSAGES = b.comment("show contract state messages above the action bar").define("debug_messages", true);
      LIBERATION_RESONANCE_COST = b.comment("resonance cost to activate Spirit Liberation (V key)").defineInRange("liberation_resonance_cost", 25, 0, 1000000);
      LIBERATION_TICKS = b.comment("base duration of Spirit Liberation in ticks (inscription adds 40 per level)").defineInRange("liberation_ticks", 200, 20, 200000);
      LIBERATION_COOLDOWN_TICKS = b.defineInRange("liberation_cooldown_ticks", 1200, 0, 2000000);
      LIBERATION_DAMAGE_BONUS = b.comment("extra damage ratio during Spirit Liberation (inscription +0.04/level)").defineInRange("liberation_damage_bonus", 0.35, (double)0.0F, (double)5.0F);
      b.pop();
      b.comment("Combat tuning per design doc 7.9f (blade panels / special blades)").push("combat");
      SUPREME_ATTACK = b.comment("supreme blade baseAttackModifier (doc cap 7.0)").defineInRange("supreme_attack", (double)7.0F, (double)0.0F, (double)20.0F);
      SLAIN_ATTACK = b.comment("hatred_slain blade baseAttackModifier (doc 6.5)").defineInRange("slain_attack", (double)6.5F, (double)0.0F, (double)20.0F);
      MAD_MIN_MULT = b.comment("mad blade minimum random damage multiplier").defineInRange("mad_min_mult", 0.2, (double)0.0F, (double)4.0F);
      MAD_MAX_MULT = b.comment("mad blade maximum random damage multiplier").defineInRange("mad_max_mult", (double)4.0F, (double)0.0F, (double)8.0F);
      SATIETY_DAMAGE_PER_LEVEL = b.comment("gluttony damage bonus per satiety level").defineInRange("satiety_damage_per_level", 0.1, (double)0.0F, (double)1.0F);
      GLUTTONY_HUNGER_PENALTY = b.comment("gluttony damage penalty while hungry").defineInRange("gluttony_hunger_penalty", 0.3, (double)0.0F, (double)1.0F);
      b.pop();
      b.comment("Human-Blade Union (design doc union_state): high-cost limited fusion state").push("union");
      UNION_DURATION_TICKS = b.comment("union duration in ticks (15~20s)").defineInRange("union_duration_ticks", 360, 100, 1200);
      UNION_COOLDOWN_TICKS = b.comment("cooldown after a union ends in ticks (120s)").defineInRange("union_cooldown_ticks", 2400, 0, 2000000);
      UNION_RESONANCE_COST = b.comment("resonance consumed once when starting a union").defineInRange("union_resonance_cost", 50, 0, 1000000);
      UNION_REQUIRED_RESONANCE = b.comment("resonance must be at least this value to start a union").defineInRange("union_required_resonance", 100, 1, 1000000);
      UNION_REQUIRED_DOMINANT_LEVEL = b.comment("dominant emotion bond level must be at least this value (IV)").defineInRange("union_required_dominant_level", 4, 1, 5);
      UNION_REQUIRED_TRIALS = b.comment("number of completed spirit trials (high-order imprints) required").defineInRange("union_required_trials", 1, 0, 6);
      UNION_PROUD_SOUL_COST = b.comment("proud soul consumed once when starting a union").defineInRange("union_proud_soul_cost", 30, 0, 100000);
      UNION_OUTGOING = b.comment("outgoing damage multiplier while united").defineInRange("union_outgoing", 1.15, (double)1.0F, (double)3.0F);
      UNION_INCOMING = b.comment("incoming damage multiplier while united").defineInRange("union_incoming", 0.9, 0.1, (double)1.0F);
      UNION_END_RESONANCE_LOSS = b.comment("extra resonance loss when the union ends").defineInRange("union_end_resonance_loss", 10, 0, 1000000);
      UNION_WEAKNESS_TICKS = b.comment("weakness duration (ticks) after a normal union ends").defineInRange("union_weakness_ticks", 100, 0, 6000);
      UNION_BACKLASH_TICKS = b.comment("extra backlash duration (ticks) for mad/slain blades").defineInRange("union_backlash_ticks", 80, 0, 6000);
      b.pop();
      b.comment("Spirit sound and ambience (design doc 7.9c)").push("sound");
      SPIRIT_SOUNDS_ENABLED = b.comment("master switch for contract spirit sounds (blade, rituals, prompts)").define("spirit_sounds_enabled", true);
      SPIRIT_AMBIENT_ENABLED = b.comment("ambient noise while holding a spirit blade (low hum, night chime etc.)").define("spirit_ambient_enabled", true);
      SPIRIT_SOUND_VOLUME = b.comment("global volume multiplier for spirit sounds").defineInRange("spirit_sound_volume", (double)1.0F, (double)0.0F, (double)2.0F);
      b.pop();
      SPEC = b.build();
   }
}
