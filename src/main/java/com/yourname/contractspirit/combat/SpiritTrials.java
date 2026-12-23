package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Advancements;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SpiritTrials {
   public static final int MOON = 1;
   public static final int SOOTHE = 2;
   public static final int MIRROR = 4;
   public static final int THUNDER = 8;
   public static final int NIGHTWALK = 16;
   public static final int VIGIL = 32;
   public static final int ALL = 63;
   private static final String[] KEYS = new String[]{"moon", "soothe", "mirror", "thunder", "nightwalk", "vigil"};
   private static final int[] BITS = new int[]{1, 2, 4, 8, 16, 32};
   public static final int TICKS_MOON = 300;
   public static final int TICKS_SOOTHE = 300;
   public static final int TICKS_THUNDER = 200;
   public static final int TICKS_NIGHTWALK = 400;
   private static final Map<UUID, Progress> PROGRESS = new HashMap();

   private SpiritTrials() {
   }

   public static String keyOf(int bit) {
      for(int i = 0; i < BITS.length; ++i) {
         if (BITS[i] == bit) {
            return KEYS[i];
         }
      }

      return "moon";
   }

   public static int bitCount(int mask) {
      return Integer.bitCount(mask & 63);
   }

   public static int requiredForLevel(int level) {
      switch (level) {
         case 1 -> {
            return 3;
         }
         case 2 -> {
            return 12;
         }
         case 3 -> {
            return 48;
         }
         case 4 -> {
            return 63;
         }
         default -> {
            return 0;
         }
      }
   }

   public static int missingForLevel(int level, int mask) {
      return requiredForLevel(level) & ~(mask & 63);
   }

   public static Component name(int bit) {
      return Component.translatable("tooltip.contract_spirit.trial." + keyOf(bit));
   }

   public static Component missingNames(int missingMask) {
      Component out = Component.empty();
      boolean first = true;

      for(int i = 0; i < BITS.length; ++i) {
         if ((missingMask & BITS[i]) != 0) {
            if (!first) {
               out = out.copy().append(Component.literal("、"));
            }

            out = out.copy().append(name(BITS[i]));
            first = false;
         }
      }

      return out;
   }

   private static ItemStack findBlade(ServerPlayer player) {
      ItemStack main = player.getMainHandItem();
      if (isSpiritBlade(main)) {
         return main;
      } else {
         ItemStack off = player.getOffhandItem();
         if (isSpiritBlade(off)) {
            return off;
         } else {
            for(ItemStack st : player.getInventory().items) {
               if (isSpiritBlade(st)) {
                  return st;
               }
            }

            return null;
         }
      }
   }

   private static boolean isSpiritBlade(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && SpiritPresence.hasMaidInside(cw);
      } else {
         return false;
      }
   }

   private static boolean isSpiritNoMaid(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         return cw != null && cw.hasInjectedSpirit() && !SpiritPresence.hasMaidInside(cw);
      } else {
         return false;
      }
   }

   private static boolean holdsSpiritWithoutMaid(ServerPlayer player) {
      if (isSpiritNoMaid(player.getMainHandItem())) {
         return true;
      } else if (isSpiritNoMaid(player.getOffhandItem())) {
         return true;
      } else {
         for(ItemStack st : player.getInventory().items) {
            if (isSpiritNoMaid(st)) {
               return true;
            }
         }

         return false;
      }
   }

   private static IContractWeapon resolve(ItemStack stack) {
      return stack != null && !stack.isEmpty() && ItemCompat.isContractBlade(stack) ? (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null) : null;
   }

   private static boolean isNight(ServerLevel level) {
      long t = level.getDayTime() % 24000L;
      return t >= 13000L && t < 23000L;
   }

   private static boolean offer(ServerPlayer player, IContractWeapon cw, int bit) {
      if (cw == null) {
         return false;
      } else {
         int mask = cw.getTrialMask();
         if ((mask & bit) != 0) {
            return false;
         } else {
            cw.setTrialMask(mask | bit);
            String key = keyOf(bit);
            Advancements.award(player, "trial_" + key);
            if (((mask | bit) & 63) == 63) {
               Advancements.award(player, "trials_all");
            }

            Msg.important(player, "message.contract_spirit.trial_done." + key);
            SpiritSound.imprint(player);
            ServerLevel level = player.serverLevel();
            level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 30, 0.6, 0.8, 0.6, (double)1.0F);
            ItemStack st = findBlade(player);
            if (st != null) {
               StoryJournal.advance(st, "form");
               StoryDirector.play(player, st, "trial_" + key);
            }

            return true;
         }
      }
   }

   private static void ring(ServerLevel level, ServerPlayer player, ParticleOptions type, double radius, double height, int count, double speed) {
      for(int i = 0; i < count; ++i) {
         double a = (Math.PI * 2D) * (double)i / (double)count + (double)player.tickCount * 0.05;
         level.sendParticles(type, player.getX() + Math.cos(a) * radius, player.getY() + height, player.getZ() + Math.sin(a) * radius, 1, (double)0.0F, 0.02, (double)0.0F, speed);
      }

   }

   public static void tick(ServerPlayer player) {
      if (player != null) {
         Progress p = (Progress)PROGRESS.computeIfAbsent(player.getUUID(), (k) -> new Progress());
         ItemStack blade = findBlade(player);
         IContractWeapon cw = resolve(blade);
         ServerLevel level = player.serverLevel();
         if (cw == null) {
            p.moon = 0;
            p.soothe = 0;
            p.thunder = 0;
            p.nightwalk = 0;
            p.vigilReady = false;
            if (player.tickCount % 200 == 0 && holdsSpiritWithoutMaid(player)) {
               Msg.action(player, "message.contract_spirit.trial_need_maid");
            }

         } else {
            int mask = cw.getTrialMask();
            boolean night = isNight(level);
            boolean hasSky = level.canSeeSky(player.blockPosition());
            long dayTime = level.getDayTime() % 24000L;
            if ((mask & 1) == 0) {
               if (night && hasSky && player.getXRot() < -40.0F) {
                  ++p.moon;
                  if (p.moon % 10 == 0) {
                     ring(level, player, ParticleTypes.END_ROD, 1.1, 2.2, 10, 0.01);
                  }

                  if (p.moon >= 300) {
                     p.moon = 0;
                     offer(player, cw, 1);
                  }
               } else if (p.moon > 0) {
                  p.moon = Math.max(0, p.moon - 2);
               }
            }

            if ((mask & 2) == 0) {
               if (level.dimension() == Level.NETHER) {
                  List<Ghast> ghasts = level.getEntitiesOfClass(Ghast.class, player.getBoundingBox().inflate((double)24.0F), Entity::isAlive);
                  boolean calm = !ghasts.isEmpty() && player.getDeltaMovement().horizontalDistanceSqr() < 0.04 && !player.isSprinting();
                  if (calm) {
                     ++p.soothe;
                     if (p.soothe % 5 == 0) {
                        for(Ghast ghast : ghasts) {
                           level.sendParticles(ParticleTypes.SOUL, ghast.getX(), ghast.getY() + (double)1.0F, ghast.getZ(), 6, 1.2, 1.2, 1.2, 0.01);
                        }
                     }

                     if (p.soothe % 20 == 0) {
                        for(Ghast ghast : ghasts) {
                           ghast.setTarget((LivingEntity)null);
                        }
                     }

                     if (p.soothe >= 300) {
                        p.soothe = 0;
                        offer(player, cw, 2);
                     }
                  } else if (p.soothe > 0) {
                     p.soothe = Math.max(0, p.soothe - 2);
                  }
               } else {
                  p.soothe = 0;
               }
            }

            if ((mask & 8) == 0) {
               if (level.isThundering() && hasSky && level.isRainingAt(player.blockPosition())) {
                  ++p.thunder;
                  if (p.thunder % 10 == 0) {
                     level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + (double)1.0F, player.getZ(), 6, 0.6, 0.8, 0.6, 0.1);
                  }

                  if (p.thunder >= 200) {
                     p.thunder = 0;
                     offer(player, cw, 8);
                  }
               } else if (p.thunder > 0) {
                  p.thunder = Math.max(0, p.thunder - 2);
               }
            }

            if ((mask & 16) == 0) {
               if (night && player.isSprinting() && player.onGround()) {
                  ++p.nightwalk;
                  if (p.nightwalk % 20 == 0) {
                     level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 0.3, player.getZ(), 8, (double)0.5F, 0.2, (double)0.5F, (double)0.5F);
                  }

                  if (p.nightwalk >= 400) {
                     p.nightwalk = 0;
                     offer(player, cw, 16);
                  }
               } else if (p.nightwalk > 0) {
                  p.nightwalk = Math.max(0, p.nightwalk - 2);
               }
            }

            if ((mask & 32) == 0) {
               if (dayTime >= 22500L && dayTime < 24000L) {
                  p.vigilReady = true;
                  if (player.tickCount % 20 == 0) {
                     ring(level, player, ParticleTypes.SOUL, 0.8, 0.2, 8, 0.02);
                  }
               } else if (p.vigilReady && dayTime >= 0L && dayTime < 600L) {
                  p.vigilReady = false;
                  offer(player, cw, 32);
               } else if (dayTime >= 600L && dayTime < 22500L) {
                  p.vigilReady = false;
               }
            }

         }
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
      if (!event.getEntity().level().isClientSide) {
         Player var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (isNight(player.serverLevel())) {
               ItemStack stack = event.getItemStack();
               if (!isSpiritBlade(stack)) {
                  stack = player.getMainHandItem();
                  if (!isSpiritBlade(stack)) {
                     stack = player.getOffhandItem();
                  }
               }

               if (!isSpiritBlade(stack)) {
                  if (isSpiritNoMaid(player.getMainHandItem()) || isSpiritNoMaid(player.getOffhandItem())) {
                     Msg.action(player, "message.contract_spirit.trial_need_maid");
                  }

               } else {
                  IContractWeapon cw = resolve(stack);
                  if (cw != null && (cw.getTrialMask() & 4) == 0) {
                     ServerLevel level = player.serverLevel();
                     BlockPos pos = event.getPos();
                     boolean water = level.getBlockState(pos).is(Blocks.WATER) || level.getBlockState(pos.below()).is(Blocks.WATER) || level.getBlockState(pos).is(Blocks.WATER_CAULDRON);
                     if (water) {
                        if (offer(player, cw, 4)) {
                           level.sendParticles(ParticleTypes.GLOW, (double)pos.getX() + (double)0.5F, (double)pos.getY() + 0.9, (double)pos.getZ() + (double)0.5F, 24, (double)0.5F, 0.2, (double)0.5F, 0.02);
                           level.sendParticles(ParticleTypes.SQUID_INK, (double)pos.getX() + (double)0.5F, (double)pos.getY() + 0.9, (double)pos.getZ() + (double)0.5F, 10, 0.4, 0.1, 0.4, 0.01);
                           level.playSound((Player)null, pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.PLAYERS, 0.7F, 1.2F);
                        }

                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      if (!event.getEntity().level().isClientSide) {
         PROGRESS.remove(event.getEntity().getUUID());
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
   }

   private static final class Progress {
      int moon;
      int soothe;
      int thunder;
      int nightwalk;
      boolean vigilReady;

      private Progress() {
      }
   }
}
