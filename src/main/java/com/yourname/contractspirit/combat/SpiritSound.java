package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SpiritSound {
   private SpiritSound() {
   }

   public static boolean enabled() {
      return (Boolean)ModConfigs.SPIRIT_SOUNDS_ENABLED.get();
   }

   private static void play(ServerPlayer player, SoundEvent event, float volume, float pitch) {
      if (enabled() && event != null) {
         float v = volume * (float)(double)ModConfigs.SPIRIT_SOUND_VOLUME.get();
         if (!(v <= 0.001F)) {
            ServerLevel level = player.serverLevel();
            level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, v, pitch);
         }
      }
   }

   public static void unionStart(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.UNION_START.get(), 0.9F, 1.0F);
   }

   public static void unionHeartbeat(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.UNION_HEARTBEAT.get(), 0.5F, 1.0F);
   }

   public static void unionEnd(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.UNION_END.get(), 0.8F, 1.0F);
   }

   public static void liberationStart(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.LIBERATION_RISE.get(), 0.95F, 1.0F);
   }

   public static void liberationEnd(ServerPlayer p) {
      play(p, SoundEvents.BELL_RESONATE, 0.4F, 1.3F);
   }

   public static void guardian(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.GUARDIAN_GUARD.get(), 0.9F, 1.0F);
   }

   public static void projection(ServerPlayer p) {
      play(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.45F, 1.4F);
   }

   public static void imprint(ServerPlayer p) {
      play(p, (SoundEvent)ModSounds.IMPRINT_CHIME.get(), 0.85F, 1.0F);
   }

   public static void form(ServerPlayer p, String formKey) {
      if (formKey == null) {
         formKey = "";
      }

      switch (formKey) {
         case "love":
         case "loyalty":
         case "joy":
            play(p, (SoundEvent)ModSounds.FORM_SOUL.get(), 0.7F, 1.0F);
            break;
         case "yearning":
         case "fear":
         case "dread":
            play(p, (SoundEvent)ModSounds.FORM_MOON.get(), 0.7F, 1.0F);
            break;
         case "obsession":
         case "hatred":
         case "supreme":
            play(p, (SoundEvent)ModSounds.FORM_BLADE.get(), 0.7F, 1.0F);
            break;
         default:
            play(p, SoundEvents.BELL_BLOCK, 0.5F, 1.2F);
      }

   }

   public static void ambient(ServerPlayer p, ItemStack held, int level, boolean night) {
      if (enabled() && (Boolean)ModConfigs.SPIRIT_AMBIENT_ENABLED.get()) {
         if (held != null && !held.isEmpty() && level > 0) {
            if (ItemCompat.isContractBlade(held)) {
               long t = p.level().getGameTime();
               String form = ExtremeBladeHandler.formOf(held);
               boolean dark = "hatred".equals(form) || "slain".equals(form) || "obsession".equals(form);
               if (t % 80L == 0L) {
                  play(p, (SoundEvent)ModSounds.AMBIENT_HUM.get(), 0.3F, dark ? 0.72F : 1.0F);
               }

               if (night && t % 160L == 44L) {
                  play(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.22F, 1.6F);
               }

            }
         }
      }
   }

   public static void onHit(ServerPlayer p, ItemStack held) {
      if (enabled() && held != null && !held.isEmpty()) {
         if (!(p.getRandom().nextFloat() > 0.25F)) {
            switch (ExtremeBladeHandler.formOf(held)) {
               case "love":
                  play(p, SoundEvents.BELL_BLOCK, 0.3F, 1.7F);
                  break;
               case "yearning":
                  play(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.32F, 1.4F);
                  break;
               case "loyalty":
                  play(p, SoundEvents.ANVIL_USE, 0.26F, 1.9F);
                  break;
               case "obsession":
                  play(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.38F, 0.65F);
                  break;
               case "hatred":
                  play(p, SoundEvents.WARDEN_HEARTBEAT, 0.32F, 0.75F);
                  break;
               case "fear":
               case "dread":
                  play(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.3F, 1.5F);
                  break;
               case "joy":
                  play(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.32F, 1.5F);
                  break;
               case "supreme":
                  play(p, SoundEvents.BELL_RESONATE, 0.3F, 1.1F);
                  break;
               default:
                  play(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.22F, 1.2F);
            }

         }
      }
   }
}
