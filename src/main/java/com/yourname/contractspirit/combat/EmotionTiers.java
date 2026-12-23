package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class EmotionTiers {
   private static final String HIT_TAG = "cti_emo_hits";
   private static final String OBS_CD = "cti_emo_obs_cd";
   private static final String HATE_UNTIL = "cti_emo_hate_until";
   private static final String[] KEYS = new String[]{"love", "obsession", "loyalty", "hatred", "fear", "joy"};
   private static final String FEAR_CD = "cti_emo_fear_cd";
   private static final String MAX_PROUD_SOUL_KEY = "cti_emo_proud_cap";

   private EmotionTiers() {
   }

   private static boolean bound(IContractWeapon cw) {
      return cw != null && (!cw.getStoredMaidData().isEmpty() || cw.isRealMaidOut() || cw.getBoundMaidUuid() != null);
   }

   private static IContractWeapon heldSpirit(ServerPlayer player) {
      ItemStack s = player.getMainHandItem();
      return !s.isEmpty() && SpiritPresence.hasMaidInside(s) ? (IContractWeapon)ContractWeaponProvider.get(s).resolve().orElse(null) : null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onOutgoing(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         Entity var2 = event.getSource().getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getDirectEntity() == player) {
               ItemStack s = player.getMainHandItem();
               if (SpiritPresence.hasMaidInside(s)) {
                  LivingEntity target = event.getEntity();
                  int hits = player.getPersistentData().getInt("cti_emo_hits") + 1;
                  player.getPersistentData().putInt("cti_emo_hits", hits);
                  float mult = 1.0F;
                  int obs = EmotionEnchantHandler.lvl(s, "obsession");
                  int hate = EmotionEnchantHandler.lvl(s, "hatred");
                  if (obs >= 1 && hits % 5 == 0) {
                     mult *= 1.15F;
                  }

                  if (obs >= 5 && hits % 3 == 0) {
                     mult *= 1.2F;
                     player.heal(1.0F);
                  }

                  if (hate >= 1 && target.getHealth() >= target.getMaxHealth() * 0.9F) {
                     mult *= 1.15F;
                  }

                  if (hate >= 4 && target.getHealth() < target.getMaxHealth() * 0.5F) {
                     mult *= 1.1F;
                  }

                  if (hate >= 5 && hits % 3 == 0) {
                     mult *= 1.2F;
                     target.setSecondsOnFire(4);
                  }

                  if (hate >= 2 && (long)player.tickCount < player.getPersistentData().getLong("cti_emo_hate_until")) {
                     mult *= 1.2F;
                  }

                  if (mult != 1.0F) {
                     event.setAmount(event.getAmount() * mult);
                  }

               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onIncoming(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (event.getSource().getEntity() != player) {
               ItemStack s = player.getMainHandItem();
               if (SpiritPresence.hasMaidInside(s)) {
                  IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(s).resolve().orElse(null);
                  float mult = 1.0F;
                  int love = EmotionEnchantHandler.lvl(s, "love");
                  int lo = EmotionEnchantHandler.lvl(s, "loyalty");
                  if (love >= 2 && bound(cw)) {
                     mult *= 0.95F;
                  }

                  if (lo >= 4) {
                     mult *= 0.95F;
                  }

                  int fear = EmotionEnchantHandler.lvl(s, "fear");
                  float hpRatio = player.getMaxHealth() <= 0.0F ? 1.0F : player.getHealth() / player.getMaxHealth();
                  if (fear >= 1 && hpRatio <= 0.4F) {
                     mult *= 0.95F;
                  }

                  if (fear >= 4) {
                     Entity var10 = event.getSource().getEntity();
                     if (var10 instanceof LivingEntity) {
                        LivingEntity attacker = (LivingEntity)var10;
                        if (attacker.getMaxHealth() >= 20.0F) {
                           mult *= 0.92F;
                        }
                     }
                  }

                  if (fear >= 5 && hpRatio <= 0.4F) {
                     mult *= 0.93F;
                  }

                  if (mult != 1.0F) {
                     event.setAmount(event.getAmount() * mult);
                  }

                  if (fear >= 2) {
                     player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false, true));
                  }

                  if (fear >= 3 && (long)player.tickCount >= player.getPersistentData().getLong("cti_emo_fear_cd")) {
                     player.getPersistentData().putLong("cti_emo_fear_cd", (long)(player.tickCount + 100));
                     player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
                  }

                  int obs = EmotionEnchantHandler.lvl(s, "obsession");
                  if (obs >= 3 && (long)player.tickCount >= player.getPersistentData().getLong("cti_emo_obs_cd")) {
                     player.getPersistentData().putLong("cti_emo_obs_cd", (long)(player.tickCount + 100));
                     player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false, true));
                  }

                  int hate = EmotionEnchantHandler.lvl(s, "hatred");
                  if (hate >= 2) {
                     player.getPersistentData().putLong("cti_emo_hate_until", (long)(player.tickCount + 120));
                  }

               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (!(event.getEntity() instanceof Player)) {
            Entity var2 = event.getSource().getEntity();
            if (var2 instanceof ServerPlayer) {
               ServerPlayer player = (ServerPlayer)var2;
               if (event.getSource().getDirectEntity() == player) {
                  ItemStack s = player.getMainHandItem();
                  if (SpiritPresence.hasMaidInside(s)) {
                     int obs = EmotionEnchantHandler.lvl(s, "obsession");
                     int hate = EmotionEnchantHandler.lvl(s, "hatred");
                     int love = EmotionEnchantHandler.lvl(s, "love");
                     if (obs >= 2) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0, true, false, true));
                     }

                     if (obs >= 4) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, true, false, true));
                     }

                     if (hate >= 3) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0, true, false, true));
                     }

                     if (love >= 5) {
                        player.heal(1.0F);
                     }

                     int joy = EmotionEnchantHandler.lvl(s, "joy");
                     if (joy >= 1) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, true));
                     }

                     if (joy >= 2) {
                        player.heal(1.0F);
                     }

                     if (joy >= 3) {
                        player.giveExperiencePoints(2);
                     }

                     if (joy >= 4) {
                        addProudSoul(s, 1);
                     }

                     if (joy >= 5) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false, true));
                        player.heal(1.0F);
                        addProudSoul(s, 2);
                     }

                     player.getPersistentData().putInt("cti_emo_hits", 0);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END && !event.player.level().isClientSide) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            ItemStack s = player.getMainHandItem();
            if (!s.isEmpty() && SpiritPresence.hasMaidInside(s)) {
               IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(s).resolve().orElse(null);
               if (cw != null) {
                  boolean bound = bound(cw);
                  int love = EmotionEnchantHandler.lvl(s, "love");
                  int lo = EmotionEnchantHandler.lvl(s, "loyalty");
                  if (love >= 1 && bound && player.tickCount % 100 == 0) {
                     player.heal(1.0F);
                  }

                  if (love >= 4 && bound && player.tickCount % 60 == 0) {
                     player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0, true, false, true));
                  }

                  if (lo >= 3 && bound && player.tickCount % 20 == 0) {
                     player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 45, 0, true, false, true));
                  }

                  int fear = EmotionEnchantHandler.lvl(s, "fear");
                  float hpRatio = player.getMaxHealth() <= 0.0F ? 1.0F : player.getHealth() / player.getMaxHealth();
                  if (fear >= 5 && hpRatio <= 0.4F && player.tickCount % 40 == 0 && player.getHealth() < player.getMaxHealth()) {
                     player.heal(0.5F);
                  }

               }
            } else {
               player.getPersistentData().putInt("cti_emo_hits", 0);
            }
         }
      }
   }

   private static void addProudSoul(ItemStack stack, int gain) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         if (stack.getTag().contains("bladeState", 10)) {
            CompoundTag root = stack.getTag();
            CompoundTag bs = root.getCompound("bladeState").copy();
            int cap = Math.max(1000, bs.getInt("proudSoul"));
            bs.putInt("proudSoul", Math.min(cap, bs.getInt("proudSoul") + gain));
            root.put("bladeState", bs);
         }
      }
   }

   public static void appendTooltip(ItemStack stack, List<Component> tip) {
      if (stack != null && !stack.isEmpty() && SpiritPresence.hasMaidInside(stack)) {
         for(String k : KEYS) {
            int lv = EmotionEnchantHandler.lvl(stack, k);
            if (lv > 0) {
               tip.add(Component.translatable("tooltip.contract_spirit.emotion_tier." + k + "." + lv).withStyle(ChatFormatting.GRAY));
            }
         }

      }
   }
}
