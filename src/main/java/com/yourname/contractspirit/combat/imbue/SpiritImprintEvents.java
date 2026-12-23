package com.yourname.contractspirit.combat.imbue;

import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.MadBladeHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class SpiritImprintEvents {
   private static final String HURT_MOB_TIME = "CTImbueHurtMobTime";

   private SpiritImprintEvents() {
   }

   @Nullable
   public static ItemStack heldBlade(Player player) {
      if (player == null) {
         return null;
      } else {
         ItemStack s = player.getMainHandItem();
         return ItemCompat.isContractBlade(s) && SpiritPresence.hasMaidInside(s) ? s : null;
      }
   }

   @Nullable
   public static ItemStack ownedBlade(Player player) {
      if (player == null) {
         return null;
      } else if (heldBlade(player) != null) {
         return heldBlade(player);
      } else {
         for(ItemStack s : player.getInventory().offhand) {
            if (ItemCompat.isContractBlade(s) && SpiritPresence.hasMaidInside(s)) {
               return s;
            }
         }

         for(ItemStack s : player.getInventory().items) {
            if (ItemCompat.isContractBlade(s) && SpiritPresence.hasMaidInside(s)) {
               return s;
            }
         }

         return null;
      }
   }

   private static CompoundTag counters(Player player) {
      CompoundTag pd = player.getPersistentData();
      if (!pd.contains("CTImbueCnt", 10)) {
         pd.put("CTImbueCnt", new CompoundTag());
      }

      return pd.getCompound("CTImbueCnt");
   }

   private static void inc(CompoundTag cnt, String key) {
      cnt.putInt(key, cnt.getInt(key) + 1);
   }

   private static boolean isStill(Player player) {
      return player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!player.level().isClientSide) {
               long now = player.level().getGameTime();
               CompoundTag pd = player.getPersistentData();
               if (pd.contains("CTImbueKept", 10)) {
                  ItemStack kept = ItemStack.of(pd.getCompound("CTImbueKept"));
                  if (kept.isEmpty()) {
                     pd.remove("CTImbueKept");
                  } else if (player.getInventory().add(kept)) {
                     pd.remove("CTImbueKept");
                  } else {
                     pd.put("CTImbueKept", kept.save(new CompoundTag()));
                  }
               }

               ItemStack held = heldBlade(player);
               if (held != null) {
                  tickHeld(player, held, now);
               }

               if (player.tickCount % 20 == 0) {
                  acquireTick(player, now);
               }
            }
         }
      }
   }

   private static void tickHeld(ServerPlayer player, ItemStack held, long now) {
      if (SpiritImprints.has(held, SpiritImprint.WEN_QI) && player.tickCount % 60 == 0 && player.getHealth() < player.getMaxHealth()) {
         player.heal(1.0F * SpiritImprints.healBonus(held));
      }

      if (SpiritImprints.has(held, SpiritImprint.PING_XI) && player.isCrouching() && !SpiritImprints.inCombat(player)) {
         player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
      }

      if (SpiritImprints.has(held, SpiritImprint.ZHE_CANG) && player.isCrouching() && isStill(player)) {
         player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
      }

      if (SpiritImprints.has(held, SpiritImprint.ZHE_CANG) && !SpiritImprints.inCombat(player) && player.tickCount % 40 == 0) {
         SpiritImprints.repair(held, 0.0F);
      }

      if (SpiritImprints.has(held, SpiritImprint.XIAN_HUAN) && player.tickCount % 100 == 0) {
         SpiritImprints.repair(held, 0.0F);
      }

      if (SpiritImprints.has(held, SpiritImprint.ZHE_LIU) && SpiritImprints.atRecall(held, player) && player.tickCount % 20 == 0) {
         player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false, false));
      }

   }

   private static void acquireTick(ServerPlayer player, long now) {
      ItemStack blade = ownedBlade(player);
      if (blade != null) {
         CompoundTag cnt = counters(player);
         if (player.isSleeping()) {
            inc(cnt, "sleep");
         }

         if (player.isCrouching()) {
            inc(cnt, "sneak");
         }

         if (isStill(player) && player.onGround()) {
            inc(cnt, "still");
         }

         if (heldBlade(player) != null) {
            inc(cnt, "hold");
         }

         if (SpiritImprints.allyNear(player)) {
            inc(cnt, "ally");
         }

         if (isStill(player) && player.onGround() && !player.isCrouching() && !SpiritImprints.inCombat(player)) {
            inc(cnt, "rest_tick");
            if (cnt.getInt("rest_tick") >= 5) {
               cnt.putInt("rest_tick", 0);
               inc(cnt, "rest");
               if (SpiritImprints.has(blade, SpiritImprint.YE_CAN)) {
                  SpiritImprints.setBuff(player, "ye_can", 900);
               }
            }
         }

         if (cnt.contains("lx")) {
            double d = Math.hypot(player.getX() - cnt.getDouble("lx"), player.getZ() - cnt.getDouble("lz"));
            if (d > (double)0.0F && d < (double)100.0F) {
               cnt.putInt("travel", cnt.getInt("travel") + (int)Math.round(d));
            }
         }

         cnt.putDouble("lx", player.getX());
         cnt.putDouble("lz", player.getZ());
         if (SpiritImprints.has(blade, SpiritImprint.YE_CAN) && player.isSleeping() && now % 100L == 0L) {
            SpiritImprints.setBuff(player, "ye_can", 900);
         }

         for(SpiritImprint im : SpiritImprint.values()) {
            if (!SpiritImprints.has(blade, im) && SpiritImprints.canGrant(blade, im) && SpiritImprints.meetsTier(blade, im) && triggerMet(im, blade, player, cnt) && SpiritImprints.grant(blade, im)) {
               if (im == SpiritImprint.ZHE_LIU) {
                  SpiritImprints.recordRecall(blade, player);
               }

               Msg.important(player, "message.contract_spirit.imprint.granted", Component.translatable(im.nameKey()));
            }
         }

      }
   }

   private static boolean triggerMet(SpiritImprint im, ItemStack blade, ServerPlayer player, CompoundTag cnt) {
      boolean var10000;
      switch (im) {
         case WEN_QI -> var10000 = cnt.getInt("sleep") >= 2;
         case HONG_SHENG -> var10000 = cnt.getInt("sleep") >= 6;
         case CHU_SHOU -> var10000 = cnt.getInt("narrow") >= 2;
         case XIAN_HUAN -> var10000 = cnt.getInt("hold") >= 240;
         case PAN_SHI -> var10000 = cnt.getInt("block") >= 8;
         case TONG_PAO -> var10000 = cnt.getInt("ally") >= 100;
         case ZHE_LIU -> var10000 = cnt.getInt("travel") >= 300;
         case YAN_SHU -> var10000 = cnt.getInt("dim") >= 2;
         case JIU_XIA -> var10000 = cnt.getInt("pickup") >= 20;
         case CHAN_SUO -> var10000 = cnt.getInt("death") >= 2;
         case CAN_JIN -> var10000 = cnt.getInt("lowkill") >= 2;
         case GU_ZHI -> var10000 = cnt.getInt("lonekill") >= 5;
         case PING_XI -> var10000 = cnt.getInt("sneak") >= 100;
         case HAN_MANG -> var10000 = cnt.getInt("big") >= 8;
         case ZHE_CANG -> var10000 = cnt.getInt("still") >= 100;
         case LIE_BO -> var10000 = cnt.getInt("kills") >= 15;
         case SHI_ZHU -> var10000 = cnt.getInt("tame") >= 3;
         case GU_FENG -> var10000 = cnt.getInt("hatredkill") >= 3;
         case XIAN_HUA -> var10000 = cnt.getInt("kills") >= 20;
         case MING_LING -> var10000 = cnt.getInt("combo") >= 5;
         case YE_CAN -> var10000 = cnt.getInt("rest") >= 4;
         case SHUANG_QI -> var10000 = TwinBladeHandler.isTwin(blade) && TwinBladeHandler.findTwin(player) != null;
         case TAO_TIE -> var10000 = GluttonyHandler.isGluttony(blade) && GluttonyHandler.satietyLevel(blade) >= 5;
         case DIAN_WEN -> var10000 = MadBladeHandler.isMad(blade) && cnt.getInt("mad") >= 20;
         case HUI_SUI -> var10000 = "supreme".equals(ExtremeBladeHandler.formOf(blade)) && cnt.getInt("narrow") >= 1;
         default -> throw new IncompatibleClassChangeError();
      }

      return var10000;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof Player) {
            Player player = (Player)var2;
            Entity src = event.getSource().getEntity();
            SpiritImprints.markHurt(player, src);
            if (src != null) {
               player.getPersistentData().putLong("CTImbueHurtMobTime", player.level().getGameTime());
            }

            ItemStack held = heldBlade(player);
            if (held != null) {
               float amount = event.getAmount();
               float mult = SpiritImprints.incomingMult(held, player, event.getSource());
               float newAmount = amount * mult;
               long now = player.level().getGameTime();
               CompoundTag st = SpiritImprints.state(held);
               if (newAmount >= player.getHealth() && player.getHealth() > 0.0F) {
                  if (SpiritImprints.has(held, SpiritImprint.CHU_SHOU) && now >= st.getLong("cd_chushou") && player.getRandom().nextFloat() < 0.6F) {
                     newAmount = Math.max(0.5F, player.getHealth() - 1.0F);
                     st.putLong("cd_chushou", now + 1200L);
                     player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, false));
                     Msg.important(player, "message.contract_spirit.imprint.chushou", Component.translatable(SpiritImprint.CHU_SHOU.nameKey()));
                  } else if (SpiritImprints.has(held, SpiritImprint.HUI_SUI) && now >= st.getLong("cd_huisui")) {
                     newAmount = Math.max(0.5F, Math.min(newAmount * 0.3F, player.getHealth() - 1.0F));
                     st.putLong("cd_huisui", now + 1800L);
                     player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1, true, false, false));
                     Msg.important(player, "message.contract_spirit.imprint.huisui", Component.translatable(SpiritImprint.HUI_SUI.nameKey()));
                  }
               }

               event.setAmount(Math.max(0.1F, newAmount));
               CompoundTag cnt = counters(player);
               if (player.isBlocking() && player.getRandom().nextFloat() < 0.25F) {
                  inc(cnt, "block");
               }

               if (player.getHealth() - newAmount <= 6.0F) {
                  inc(cnt, "narrow");
               }
            }
         }

         Entity var13 = event.getSource().getEntity();
         if (var13 instanceof Player) {
            Player attacker = (Player)var13;
            if (event.getEntity() != attacker && !(event.getEntity() instanceof Player)) {
               ItemStack held = heldBlade(attacker);
               if (held != null) {
                  float mult = SpiritImprints.outgoingMult(held, attacker, event.getEntity()) * SpiritImprints.forgeOutgoingMult(held);
                  event.setAmount(event.getAmount() * mult);
                  Entity victim = event.getEntity();
                  if (SpiritImprints.has(held, SpiritImprint.SHI_ZHU) && attacker.getRandom().nextFloat() < 0.1F * (float)EmotionDynamics.backlashMultiplier(held)) {
                     attacker.hurt(attacker.damageSources().magic(), 2.0F);
                     Msg.action(attacker, "message.contract_spirit.imprint.backlash");
                  }

                  CompoundTag cnt = counters(attacker);
                  if (victim instanceof LivingEntity) {
                     LivingEntity le = (LivingEntity)victim;
                     if (le.getMaxHealth() >= 20.0F) {
                        inc(cnt, "big");
                     }
                  }

                  if (victim instanceof TamableAnimal) {
                     TamableAnimal ta = (TamableAnimal)victim;
                     if (ta.isTame()) {
                        inc(cnt, "tame");
                     }
                  }

                  if (SpiritImprints.has(held, SpiritImprint.DIAN_WEN) && MadBladeHandler.isMad(held)) {
                     inc(cnt, "mad");
                  }
               }
            }
         }

      }
   }

   @SubscribeEvent
   public static void onKnockback(LivingKnockBackEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof Player player) {
         if (player.isBlocking()) {
            if (player.level().isClientSide) {
               return;
            }

            ItemStack held = heldBlade(player);
            if (held != null && SpiritImprints.has(held, SpiritImprint.PAN_SHI)) {
               event.setStrength((float)((double)event.getStrength() * (double)0.5F));
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      Entity killer = event.getSource().getEntity();
      if (killer instanceof ServerPlayer player) {
         if (!event.getEntity().level().isClientSide) {
            ItemStack held = heldBlade(player);
            if (held == null) {
               return;
            }

            long now = player.level().getGameTime();
            CompoundTag cnt = counters(player);
            inc(cnt, "kills");
            if (SpiritImprints.lowHealth(player)) {
               inc(cnt, "lowkill");
            }

            if (!SpiritImprints.allyNear(player)) {
               inc(cnt, "lonekill");
            }

            if (now - player.getPersistentData().getLong("CTImbueHurtMobTime") <= 100L) {
               inc(cnt, "hatredkill");
            }

            if (SpiritImprints.has(held, SpiritImprint.MING_LING)) {
               int lvl = SpiritImprints.bumpMingLing(held, player);
               if (lvl >= 5) {
                  inc(cnt, "combo");
               }
            }

            if (SpiritImprints.has(held, SpiritImprint.LIE_BO)) {
               player.heal(1.0F * SpiritImprints.healBonus(held));
            }

            if (SpiritImprints.has(held, SpiritImprint.CAN_JIN) && SpiritImprints.lowHealth(player)) {
               CompoundTag st = SpiritImprints.state(held);
               if (now >= st.getLong("cd_canjin")) {
                  player.heal(2.0F);
                  st.putLong("cd_canjin", now + 200L);
               }
            }

            if (SpiritImprints.has(held, SpiritImprint.XIAN_HUA)) {
               player.giveExperiencePoints(1);
               SpiritImprints.addProudSoul(held, 4);
            }

            if (SpiritImprints.has(held, SpiritImprint.JIU_XIA)) {
               player.giveExperiencePoints(2);
               SpiritImprints.addProudSoul(held, Math.round(6.0F));
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void onPickup(EntityItemPickupEvent event) {
      Player player = event.getEntity();
      if (!player.level().isClientSide && ownedBlade(player) != null) {
         inc(counters(player), "pickup");
      }
   }

   @SubscribeEvent
   public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
      Player player = event.getEntity();
      if (!player.level().isClientSide) {
         inc(counters(player), "dim");
         ItemStack held = heldBlade(player);
         if (held != null && SpiritImprints.has(held, SpiritImprint.YAN_SHU)) {
            SpiritImprints.setBuff(player, "yan_shu", 1200);
         }

      }
   }

   @SubscribeEvent
   public static void onPlayerDrops(LivingDropsEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof Player player) {
         if (!player.level().isClientSide) {
            CompoundTag cnt = counters(player);
            if (ownedBlade(player) != null) {
               inc(cnt, "death");
            }

            ItemStack held = player.getMainHandItem();
            ItemStack kept = ItemStack.EMPTY;
            if (ItemCompat.isContractBlade(held) && SpiritPresence.hasMaidInside(held) && SpiritImprints.has(held, SpiritImprint.HONG_SHENG)) {
               Iterator<ItemEntity> it = event.getDrops().iterator();

               while(it.hasNext()) {
                  ItemEntity drop = (ItemEntity)it.next();
                  ItemStack s = drop.getItem();
                  if (ItemStack.isSameItemSameTags(s, held) && s.getCount() == held.getCount()) {
                     kept = s.copy();
                     it.remove();
                     break;
                  }
               }
            }

            if (!kept.isEmpty()) {
               player.getPersistentData().put("CTImbueKept", kept.save(new CompoundTag()));
            }

            if (SpiritImprints.has(held, SpiritImprint.CHAN_SUO)) {
               player.getPersistentData().putBoolean("CTImbueRespawn", true);
            }

         }
      }
   }

   @SubscribeEvent
   public static void onClone(PlayerEvent.Clone event) {
      CompoundTag old = event.getOriginal().getPersistentData();
      CompoundTag now = event.getEntity().getPersistentData();

      for(String key : new String[]{"CTImbueCnt", "CTImbueBuffs", "CTImbueKept", "CTImbueRespawn", "CTImbueLastHurt", "CTImbueLastHurtTime", "CTImbueHurtMobTime"}) {
         if (old.contains(key)) {
            now.put(key, old.get(key).copy());
         }
      }

   }

   @SubscribeEvent
   public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
      Player player = event.getEntity();
      if (!player.level().isClientSide) {
         CompoundTag pd = player.getPersistentData();
         if (pd.getBoolean("CTImbueRespawn")) {
            pd.remove("CTImbueRespawn");
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, true, false, false));
         }

      }
   }

   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      ItemStack stack = event.getItemStack();
      if (ItemCompat.isContractBlade(stack)) {
         List<SpiritImprint> list = SpiritImprints.list(stack);
         if (!list.isEmpty()) {
            StringBuilder names = new StringBuilder();

            for(SpiritImprint im : list) {
               if (names.length() > 0) {
                  names.append("、");
               }

               names.append(Component.translatable(im.nameKey()).getString());
            }

            event.getToolTip().add(Component.translatable("tooltip.contract_spirit.imprint.header").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(names.toString()).withStyle(ChatFormatting.GRAY)));
            if (SpiritImprints.isEntangled(stack)) {
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.imprint.entangled").withStyle(ChatFormatting.DARK_RED));
            }

            if (SpiritImprints.forgeTier(stack) > 0 || SpiritImprints.coreStable(stack)) {
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.forge.state", new Object[]{SpiritImprints.forgeTier(stack), SpiritImprints.coreStable(stack) ? 1 : 0}).withStyle(ChatFormatting.DARK_AQUA));
            }

         }
      }
   }
}
