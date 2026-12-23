package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.block.ModBlocks;
import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

public final class LongRiteManager {
   public static final String K_TARGET = "cti_rite_target";
   public static final String K_START = "cti_rite_start";
   public static final String K_WEAPON = "cti_rite_weapon";
   public static final String K_KILLS = "cti_rite_kills";
   public static final String K_NIGHTTICKS = "cti_rite_nightticks";
   public static final String K_STORM = "cti_rite_storm";
   public static final String K_NETHER = "cti_rite_nether";
   public static final String K_MISSING = "cti_rite_missing";
   public static final int NIGHT_TICKS = 6000;
   private static final long BLADE_MISSING_CANCEL = 2400L;
   private static final ResourceLocation SOUL_FORGE_ID = ResourceLocation.fromNamespaceAndPath("contract_tetra_integ", "soul_forge");

   private LongRiteManager() {
   }

   public static int reqTicks(int target) {
      if (target <= 3) {
         return 6000;
      } else {
         return target == 4 ? 12000 : 18000;
      }
   }

   public static int reqKills(int target) {
      if (target <= 3) {
         return 10;
      } else {
         return target == 4 ? 18 : 25;
      }
   }

   public static int reqNights(int target) {
      if (target <= 3) {
         return 1;
      } else {
         return target == 4 ? 2 : 3;
      }
   }

   public static boolean reqStorm(int target) {
      return target >= 4;
   }

   public static boolean reqNether(int target) {
      return target >= 5;
   }

   private static int reqTrials(int target) {
      return SpiritTrials.requiredForLevel(target - 1);
   }

   public static boolean isActive(ServerPlayer player) {
      return player != null && player.getPersistentData().getInt("cti_rite_target") > 0;
   }

   public static void useCore(ServerPlayer player, ItemStack weapon, ItemStack core, IContractWeapon cw) {
      if (EternalBond.isForeignBlade(player, cw)) {
         Msg.important(player, "message.contract_spirit.love_token_no_second");
      } else {
         CompoundTag data = player.getPersistentData();
         int level = cw.getSpiritLevel();
         if (level >= 2 && level < 5) {
            int target = level + 1;
            if (isActive(player)) {
               sendStatus(player, data);
            } else {
               int missing = reqTrials(target) & ~cw.getTrialMask();
               if (missing != 0) {
                  Msg.important(player, "message.contract_spirit.rite_need_trials", SpiritTrials.missingNames(missing));
               } else if (cw.getStoredMaidData().isEmpty()) {
                  Msg.important(player, "message.contract_spirit.rite_need_maid");
               } else if (!nearForge(player)) {
                  Msg.important(player, "message.contract_spirit.rite_need_forge");
               } else {
                  ServerLevel world = player.serverLevel();
                  long dayTime = world.getDayTime() % 24000L;
                  if (dayTime >= 13000L && dayTime <= 23000L) {
                     if (!core.isEmpty()) {
                        core.shrink(1);
                        data.putInt("cti_rite_target", target);
                        data.putLong("cti_rite_start", world.getGameTime());
                        data.putString("cti_rite_weapon", cw.ensureWeaponId());
                        data.putInt("cti_rite_kills", 0);
                        data.putInt("cti_rite_nightticks", 0);
                        data.putInt("cti_rite_storm", 0);
                        data.putInt("cti_rite_nether", 0);
                        data.putLong("cti_rite_missing", 0L);
                        Msg.important(player, "message.contract_spirit.rite_start", target, reqTicks(target) / 1200);
                        Advancements.award(player, "long_rite");
                        world.playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.85F);
                        world.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.8, 0.8, 0.8, 0.02);
                        Msg.sync(player);
                     }
                  } else {
                     Msg.important(player, "message.contract_spirit.rite_need_night");
                  }
               }
            }
         }
      }
   }

   public static void onKill(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      int target = data.getInt("cti_rite_target");
      if (target > 0) {
         if (findRiteBlade(player, data.getString("cti_rite_weapon")) != null) {
            int kills = data.getInt("cti_rite_kills");
            if (kills < reqKills(target)) {
               data.putInt("cti_rite_kills", kills + 1);
            }

         }
      }
   }

   public static void tick(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      int target = data.getInt("cti_rite_target");
      if (target > 0) {
         ServerLevel world = player.serverLevel();
         long now = world.getGameTime();
         if (player.isDeadOrDying()) {
            cancel(player, "message.contract_spirit.rite_cancel_dead");
         } else {
            ItemStack blade = findRiteBlade(player, data.getString("cti_rite_weapon"));
            if (blade == null) {
               long since = data.getLong("cti_rite_missing");
               if (since == 0L) {
                  data.putLong("cti_rite_missing", now);
               } else if (now - since > 2400L) {
                  cancel(player, "message.contract_spirit.rite_cancel_blade");
                  return;
               }
            } else {
               data.putLong("cti_rite_missing", 0L);
               IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(blade).resolve().orElse(null);
               if (cw == null || cw.getSpiritLevel() != target - 1) {
                  cancel(player, "message.contract_spirit.rite_cancel_blade");
                  return;
               }
            }

            long dayTime = world.getDayTime() % 24000L;
            if (dayTime >= 13000L && dayTime < 23000L) {
               int nightMult = SpiritBlades.nightTicksMult(findRiteBlade(player, data.getString("cti_rite_weapon")));
               data.putInt("cti_rite_nightticks", data.getInt("cti_rite_nightticks") + nightMult);
            }

            if (data.getInt("cti_rite_storm") == 0 && world.isThundering() && world.isRainingAt(player.blockPosition())) {
               data.putInt("cti_rite_storm", 1);
            }

            if (data.getInt("cti_rite_nether") == 0 && world.dimension() == Level.NETHER) {
               data.putInt("cti_rite_nether", 1);
            }

            long elapsed = now - data.getLong("cti_rite_start");
            if (player.tickCount % 100 == 0) {
               sendStatus(player, data);
            }

            boolean done = elapsed >= (long)reqTicks(target) && data.getInt("cti_rite_kills") >= reqKills(target) && data.getInt("cti_rite_nightticks") / 6000 >= reqNights(target) && (!reqStorm(target) || data.getInt("cti_rite_storm") == 1) && (!reqNether(target) || data.getInt("cti_rite_nether") == 1);
            if (done) {
               complete(player, target, blade);
            }

         }
      }
   }

   private static void complete(ServerPlayer player, int target, ItemStack blade) {
      IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(blade).resolve().orElse(null);
      clear(player.getPersistentData());
      if (cw != null) {
         cw.setSpiritLevel(target);
         if (target >= 5) {
            cw.setTrialMask(63);
         }

         int prevForm = cw.getForm();
         SpiritForm.settle(cw, target);
         int form = cw.getForm();
         if (form > 0) {
            Advancements.award(player, "form_" + SpiritForm.key(form));
            Msg.important(player, "message.contract_spirit.form_set_" + SpiritForm.key(form));
            if (form != prevForm) {
               Msg.important(player, "message.contract_spirit.form_change_" + SpiritForm.key(form));
               AppearanceFx.formSettled(player, blade, form);
            }

            if (target >= 5) {
               Msg.important(player, "message.contract_spirit.form_final_" + SpiritForm.key(form));
            }
         }
      }

      Advancements.award(player, "spirit_" + target);
      if (target >= 5 && SpiritBlades.transformToOath(player)) {
         Advancements.award(player, "blade_oath");
         Msg.important(player, "message.contract_spirit.oath_blade");
      }

      ServerLevel world = player.serverLevel();
      Msg.important(player, "message.contract_spirit.rite_complete_" + target);
      world.playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
      world.playSound((Player)null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.25F);
      double x = player.getX();
      double y = player.getY() + (double)1.0F;
      double z = player.getZ();
      world.sendParticles(ParticleTypes.END_ROD, x, y, z, 80, (double)1.0F, (double)1.0F, (double)1.0F, 0.08);
      world.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 60, 0.9, 0.9, 0.9, 0.2);
      world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y - 0.2, z, 40, 0.9, 0.8, 0.9, 0.05);
      if (target >= 4) {
         world.sendParticles(ParticleTypes.DRAGON_BREATH, x, y, z, 40, 1.2, 0.8, 1.2, 0.05);
      }

      if (target >= 5) {
         world.sendParticles(ParticleTypes.FLASH, x, y, z, 3, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F);
      }

      Msg.sync(player);
      StoryJournal.advance(blade, "divided");
      StoryDirector.play(player, blade, "rite_long");
   }

   private static void cancel(ServerPlayer player, String key) {
      clear(player.getPersistentData());
      Msg.important(player, key);
      Msg.sync(player);
   }

   private static void sendStatus(ServerPlayer player, CompoundTag data) {
      int target = data.getInt("cti_rite_target");
      if (target > 0) {
         long elapsed = player.level().getGameTime() - data.getLong("cti_rite_start");
         long remainSec = Math.max(0L, ((long)reqTicks(target) - elapsed + 19L) / 20L);
         int kills = data.getInt("cti_rite_kills");
         int nights = data.getInt("cti_rite_nightticks") / 6000;
         String storm = reqStorm(target) ? (data.getInt("cti_rite_storm") == 1 ? "✓" : "✗") : "-";
         String nether = reqNether(target) ? (data.getInt("cti_rite_nether") == 1 ? "✓" : "✗") : "-";
         Component msg = Component.translatable("message.contract_spirit.rite_progress", new Object[]{target, remainSec, kills, reqKills(target), nights, reqNights(target), storm, nether});
         player.displayClientMessage(msg, true);
      }
   }

   private static void clear(CompoundTag data) {
      data.remove("cti_rite_target");
      data.remove("cti_rite_start");
      data.remove("cti_rite_weapon");
      data.remove("cti_rite_kills");
      data.remove("cti_rite_nightticks");
      data.remove("cti_rite_storm");
      data.remove("cti_rite_nether");
      data.remove("cti_rite_missing");
   }

   private static ItemStack findRiteBlade(ServerPlayer player, String weaponId) {
      if (weaponId != null && !weaponId.isEmpty()) {
         for(ItemStack stack : player.getInventory().items) {
            if (matches(stack, weaponId)) {
               return stack;
            }
         }

         if (matches(player.getOffhandItem(), weaponId)) {
            return player.getOffhandItem();
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean matches(ItemStack stack, String weaponId) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && weaponId.equals(cw.getWeaponId());
      } else {
         return false;
      }
   }

   private static boolean nearForge(ServerPlayer player) {
      Block forge = (Block)ForgeRegistries.BLOCKS.getValue(SOUL_FORGE_ID);
      if (forge == null) {
         return false;
      } else {
         BlockPos pos = player.blockPosition();

         for(BlockPos p : BlockPos.betweenClosed(pos.offset(-8, -4, -8), pos.offset(8, 4, 8))) {
            Block b = player.level().getBlockState(p).getBlock();
            if (b == forge || b == ModBlocks.SPIRIT_LECTERN.get()) {
               return true;
            }
         }

         return false;
      }
   }
}
