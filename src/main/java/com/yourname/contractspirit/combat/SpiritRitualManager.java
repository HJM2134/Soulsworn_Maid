package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.item.RitualScrollItem;
import com.yourname.contractspirit.tetra.registration.ModItems;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class SpiritRitualManager {
   public static final int REQUIRE_TICKS = 160;
   public static final int CONVERT_TICKS = 200;
   private static final double MAX_DIST_SQR = (double)64.0F;
   private static final int GRACE_TICKS = 25;
   private static final ResourceLocation SOUL_FORGE_ID = ResourceLocation.fromNamespaceAndPath("contract_tetra_integ", "soul_forge");
   private static final Map<UUID, Session> ACTIVE = new HashMap();

   private SpiritRitualManager() {
   }

   public static boolean isActive(ServerPlayer player) {
      return player != null && ACTIVE.containsKey(player.getUUID());
   }

   public static void useCore(ServerPlayer player, ItemStack weapon, ItemStack core) {
      IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(weapon).resolve().orElse(null);
      if (cw != null) {
         if (!cw.hasInjectedSpirit()) {
            tryStart(player, weapon, core);
         } else if (cw.getSpiritLevel() < 2) {
            Msg.important(player, "message.contract_spirit.use_core_vein_hint");
         } else if (cw.getSpiritLevel() < 5) {
            LongRiteManager.useCore(player, weapon, core, cw);
         } else {
            int add = (Integer)ModConfigs.RESONANCE_PER_CORE.get();
            cw.setContractResonance(cw.getContractResonance() + add);
            if (!core.isEmpty()) {
               core.shrink(1);
            }

            Msg.important(player, "message.contract_spirit.resonance_added", add, cw.getContractResonance());
            Msg.sync(player);
         }
      }
   }

   public static boolean tryStart(ServerPlayer player, ItemStack weapon, ItemStack core) {
      IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(weapon).resolve().orElse(null);
      if (cw == null) {
         return false;
      } else if (EternalBond.isForeignBlade(player, cw)) {
         Msg.important(player, "message.contract_spirit.love_token_no_second");
         return false;
      } else if (cw.hasInjectedSpirit()) {
         Msg.important(player, "message.contract_spirit.ritual_already");
         return false;
      } else if (isActive(player)) {
         Msg.important(player, "message.contract_spirit.ritual_in_progress");
         return false;
      } else {
         long dayTime = player.serverLevel().getDayTime() % 24000L;
         if (dayTime >= 13000L && dayTime <= 23000L) {
            if (!RitualScrollItem.hasReadAll(player)) {
               Msg.important(player, "message.contract_spirit.ritual_need_scrolls", Integer.bitCount(RitualScrollItem.readMask(player)));
               return false;
            } else if (!nearForge(player)) {
               Msg.important(player, "message.contract_spirit.ritual_need_forge");
               return false;
            } else if (player.getHealth() <= 6.0F) {
               Msg.important(player, "message.contract_spirit.ritual_need_health");
               return false;
            } else {
               Item crystal = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("slashblade", "proudsoul_crystal"));
               int crystals = crystal == null ? 0 : countItem(player, crystal);
               int obsidian = countItem(player, Items.CRYING_OBSIDIAN);
               int embers = countItem(player, (Item)ModItems.SPIRIT_EMBER.get());
               if (crystals >= 4 && obsidian >= 2 && embers >= 1) {
                  takeItem(player, crystal, 4);
                  takeItem(player, Items.CRYING_OBSIDIAN, 2);
                  takeItem(player, (Item)ModItems.SPIRIT_EMBER.get(), 1);
                  if (!core.isEmpty()) {
                     core.shrink(1);
                  }

                  ACTIVE.put(player.getUUID(), new Session(weapon, player.position(), SpiritRitualManager.Kind.INITIAL, ""));
                  player.hurt(player.damageSources().magic(), 3.0F);
                  Msg.important(player, "message.contract_spirit.ritual_start");
                  ServerLevel level = player.serverLevel();
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
                  level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + (double)1.0F, player.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
                  Msg.sync(player);
                  return true;
               } else {
                  Msg.important(player, "message.contract_spirit.ritual_need_materials", crystals, obsidian, embers);
                  return false;
               }
            }
         } else {
            Msg.important(player, "message.contract_spirit.ritual_need_night");
            return false;
         }
      }
   }

   private static void tryStartConversion(ServerPlayer player, ItemStack weapon, ItemStack core, IContractWeapon cw) {
      if (cw.getSpiritLevel() >= 2) {
         Msg.important(player, "message.contract_spirit.convert_already");
      } else if (isActive(player)) {
         Msg.important(player, "message.contract_spirit.ritual_in_progress");
      } else if (cw.isRealMaidOut()) {
         Msg.important(player, "message.contract_spirit.convert_recall_maid");
      } else if (cw.getStoredMaidData().isEmpty()) {
         Msg.important(player, "message.contract_spirit.convert_need_maid");
      } else {
         long dayTime = player.serverLevel().getDayTime() % 24000L;
         if (dayTime >= 13000L && dayTime <= 23000L) {
            if (!nearForge(player)) {
               Msg.important(player, "message.contract_spirit.convert_need_forge");
            } else if (player.getHealth() <= 6.0F) {
               Msg.important(player, "message.contract_spirit.convert_need_health");
            } else {
               Item crystal = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("slashblade", "proudsoul_crystal"));
               int crystals = crystal == null ? 0 : countItem(player, crystal);
               int obsidian = countItem(player, Items.CRYING_OBSIDIAN);
               if (crystals >= 4 && obsidian >= 2) {
                  takeItem(player, crystal, 4);
                  takeItem(player, Items.CRYING_OBSIDIAN, 2);
                  if (!core.isEmpty()) {
                     core.shrink(1);
                  }

                  String maidName = cw.getBoundMaidName() != null && !cw.getBoundMaidName().isEmpty() ? cw.getBoundMaidName() : "女仆";
                  ACTIVE.put(player.getUUID(), new Session(weapon, player.position(), SpiritRitualManager.Kind.CONVERT, maidName));
                  player.hurt(player.damageSources().magic(), 3.0F);
                  Msg.important(player, "message.contract_spirit.convert_start");
                  ServerLevel level = player.serverLevel();
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
                  level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 40, 0.6, 0.8, 0.6, 0.8);
                  Msg.sync(player);
               } else {
                  Msg.important(player, "message.contract_spirit.convert_need_materials", crystals, obsidian);
               }
            }
         } else {
            Msg.important(player, "message.contract_spirit.convert_need_night");
         }
      }
   }

   public static void tick(ServerPlayer player) {
      Session s = (Session)ACTIVE.get(player.getUUID());
      if (s != null) {
         IContractWeapon cw;
         boolean var10000;
         label96: {
            label95: {
               ++s.ticks;
               cw = (IContractWeapon)ContractWeaponProvider.get(s.weapon).resolve().orElse(null);
               if (s.weapon != null && !s.weapon.isEmpty() && cw != null && inInventory(player, s.weapon)) {
                  if (s.kind == SpiritRitualManager.Kind.CONVERT) {
                     if (cw.getSpiritLevel() == 1) {
                        break label95;
                     }
                  } else if (!cw.hasInjectedSpirit()) {
                     break label95;
                  }
               }

               var10000 = false;
               break label96;
            }

            var10000 = true;
         }

         boolean ok = var10000;
         if (!ok) {
            cancel(player, s.kind == SpiritRitualManager.Kind.CONVERT ? "message.contract_spirit.convert_cancel_blade" : "message.contract_spirit.ritual_cancel_blade");
         } else if (player.distanceToSqr(s.start) > (double)64.0F) {
            cancel(player, s.kind == SpiritRitualManager.Kind.CONVERT ? "message.contract_spirit.convert_cancel_far" : "message.contract_spirit.ritual_cancel_far");
         } else if (s.kind == SpiritRitualManager.Kind.CONVERT && cw.isRealMaidOut()) {
            cancel(player, "message.contract_spirit.convert_cancel_maid");
         } else if (s.ticks > 25 && player.hurtTime > 0) {
            cancel(player, s.kind == SpiritRitualManager.Kind.CONVERT ? "message.contract_spirit.convert_cancel_hurt" : "message.contract_spirit.ritual_cancel_hurt");
         } else {
            ServerLevel level = player.serverLevel();
            if (s.ticks % 5 == 0) {
               level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 6, 0.6, 0.7, 0.6, (double)0.5F);
            }

            if (s.kind == SpiritRitualManager.Kind.INITIAL) {
               if (s.ticks == 40) {
                  stage(player, "message.contract_spirit.ritual_stage_1", 0.9F, 1.05F);
               } else if (s.ticks == 80) {
                  stage(player, "message.contract_spirit.ritual_stage_2", 0.9F, 1.15F);
               } else if (s.ticks == 120) {
                  stage(player, "message.contract_spirit.ritual_stage_3", 0.9F, 1.25F);
               }

               if (s.ticks >= 160) {
                  ACTIVE.remove(player.getUUID());
                  cw.setSpiritLevel(1);
                  Advancements.award(player, "spirit_1");
                  cw.setSummonMode(SummonMode.OFF);
                  Msg.important(player, "message.contract_spirit.ritual_complete", s.weapon.getHoverName());
                  Msg.important(player, "message.contract_spirit.ritual_after");
                  level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 80, (double)1.0F, 1.2, (double)1.0F, (double)1.0F);
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 24, (double)0.5F, 0.8, (double)0.5F, 0.02);
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.6F);
                  Msg.sync(player);
                  StoryJournal.advance(s.weapon, "form");
                  StoryDirector.play(player, s.weapon, "spirit_rise");
               }
            } else {
               if (s.ticks == 50) {
                  stage(player, "message.contract_spirit.convert_stage_1", 0.9F, 1.0F);
               } else if (s.ticks == 100) {
                  stage(player, "message.contract_spirit.convert_stage_2", 0.9F, 1.1F);
               } else if (s.ticks == 150) {
                  stage(player, "message.contract_spirit.convert_stage_3", 0.9F, 1.2F);
               }

               if (s.ticks >= 200) {
                  ACTIVE.remove(player.getUUID());
                  cw.setSpiritLevel(2);
                  cw.setSummonMode(SummonMode.OFF);
                  Msg.important(player, "message.contract_spirit.convert_complete", s.maidName);
                  Msg.important(player, "message.contract_spirit.convert_projection");
                  level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 120, 1.1, 1.3, 1.1, (double)1.0F);
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 40, 0.6, 0.9, 0.6, 0.03);
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.15F);
                  level.playSound((Player)null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
                  Msg.sync(player);
                  StoryJournal.advance(s.weapon, "manifest");
                  StoryDirector.play(player, s.weapon, "spirit_manifest");
               }
            }

         }
      }
   }

   private static void stage(ServerPlayer player, String key, float volume, float pitch) {
      Msg.important(player, key);
      ServerLevel level = player.serverLevel();
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
      level.playSound((Player)null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, volume, pitch);
   }

   private static void cancel(ServerPlayer player, String key) {
      ACTIVE.remove(player.getUUID());
      Msg.important(player, key);
      player.level().playSound((Player)null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 1.2F);
   }

   private static boolean nearForge(ServerPlayer player) {
      Block forge = (Block)ForgeRegistries.BLOCKS.getValue(SOUL_FORGE_ID);
      if (forge == null) {
         return false;
      } else {
         BlockPos base = player.blockPosition();

         for(BlockPos pos : BlockPos.betweenClosed(base.offset(-6, -3, -6), base.offset(6, 3, 6))) {
            Block b = player.level().getBlockState(pos).getBlock();
            if (b == forge || b == ModBlocks.SPIRIT_LECTERN.get()) {
               return true;
            }
         }

         return false;
      }
   }

   private static int countItem(ServerPlayer player, Item item) {
      int n = 0;

      for(ItemStack st : player.getInventory().items) {
         if (st.is(item)) {
            n += st.getCount();
         }
      }

      if (player.getOffhandItem().is(item)) {
         n += player.getOffhandItem().getCount();
      }

      return n;
   }

   private static void takeItem(ServerPlayer player, Item item, int amount) {
      int left = amount;

      for(ItemStack st : player.getInventory().items) {
         if (left <= 0) {
            break;
         }

         if (st.is(item)) {
            int take = Math.min(left, st.getCount());
            st.shrink(take);
            left -= take;
         }
      }

      ItemStack off = player.getOffhandItem();
      if (left > 0 && off.is(item)) {
         int take = Math.min(left, off.getCount());
         off.shrink(take);
      }

   }

   private static boolean inInventory(ServerPlayer player, ItemStack stack) {
      for(ItemStack st : player.getInventory().items) {
         if (st == stack) {
            return true;
         }
      }

      return player.getOffhandItem() == stack;
   }

   private static enum Kind {
      INITIAL,
      CONVERT;

      private Kind() {
      }
   }

   private static final class Session {
      final ItemStack weapon;
      final Vec3 start;
      final Kind kind;
      final String maidName;
      int ticks;

      Session(ItemStack weapon, Vec3 start, Kind kind, String maidName) {
         this.weapon = weapon;
         this.start = start;
         this.kind = kind;
         this.maidName = maidName;
      }
   }
}
