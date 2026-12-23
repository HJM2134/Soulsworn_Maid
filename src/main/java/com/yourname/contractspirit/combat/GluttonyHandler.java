package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class GluttonyHandler {
   public static final String BLADE_KEY = "item.contract_spirit.gluttony_blade";
   private static final String TAG = "Gluttony";
   private static final String K_POINTS = "points";
   private static final String K_LAST_FED = "last_fed";
   private static final String K_LAST_DECAY = "last_decay";
   private static final String K_HUNGRY = "hungry";
   private static final String K_NEXT_EAT = "next_eat";
   private static final String K_WARN_AT = "warn_at";
   private static final String K_FEED_TICK = "feed_tick";
   private static final int[] THRESHOLDS = new int[]{20, 50, 90, 140, 200, 260, 330, 410, 500, 600};
   private static final int MAX_LEVEL;
   private static final int MAX_POINTS = 600;
   private static final int HUNGER_TICKS = 6000;
   private static final int DECAY_PERIOD = 1200;
   private static final int DECAY_AMOUNT = 3;
   private static final int EAT_PERIOD = 240;
   private static final int CONTAINER_RADIUS = 5;

   private GluttonyHandler() {
   }

   public static boolean isGluttony(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
         if (id != null && id.toString().equals("slashblade:slashblade")) {
            CompoundTag tag = stack.getTag();
            return tag == null ? false : "item.contract_spirit.gluttony_blade".equals(tag.getCompound("bladeState").getString("translationKey"));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int levelFor(int points) {
      int lvl = 0;

      for(int th : THRESHOLDS) {
         if (points >= th) {
            ++lvl;
         }
      }

      return lvl;
   }

   public static int satietyLevel(ItemStack stack) {
      return !isGluttony(stack) ? 0 : levelFor(points(stack));
   }

   private static int points(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.contains("Gluttony", 10) ? tag.getCompound("Gluttony").getInt("points") : 0;
   }

   private static CompoundTag state(ItemStack stack) {
      CompoundTag root = stack.getOrCreateTag();
      if (!root.contains("Gluttony", 10)) {
         root.put("Gluttony", new CompoundTag());
      }

      return root.getCompound("Gluttony");
   }

   private static FoodProperties foodProps(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.isEdible() ? stack.getItem().getFoodProperties() : null;
   }

   public static float outgoingMult(ItemStack stack) {
      if (isGluttony(stack) && SpiritPresence.hasMaidInside(stack)) {
         float mult = 1.0F + ((Double)ModConfigs.SATIETY_DAMAGE_PER_LEVEL.get()).floatValue() * (float)ModEnchantments.level(ModEnchantments.SATIETY, stack);
         if (ModEnchantments.level(ModEnchantments.HUNGER, stack) > 0) {
            mult *= (float)((double)1.0F - (Double)ModConfigs.GLUTTONY_HUNGER_PENALTY.get());
         }

         return mult;
      } else {
         return 1.0F;
      }
   }

   private static int feedGain(FoodProperties fp, ServerPlayer player) {
      return fp.getNutrition() >= 5 ? 3 + player.getRandom().nextInt(3) : 1 + player.getRandom().nextInt(2);
   }

   private static void syncEnchant(ItemStack stack) {
      if (isGluttony(stack) && SpiritPresence.hasMaidInside(stack)) {
         int wantSatiety = levelFor(points(stack));
         boolean wantHunger = state(stack).getBoolean("hungry");
         int curSatiety = ModEnchantments.level(ModEnchantments.SATIETY, stack);
         int curHunger = ModEnchantments.level(ModEnchantments.HUNGER, stack);
         if (curSatiety != wantSatiety || curHunger > 0 != wantHunger) {
            Map<Enchantment, Integer> map = new HashMap(EnchantmentHelper.getEnchantments(stack));
            if (wantSatiety > 0) {
               map.put((Enchantment)ModEnchantments.SATIETY.get(), wantSatiety);
            } else {
               map.remove(ModEnchantments.SATIETY.get());
            }

            if (wantHunger) {
               map.put((Enchantment)ModEnchantments.HUNGER.get(), 1);
            } else {
               map.remove(ModEnchantments.HUNGER.get());
            }

            EnchantmentHelper.setEnchantments(map, stack);
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
      handle(event, event.getItemStack());
   }

   @SubscribeEvent
   public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
      handle(event, event.getItemStack());
   }

   private static void handle(PlayerInteractEvent event, ItemStack clicked) {
      if (!event.getLevel().isClientSide()) {
         Player var3 = event.getEntity();
         if (var3 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var3;
            ItemStack var7 = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            ItemStack blade = null;
            ItemStack food = null;
            if (isGluttony(off) && foodProps(var7) != null) {
               blade = off;
               food = var7;
            } else if (isGluttony(var7) && foodProps(off) != null) {
               blade = var7;
               food = off;
            }

            if (blade != null) {
               event.setCanceled(true);
               feed(player, blade, food);
            }
         }
      }
   }

   public static boolean feed(ServerPlayer player, ItemStack blade, ItemStack foodStack) {
      if (blade != null && foodStack != null) {
         if (!SpiritPresence.hasMaidInside(blade)) {
            Msg.action(player, "message.contract_spirit.gluttony_need_maid");
            return false;
         } else {
            FoodProperties fp = foodProps(foodStack);
            if (fp == null) {
               return false;
            } else {
               CompoundTag t = state(blade);
               long now = player.level().getGameTime();
               if (t.getLong("feed_tick") == now) {
                  return false;
               } else {
                  t.putLong("feed_tick", now);
                  int gain = feedGain(fp, player);
                  int oldLvl = levelFor(t.getInt("points"));
                  int pts = Math.min(600, t.getInt("points") + gain);
                  t.putInt("points", pts);
                  t.putLong("last_fed", now);
                  t.putBoolean("hungry", false);
                  int newLvl = levelFor(pts);
                  syncEnchant(blade);
                  ItemStack eaten = foodStack.copy();
                  eaten.setCount(1);
                  foodStack.shrink(1);
                  Msg.important(player, "message.contract_spirit.gluttony_fed", eaten.getHoverName(), gain, newLvl);
                  if (newLvl > oldLvl) {
                     Msg.important(player, "message.contract_spirit.gluttony_level_up", newLvl, newLvl * 10);
                  }

                  Level var13 = player.level();
                  if (var13 instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)var13;
                     level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.0F + player.getRandom().nextFloat() * 0.2F);
                     level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 3, 0.3, 0.3, 0.3, 0.02);
                     level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + (double)1.0F, player.getZ(), 4, 0.35, 0.35, 0.35, 0.05);
                  }

                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   public static void tick(ServerPlayer player) {
      if (player.tickCount % 20 == 0) {
         Inventory inv = player.getInventory();

         for(int i = 0; i < inv.items.size(); ++i) {
            tickStack(player, (ItemStack)inv.items.get(i));
         }

         tickStack(player, player.getOffhandItem());
      }
   }

   private static void tickStack(ServerPlayer player, ItemStack stack) {
      if (isGluttony(stack) && SpiritPresence.hasMaidInside(stack)) {
         CompoundTag t = state(stack);
         long now = player.level().getGameTime();
         if (!t.contains("last_fed")) {
            t.putLong("last_fed", now);
            t.putLong("last_decay", now);
         }

         if (now - t.getLong("last_decay") >= 1200L) {
            t.putLong("last_decay", now);
            t.putInt("points", Math.max(0, t.getInt("points") - 3));
         }

         if (!t.getBoolean("hungry") && (t.contains("points") && t.getInt("points") <= 0 || now - t.getLong("last_fed") >= 6000L)) {
            t.putBoolean("hungry", true);
            Msg.important(player, "message.contract_spirit.gluttony_hungry");
         }

         if (t.getBoolean("hungry") && now >= t.getLong("next_eat")) {
            t.putLong("next_eat", now + 240L);
            if (!eatOne(player, t) && now >= t.getLong("warn_at")) {
               t.putLong("warn_at", now + 600L);
               Msg.action(player, "message.contract_spirit.gluttony_no_food");
            }
         }

         syncEnchant(stack);
      }
   }

   private static boolean eatOne(ServerPlayer player, CompoundTag t) {
      Inventory inv = player.getInventory();

      for(int i = 0; i < inv.items.size(); ++i) {
         ItemStack st = (ItemStack)inv.items.get(i);
         FoodProperties fp = foodProps(st);
         if (fp != null) {
            ItemStack eaten = st.copy();
            eaten.setCount(1);
            st.shrink(1);
            gain(t, fp, eaten, player);
            return true;
         }
      }

      for(int i = 0; i < inv.offhand.size(); ++i) {
         ItemStack st = (ItemStack)inv.offhand.get(i);
         FoodProperties fp = foodProps(st);
         if (fp != null) {
            ItemStack eaten = st.copy();
            eaten.setCount(1);
            st.shrink(1);
            gain(t, fp, eaten, player);
            return true;
         }
      }

      BlockPos origin = player.blockPosition();

      for(int dx = -5; dx <= 5; ++dx) {
         for(int dy = -3; dy <= 3; ++dy) {
            for(int dz = -5; dz <= 5; ++dz) {
               BlockPos pos = origin.offset(dx, dy, dz);
               BlockEntity be = player.level().getBlockEntity(pos);
               if (be != null) {
                  IItemHandler handler = (IItemHandler)be.getCapability(ForgeCapabilities.ITEM_HANDLER, (Direction)null).orElse(null);
                  if (handler != null) {
                     for(int i = 0; i < handler.getSlots(); ++i) {
                        ItemStack st = handler.getStackInSlot(i);
                        FoodProperties fp = foodProps(st);
                        if (fp != null) {
                           ItemStack pulled = handler.extractItem(i, 1, false);
                           if (!pulled.isEmpty()) {
                              gain(t, fp, pulled, player);
                              return true;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private static void gain(CompoundTag t, FoodProperties fp, ItemStack eaten, ServerPlayer player) {
      int gain = 1 + player.getRandom().nextInt(2);
      t.putInt("points", Math.min(600, t.getInt("points") + gain));
      Msg.action(player, "message.contract_spirit.gluttony_auto_eat", eaten.getHoverName(), gain);
      Level var6 = player.level();
      if (var6 instanceof ServerLevel level) {
         level.playSound((Player)null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.5F, 0.8F + player.getRandom().nextFloat() * 0.2F);
         level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + (double)1.0F, player.getZ(), 4, 0.3, 0.3, 0.3, 0.02);
      }

   }

   public static void appendTooltip(ItemStack stack, List<Component> tip) {
      if (isGluttony(stack)) {
         if (!SpiritPresence.hasMaidInside(stack)) {
            tip.add(Component.translatable("tooltip.contract_spirit.gluttony_no_maid").withStyle(ChatFormatting.DARK_GRAY));
         } else {
            CompoundTag tag = stack.getTag();
            int pts = 0;
            boolean hungry = false;
            if (tag != null && tag.contains("Gluttony", 10)) {
               CompoundTag t = tag.getCompound("Gluttony");
               pts = t.getInt("points");
               hungry = t.getBoolean("hungry");
            }

            int lvl = levelFor(pts);
            tip.add(Component.translatable("tooltip.contract_spirit.gluttony_status", new Object[]{lvl, lvl * 10}).withStyle(ChatFormatting.GREEN));
            if (lvl < MAX_LEVEL) {
               int need = THRESHOLDS[lvl] - pts;
               tip.add(Component.translatable("tooltip.contract_spirit.gluttony_next", new Object[]{need}).withStyle(ChatFormatting.DARK_GRAY));
            }

            if (hungry) {
               tip.add(Component.translatable("tooltip.contract_spirit.gluttony_hunger").withStyle(ChatFormatting.RED));
            }

            tip.add(Component.translatable("tooltip.contract_spirit.gluttony_hint").withStyle(ChatFormatting.GRAY));
         }
      }
   }

   static {
      MAX_LEVEL = THRESHOLDS.length;
   }
}
