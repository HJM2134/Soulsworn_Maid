package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.util.Msg;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class StoryDirector {
   private static final Map<UUID, Playback> ACTIVE = new HashMap();

   private StoryDirector() {
   }

   public static boolean isPlaying(ServerPlayer player) {
      return player != null && ACTIVE.containsKey(player.getUUID());
   }

   public static void skip(ServerPlayer player) {
      if (player != null) {
         if (ACTIVE.remove(player.getUUID()) != null) {
            player.sendSystemMessage(Component.translatable("message.contract_spirit.cutscene_skipped").withStyle(ChatFormatting.GRAY));
         } else {
            Msg.important(player, "message.contract_spirit.skip_none");
         }

      }
   }

   public static boolean play(ServerPlayer player, ItemStack stack, String sceneId) {
      if (player != null && !player.level().isClientSide && sceneId != null && !sceneId.isEmpty()) {
         if (ACTIVE.containsKey(player.getUUID())) {
            return false;
         } else if (stack != null && !stack.isEmpty() && StoryJournal.played(stack, sceneId)) {
            return false;
         } else {
            List<Timed> steps = build(sceneId, stack);
            if (steps.isEmpty()) {
               return false;
            } else {
               steps.sort(Comparator.comparingInt(Timed::at));
               if (stack != null && !stack.isEmpty()) {
                  StoryJournal.markPlayed(stack, sceneId);
               }

               ACTIVE.put(player.getUUID(), new Playback(steps, sceneId));
               sendSkipHint(player);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         Playback p = (Playback)ACTIVE.get(player.getUUID());
         if (p == null) {
            if (player.tickCount % 40 == 0) {
               branchCheck(player);
            }

         } else if (player.isDeadOrDying()) {
            ACTIVE.remove(player.getUUID());
         } else {
            ++p.ticks;

            while(p.next < p.steps.size() && p.ticks >= ((Timed)p.steps.get(p.next)).at()) {
               Timed st = (Timed)p.steps.get(p.next++);

               try {
                  st.run.accept(player);
               } catch (Throwable var4) {
               }
            }

            if (p.next >= p.steps.size()) {
               ACTIVE.remove(player.getUUID());
            }

         }
      }
   }

   private static void sendSkipHint(ServerPlayer player) {
      Component skip = Component.literal("[").append(Component.translatable("message.contract_spirit.cutscene_skip")).append(Component.literal("]")).withStyle((s) -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/contractspirit skip")));
      player.sendSystemMessage(Component.translatable("message.contract_spirit.cutscene_start").withStyle(ChatFormatting.GRAY).append(Component.literal(" ")).append(skip));
   }

   private static void branchCheck(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (!stack.isEmpty() && EmotionDynamics.isBlade(stack) && stack.getTag() != null) {
         String v = null;
         String form = stack.getTag().getString("ExtremeForm");
         if (!form.isEmpty()) {
            switch (form) {
               case "loyalty":
               case "love":
               case "yearning":
               case "fear":
               case "dread":
               case "obsession":
               case "joy":
               case "slain":
                  v = form;
            }
         }

         if (v == null) {
            if (TwinBladeHandler.isTwin(stack)) {
               v = "twin";
            } else if (GluttonyHandler.isGluttony(stack)) {
               v = "gluttony";
            } else if (MadBladeHandler.isMad(stack)) {
               v = "mad";
            }
         }

         if (v != null) {
            String scene = "story_" + v;
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
            if (cw != null && cw.getSpiritLevel() > 0) {
               if (!StoryJournal.played(stack, scene)) {
                  StoryJournal.advance(stack, "branch");
                  play(player, stack, scene);
               }
            }
         }
      }
   }

   private static List<Timed> build(String sceneId, ItemStack stack) {
      List<Timed> s = new ArrayList();
      String emo = emoOf(stack);
      if (sceneId.equals("bond")) {
         s.add(new Timed(0, (p) -> {
            title(p, "story.contract_spirit.title_bond", "story.contract_spirit.sub_bond");
            sound(p, SoundEvents.BELL_BLOCK, 0.8F, 1.2F);
            burst(p, ParticleTypes.HEART, 18, 1.2, 0.02);
            ring(p, 16752324, 1.2, 14, (double)1.0F);
         }));
         addLines(s, 20, 45, "story.contract_spirit.bond", 4);
         s.add(new Timed(100, (p) -> {
            ring(p, 16765408, 1.6, 18, (double)1.0F);
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.4F);
         }));
         return s;
      } else if (!sceneId.equals("spirit_rise") && !sceneId.equals("spirit_manifest")) {
         if (sceneId.startsWith("trial_")) {
            String key = sceneId.substring(6);
            int rgb = colorOf(emo);
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_trial", "tooltip.contract_spirit.trial." + key);
               sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 0.9F, 1.25F);
               burst(p, emoParticle(emo), 16, 0.9, 0.08);
               ring(p, rgb, 0.9, 12, (double)1.0F);
            }));
            addLines(s, 15, 35, "story.contract_spirit.trial_" + key, 2);
            s.add(new Timed(75, (p) -> {
               ring(p, rgb, 1.4, 16, (double)1.0F);
               burst(p, ParticleTypes.END_ROD, 10, 0.8, 0.05);
            }));
            return s;
         } else if (sceneId.equals("rite_long")) {
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_rite", "story.contract_spirit.sub_rite");
               sound(p, SoundEvents.BEACON_ACTIVATE, 0.9F, 1.2F);
               burst(p, ParticleTypes.END_ROD, 24, (double)1.0F, 0.08);
               burst(p, ParticleTypes.SOUL_FIRE_FLAME, 12, 0.8, 0.04);
            }));
            addLines(s, 15, 40, "story.contract_spirit.rite", 2);
            s.add(new Timed(90, (p) -> ring(p, 16771496, (double)1.5F, 18, (double)1.0F)));
            return s;
         } else if (sceneId.startsWith("polar_")) {
            String form = sceneId.substring(6);
            String femo = emoForForm(form);
            int rgb = colorOf(femo);
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_polar", "story.contract_spirit.polar_name_" + form);
               sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 0.9F, 0.8F);
               sound(p, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.2F);
               burst(p, emoParticle(femo), 30, 1.1, 0.08);
               ring(p, rgb, 1.2, 16, (double)1.0F);
            }));
            addLines(s, 20, 40, "story.contract_spirit.polar_" + form, 3);
            s.add(new Timed(130, (p) -> {
               ring(p, rgb, 1.7, 22, (double)1.0F);
               ring(p, rgb, 0.9, 14, 1.6);
               burst(p, emoParticle(femo), 24, 1.2, 0.1);
            }));
            return s;
         } else if (sceneId.startsWith("form_")) {
            int var10000;
            switch (sceneId.substring(5)) {
               case "blade" -> var10000 = 16743275;
               case "moon" -> var10000 = 8366312;
               case "soul" -> var10000 = 16752324;
               default -> var10000 = 16769126;
            }

            int rgb = var10000;
            s.add(new Timed(0, (p) -> {
               sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.1F);
               burst(p, ParticleTypes.ENCHANT, 18, 0.9, 0.2);
               ring(p, rgb, (double)1.0F, 12, (double)1.0F);
            }));
            addLines(s, 10, 30, "story.contract_spirit.form_" + sceneId.substring(5), 1);
            return s;
         } else if (sceneId.equals("oath")) {
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_oath", "story.contract_spirit.sub_oath");
               sound(p, SoundEvents.BEACON_ACTIVATE, 0.9F, 1.15F);
               burst(p, ParticleTypes.TOTEM_OF_UNDYING, 24, (double)1.0F, 0.2);
               ring(p, 16766044, 1.3, 16, (double)1.0F);
            }));
            addLines(s, 15, 35, "story.contract_spirit.oath", 2);
            return s;
         } else if (sceneId.equals("supreme")) {
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_supreme", "story.contract_spirit.sub_supreme");
               sound(p, SoundEvents.TOTEM_USE, 1.0F, 1.0F);
               sound(p, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.3F);
               burst(p, ParticleTypes.TOTEM_OF_UNDYING, 40, 1.2, 0.4);
               burst(p, ParticleTypes.SOUL_FIRE_FLAME, 30, (double)1.0F, 0.15);
               ring(p, 16773808, 1.4, 18, (double)1.0F);
            }));
            addLines(s, 25, 40, "story.contract_spirit.supreme", 5);
            s.add(new Timed(220, (p) -> {
               ring(p, 16773808, (double)2.0F, 24, (double)1.0F);
               ring(p, 16777215, (double)1.0F, 16, 1.6);
               burst(p, ParticleTypes.END_ROD, 30, 1.4, 0.1);
               sound(p, SoundEvents.BELL_RESONATE, 0.9F, 1.2F);
            }));
            return s;
         } else if (sceneId.equals("hatred_awaken")) {
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_hatred", "story.contract_spirit.sub_hatred");
               sound(p, SoundEvents.WITHER_SPAWN, 1.0F, 0.9F);
               sound(p, SoundEvents.WITHER_AMBIENT, 1.0F, 0.6F);
               burst(p, ParticleTypes.LARGE_SMOKE, 26, 1.2, 0.05);
               burst(p, ParticleTypes.SOUL_FIRE_FLAME, 20, (double)1.0F, 0.05);
            }));
            addLines(s, 20, 45, "story.contract_spirit.hatred_awaken", 3);
            s.add(new Timed(150, (p) -> {
               ring(p, 9109504, 1.6, 18, (double)1.0F);
               burst(p, ParticleTypes.SMOKE, 20, 1.2, 0.04);
            }));
            return s;
         } else if (sceneId.equals("hatred_end")) {
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_hatred_end", "story.contract_spirit.sub_hatred_end");
               sound(p, SoundEvents.WITHER_DEATH, 1.0F, 0.7F);
               burst(p, ParticleTypes.SOUL_FIRE_FLAME, 24, 1.2, 0.08);
               burst(p, ParticleTypes.LARGE_SMOKE, 16, 1.2, 0.04);
            }));
            addLines(s, 20, 40, "story.contract_spirit.hatred_end", 2);
            return s;
         } else if (sceneId.equals("guard")) {
            s.add(new Timed(0, (p) -> {
               sound(p, SoundEvents.SHIELD_BLOCK, 0.9F, 1.1F);
               burst(p, ParticleTypes.TOTEM_OF_UNDYING, 12, 0.8, 0.1);
               ring(p, 16771496, (double)1.0F, 12, 1.2);
            }));
            addLines(s, 4, 20, "story.contract_spirit.guard", 1);
            return s;
         } else if (sceneId.equals("sacrifice_grief")) {
            s.add(new Timed(0, (p) -> {
               sound(p, SoundEvents.WITHER_AMBIENT, 0.7F, 0.5F);
               burst(p, ParticleTypes.FALLING_DRIPSTONE_WATER, 10, 0.8, 0.02);
            }));
            addLines(s, 6, 30, "story.contract_spirit.sacrifice_grief", 1);
            return s;
         } else if (sceneId.startsWith("story_")) {
            String v = sceneId.substring(6);
            int rgb = storyColor(v);
            s.add(new Timed(0, (p) -> {
               title(p, "story.contract_spirit.title_story", "story.contract_spirit.name_" + v);
               sound(p, storySound(v), 0.85F, 1.05F);
               burst(p, storyParticle(v), 26, 1.1, 0.06);
               ring(p, rgb, 1.1, 14, (double)1.0F);
            }));
            addLines(s, 20, 45, "story.contract_spirit.story_" + v, 4);
            s.add(new Timed(200, (p) -> {
               ring(p, rgb, 1.7, 20, (double)1.0F);
               ring(p, rgb, 0.9, 12, 1.6);
               burst(p, storyParticle(v), 18, 1.1, 0.06);
            }));
            return s;
         } else {
            return s;
         }
      } else {
         boolean rise = sceneId.equals("spirit_rise");
         String pre = rise ? "rise" : "manifest";
         s.add(new Timed(0, (p) -> {
            title(p, "story.contract_spirit.title_" + pre, "story.contract_spirit.sub_" + pre);
            sound(p, rise ? SoundEvents.ENCHANTMENT_TABLE_USE : SoundEvents.BEACON_ACTIVATE, 0.9F, 1.15F);
            burst(p, rise ? ParticleTypes.ENCHANT : ParticleTypes.TOTEM_OF_UNDYING, 30, (double)1.0F, 0.3);
            burst(p, ParticleTypes.SOUL_FIRE_FLAME, 16, 0.7, 0.03);
         }));
         addLines(s, 20, 40, "story.contract_spirit." + pre, 3);
         s.add(new Timed(100, (p) -> {
            ring(p, rise ? 12572650 : 16771496, 1.4, 16, (double)1.0F);
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.3F);
         }));
         return s;
      }
   }

   private static int storyColor(String v) {
      int var10000;
      switch (v) {
         case "loyalty" -> var10000 = 16766044;
         case "love" -> var10000 = 16735370;
         case "yearning" -> var10000 = 5224134;
         case "fear" -> var10000 = 12572650;
         case "dread" -> var10000 = 7240587;
         case "obsession" -> var10000 = 8077284;
         case "joy" -> var10000 = 16769126;
         case "twin" -> var10000 = 13147391;
         case "gluttony" -> var10000 = 14262374;
         case "mad" -> var10000 = 10165040;
         case "slain" -> var10000 = 5902106;
         default -> var10000 = 13421772;
      }

      return var10000;
   }

   private static SoundEvent storySound(String v) {
      SoundEvent var10000;
      switch (v) {
         case "loyalty":
            var10000 = SoundEvents.BELL_BLOCK;
            break;
         case "love":
            var10000 = SoundEvents.AMETHYST_BLOCK_CHIME;
            break;
         case "yearning":
            var10000 = SoundEvents.AMETHYST_BLOCK_CHIME;
            break;
         case "fear":
         case "dread":
            var10000 = SoundEvents.CANDLE_EXTINGUISH;
            break;
         case "obsession":
            var10000 = SoundEvents.SOUL_ESCAPE;
            break;
         case "joy":
            var10000 = SoundEvents.PLAYER_LEVELUP;
            break;
         case "twin":
            var10000 = SoundEvents.AMETHYST_CLUSTER_BREAK;
            break;
         case "gluttony":
            var10000 = SoundEvents.GENERIC_EAT;
            break;
         case "mad":
            var10000 = SoundEvents.WITHER_AMBIENT;
            break;
         case "slain":
            var10000 = SoundEvents.WITHER_DEATH;
            break;
         default:
            var10000 = SoundEvents.BELL_BLOCK;
      }

      return var10000;
   }

   private static ParticleOptions storyParticle(String v) {
      SimpleParticleType var10000;
      switch (v) {
         case "loyalty" -> var10000 = ParticleTypes.TOTEM_OF_UNDYING;
         case "love" -> var10000 = ParticleTypes.HEART;
         case "yearning" -> var10000 = ParticleTypes.END_ROD;
         case "fear" -> var10000 = ParticleTypes.WHITE_ASH;
         case "dread" -> var10000 = ParticleTypes.ASH;
         case "obsession" -> var10000 = ParticleTypes.SOUL;
         case "joy" -> var10000 = ParticleTypes.HAPPY_VILLAGER;
         case "twin" -> var10000 = ParticleTypes.FIREWORK;
         case "gluttony" -> var10000 = ParticleTypes.CRIT;
         case "mad" -> var10000 = ParticleTypes.LARGE_SMOKE;
         case "slain" -> var10000 = ParticleTypes.SOUL_FIRE_FLAME;
         default -> var10000 = ParticleTypes.END_ROD;
      }

      return var10000;
   }

   private static void addLines(List<Timed> out, int start, int gap, String prefix, int count) {
      for(int i = 0; i < count; ++i) {
         int n = i + 1;
         out.add(new Timed(start + i * gap, (p) -> line(p, prefix + "_" + n)));
      }

   }

   public static void monologue(ServerPlayer player, ItemStack stack, String ctx) {
      if (player != null && stack != null && !stack.isEmpty() && !player.level().isClientSide) {
         monologue(player, stack, emoOf(stack), ctx);
      }
   }

   public static void monologue(ServerPlayer player, ItemStack stack, String emo, String ctx) {
      if (player != null && stack != null && !stack.isEmpty() && !player.level().isClientSide) {
         if (!ACTIVE.containsKey(player.getUUID())) {
            if (emo == null || emo.isEmpty()) {
               emo = "yearning";
            }

            String key = "story.contract_spirit.mono_" + emo + "_" + ctx;
            if (StoryJournal.markSeen(stack, key)) {
               player.sendSystemMessage(Component.translatable(key).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
            }
         }
      }
   }

   public static void ambient(ServerPlayer player) {
      if (player != null && player.tickCount % 60 == 0) {
         ItemStack held = player.getMainHandItem();
         if (!held.isEmpty() && EmotionDynamics.isBlade(held)) {
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(held).resolve().orElse(null);
            if (cw != null && cw.getSpiritLevel() > 0) {
               String path = player.level().dimension().location().getPath();
               String key = path.equals("overworld") ? "overworld" : (path.equals("the_nether") ? "nether" : (path.equals("the_end") ? "end" : "other"));
               CompoundTag pd = player.getPersistentData();
               String flag = "cti_amb_" + key;
               if (!pd.getBoolean(flag)) {
                  pd.putBoolean(flag, true);
                  if (!ACTIVE.containsKey(player.getUUID())) {
                     player.sendSystemMessage(Component.translatable("story.contract_spirit.ambient_" + key).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
                  }
               }
            }
         }
      }
   }

   public static void artFlourish(ServerPlayer player, ItemStack stack, String kind) {
      if (player != null && !player.level().isClientSide) {
         String emo = emoOf(stack);
         int rgb = colorOf(emo);
         ServerLevel level = player.serverLevel();
         Vec3 look = player.getLookAngle();
         double baseYaw = Math.atan2(look.z, look.x);
         DustParticleOptions d = new DustParticleOptions(rgbVec(rgb), 1.2F);

         for(int i = -4; i <= 4; ++i) {
            double a = baseYaw + (double)i * 0.22;
            double r = 1.4 + (double)(4 - Math.abs(i)) * 0.12;
            level.sendParticles(d, player.getX() + Math.cos(a) * r, player.getY() + 1.15, player.getZ() + Math.sin(a) * r, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
         }

         level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + look.x * 1.8, player.getY() + 1.1, player.getZ() + look.z * 1.8, 2, 0.15, 0.1, 0.15, (double)0.0F);
         level.sendParticles(emoParticle(emo), player.getX() + look.x * 1.6, player.getY() + 1.1, player.getZ() + look.z * 1.6, 8, 0.4, 0.4, 0.4, 0.05);
         level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.25F);
         level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.5F);
      }
   }

   public static void idle(ServerPlayer player) {
      if (player != null && player.tickCount % 5 == 0) {
         ItemStack held = player.getMainHandItem();
         if (!held.isEmpty() && EmotionDynamics.isBlade(held)) {
            IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(held).resolve().orElse(null);
            if (cw != null && cw.getSpiritLevel() > 0) {
               String emo = emoOf(held);
               int rgb = colorOf(emo);
               ServerLevel level = player.serverLevel();
               double a = (double)(player.tickCount % 60) / (double)60.0F * Math.PI * (double)2.0F;
               DustParticleOptions d = new DustParticleOptions(rgbVec(rgb), 0.9F);

               for(int k = 0; k < 2; ++k) {
                  double ang = a + (double)k * Math.PI;
                  level.sendParticles(d, player.getX() + Math.cos(ang) * (double)0.75F, player.getY() + 1.05 + 0.1 * Math.sin(a * (double)2.0F), player.getZ() + Math.sin(ang) * (double)0.75F, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
               }

               if (player.tickCount % 50 == 0) {
                  level.sendParticles(emoParticle(emo), player.getX(), player.getY() + 1.1, player.getZ(), 2, 0.35, 0.4, 0.35, (double)0.0F);
               }

               if (player.swingTime == 1) {
                  Vec3 look = player.getLookAngle();
                  double yaw = Math.atan2(look.z, look.x);
                  DustParticleOptions arc = new DustParticleOptions(rgbVec(rgb), 1.1F);

                  for(int i = -3; i <= 3; ++i) {
                     double ang = yaw + (double)i * 0.2;
                     level.sendParticles(arc, player.getX() + Math.cos(ang) * (double)1.5F, player.getY() + 1.15, player.getZ() + Math.sin(ang) * (double)1.5F, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
                  }

                  level.sendParticles(ParticleTypes.CRIT, player.getX() + look.x * (double)1.5F, player.getY() + 1.1, player.getZ() + look.z * (double)1.5F, 3, 0.2, 0.1, 0.2, (double)0.0F);
               }

            }
         }
      }
   }

   private static String emoOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String m = EmotionEnchantHandler.moodKey(stack);
         return m != null && !m.isEmpty() ? m : "yearning";
      } else {
         return "yearning";
      }
   }

   private static String emoForForm(String form) {
      String var10000;
      switch (form) {
         case "yearning":
            var10000 = "yearning";
            break;
         case "love":
            var10000 = "love";
            break;
         case "obsession":
            var10000 = "obsession";
            break;
         case "loyalty":
            var10000 = "loyalty";
            break;
         case "fear":
         case "dread":
            var10000 = "fear";
            break;
         case "joy":
            var10000 = "joy";
            break;
         default:
            var10000 = "yearning";
      }

      return var10000;
   }

   private static int colorOf(String emo) {
      int var10000;
      switch (emo) {
         case "love":
            var10000 = 16735370;
            break;
         case "obsession":
            var10000 = 8077284;
            break;
         case "loyalty":
            var10000 = 16766044;
            break;
         case "hatred":
            var10000 = 9109504;
            break;
         case "fear":
         case "dread":
            var10000 = 12572650;
            break;
         case "joy":
            var10000 = 16769126;
            break;
         default:
            var10000 = 5224134;
      }

      return var10000;
   }

   private static ParticleOptions emoParticle(String emo) {
      SimpleParticleType var10000;
      switch (emo) {
         case "love":
            var10000 = ParticleTypes.HEART;
            break;
         case "obsession":
            var10000 = ParticleTypes.SOUL;
            break;
         case "loyalty":
            var10000 = ParticleTypes.TOTEM_OF_UNDYING;
            break;
         case "hatred":
            var10000 = ParticleTypes.LARGE_SMOKE;
            break;
         case "fear":
         case "dread":
            var10000 = ParticleTypes.WHITE_ASH;
            break;
         case "joy":
            var10000 = ParticleTypes.HAPPY_VILLAGER;
            break;
         default:
            var10000 = ParticleTypes.END_ROD;
      }

      return var10000;
   }

   private static Vector3f rgbVec(int rgb) {
      return new Vector3f((float)(rgb >> 16 & 255) / 255.0F, (float)(rgb >> 8 & 255) / 255.0F, (float)(rgb & 255) / 255.0F);
   }

   private static void title(ServerPlayer p, String titleKey, String subKey) {
      if (p.connection != null) {
         p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 65, 12));
         p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(titleKey).withStyle(ChatFormatting.GOLD)));
         if (subKey != null && !subKey.isEmpty()) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(subKey).withStyle(ChatFormatting.GRAY)));
         }

      }
   }

   private static void line(ServerPlayer p, String key) {
      p.sendSystemMessage(Component.translatable(key).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC}));
   }

   private static void sound(ServerPlayer p, SoundEvent e, float vol, float pitch) {
      ServerLevel l = p.serverLevel();
      l.playSound((Player)null, p.getX(), p.getY(), p.getZ(), e, SoundSource.PLAYERS, vol, pitch);
   }

   private static void burst(ServerPlayer p, ParticleOptions o, int count, double r, double speed) {
      ServerLevel l = p.serverLevel();
      l.sendParticles(o, p.getX(), p.getY() + (double)1.0F, p.getZ(), count, r, r * 0.8, r, speed);
   }

   private static void ring(ServerPlayer p, int rgb, double radius, int points, double yOff) {
      ServerLevel l = p.serverLevel();
      DustParticleOptions d = new DustParticleOptions(rgbVec(rgb), 1.0F);

      for(int i = 0; i < points; ++i) {
         double a = (Math.PI * 2D) * (double)i / (double)points;
         l.sendParticles(d, p.getX() + Math.cos(a) * radius, p.getY() + yOff, p.getZ() + Math.sin(a) * radius, 1, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

   }

   private static record Timed(int at, Consumer<ServerPlayer> run) {
   }

   private static final class Playback {
      final List<Timed> steps;
      final String id;
      int next;
      int ticks;

      Playback(List<Timed> steps, String id) {
         this.steps = steps;
         this.id = id;
      }
   }

   private static final class Ctx {
      final ItemStack stack;
      final String emo;

      Ctx(ItemStack stack, String emo) {
         this.stack = stack;
         this.emo = emo;
      }
   }
}
