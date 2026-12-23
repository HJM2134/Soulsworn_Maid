package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.Msg;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

public final class EmotionStates {
   public static final String LAST_MASK = "cti_states";
   public static final String[] KEYS = new String[]{"ainian", "chizhi", "tongpao", "sishou", "aihenjiaojia", "wannian"};

   private EmotionStates() {
   }

   public static int mask(ItemStack s) {
      if (s != null && !s.isEmpty()) {
         int y = EmotionEnchantHandler.lvl(s, "yearning");
         int l = EmotionEnchantHandler.lvl(s, "love");
         int o = EmotionEnchantHandler.lvl(s, "obsession");
         int lo = EmotionEnchantHandler.lvl(s, "loyalty");
         int h = EmotionEnchantHandler.lvl(s, "hatred");
         int m = 0;
         if (y >= 5 && l >= 5) {
            m |= 1;
         }

         if (l >= 5 && o >= 5) {
            m |= 2;
         }

         if (l >= 5 && lo >= 5) {
            m |= 4;
         }

         if (o >= 5 && lo >= 5) {
            m |= 8;
         }

         if (y >= 5 && l >= 5 && h >= 5) {
            m |= 16;
         }

         if (y >= 5 && l >= 5 && o >= 5 && lo >= 5 && h >= 5) {
            m |= 32;
         }

         return m;
      } else {
         return 0;
      }
   }

   public static boolean has(ItemStack s, String key) {
      for(int i = 0; i < KEYS.length; ++i) {
         if (KEYS[i].equals(key)) {
            return (mask(s) & 1 << i) != 0;
         }
      }

      return false;
   }

   public static float outgoingMult(ItemStack s) {
      int m = mask(s);
      float mult = 1.0F;
      if ((m & 2) != 0) {
         mult *= 1.1F;
      }

      if ((m & 16) != 0) {
         mult *= 1.2F;
      }

      if ((m & 32) != 0) {
         mult *= 1.1F;
      }

      return mult;
   }

   public static float incomingMult(ItemStack s) {
      int m = mask(s);
      float mult = 1.0F;
      if ((m & 2) != 0) {
         mult *= 0.95F;
      }

      if ((m & 4) != 0) {
         mult *= 0.92F;
      }

      if ((m & 8) != 0) {
         mult *= 0.9F;
      }

      if ((m & 32) != 0) {
         mult *= 0.9F;
      }

      return mult;
   }

   public static float healBonus(ItemStack s) {
      int m = mask(s);
      float heal = 0.0F;
      if ((m & 1) != 0) {
         heal += 0.5F;
      }

      if ((m & 16) != 0) {
         ++heal;
      }

      return heal;
   }

   public static void tick(ServerPlayer player) {
      ItemStack main = player.getMainHandItem();
      if (!main.isEmpty() && EmotionDynamics.isBlade(main)) {
         int m = mask(main);
         long g = player.level().getGameTime();
         if (m != 0) {
            if ((m & 1) != 0 && g % 40L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100, 0, true, false, false));
            }

            if ((m & 16) != 0 && g % 60L == 0L && player.getHealth() > 4.0F) {
               player.hurt(player.damageSources().magic(), 1.0F);
            }

            if (g % 20L == 0L) {
               Level var6 = player.level();
               if (var6 instanceof ServerLevel) {
                  ServerLevel sl = (ServerLevel)var6;
                  double x = player.getX();
                  double y = player.getY() + (double)1.0F;
                  double z = player.getZ();
                  if ((m & 1) != 0) {
                     sl.sendParticles(ParticleTypes.HEART, x, y, z, 2, 0.4, (double)0.5F, 0.4, (double)0.0F);
                  }

                  if ((m & 8) != 0) {
                     sl.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y, z, 3, (double)0.5F, 0.6, (double)0.5F, 0.1);
                  }

                  if ((m & 16) != 0) {
                     sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 4, 0.4, 0.6, 0.4, 0.02);
                  }

                  if ((m & 32) != 0) {
                     sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.3, z, 4, (double)0.5F, 0.6, (double)0.5F, 0.05);
                  }
               }
            }
         }

         if (g % 10L == 0L) {
            CompoundTag tag = main.getOrCreateTag();
            int prev = tag.getInt("cti_states");
            int added = m & ~prev;
            int removed = prev & ~m;
            if (added != 0 || removed != 0) {
               for(int i = 0; i < KEYS.length; ++i) {
                  int bit = 1 << i;
                  if ((added & bit) != 0) {
                     Msg.important(player, "message.contract_spirit.state_on." + KEYS[i]);
                  }

                  if ((removed & bit) != 0) {
                     Msg.action(player, "message.contract_spirit.state_off." + KEYS[i]);
                  }
               }

               tag.putInt("cti_states", m);
            }
         }

      }
   }

   public static void appendTooltip(ItemStack s, List<Component> tip) {
      int m = mask(s);
      if (m != 0) {
         for(int i = 0; i < KEYS.length; ++i) {
            if ((m & 1 << i) != 0) {
               String var10001 = KEYS[i];
               tip.add(Component.translatable("state.contract_spirit." + var10001).withStyle(ChatFormatting.GOLD));
            }
         }

      }
   }
}
