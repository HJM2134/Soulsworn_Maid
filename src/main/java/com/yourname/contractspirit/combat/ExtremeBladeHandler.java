package com.yourname.contractspirit.combat;

import com.yourname.contractspirit.ModConfigs;
import com.yourname.contractspirit.combat.boss.HatredBossManager;
import com.yourname.contractspirit.compat.ContractTooltipHandler;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.enchantment.ModEnchantments;
import com.yourname.contractspirit.util.Msg;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE
)
public final class ExtremeBladeHandler {
   public static final String K_YEAR = "item.contract_spirit.extreme_yearning";
   public static final String K_LOVE = "item.contract_spirit.extreme_love";
   public static final String K_OBS = "item.contract_spirit.extreme_obsession";
   public static final String K_LOY = "item.contract_spirit.extreme_loyalty";
   public static final String K_JOY = "item.contract_spirit.extreme_joy";
   public static final String K_FEAR = "item.contract_spirit.extreme_fear";
   public static final String K_DREAD = "item.contract_spirit.extreme_dread";
   public static final String K_SLAIN = "item.contract_spirit.hatred_slain";
   public static final String K_SUP = "item.contract_spirit.supreme_blade";
   public static final String FORM_KEY = "ExtremeForm";
   public static final String SAC_KEY = "SacDeaths";
   public static final String KEEP_KEY = "cti_kept_items";
   public static final String NO_SPIRIT_KEY = "cti_no_spirit";
   public static final String BOSS_TAG = "cti_hatred_boss";
   public static final int SUP_GUARD_COST_PER_DAMAGE = 15;

   private ExtremeBladeHandler() {
   }

   public static String keyOf(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.getTag() != null) {
         CompoundTag root = stack.getTag();
         String polarKey = root.getString("CTFormName");
         return !formOf(stack).isEmpty() && !polarKey.isEmpty() ? polarKey : root.getCompound("bladeState").getString("translationKey");
      } else {
         return "";
      }
   }

   public static String formOf(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getTag() != null ? stack.getTag().getString("ExtremeForm") : "";
   }

   private static boolean isNight(Player player) {
      long t = player.level().getDayTime() % 24000L;
      return t >= 13000L && t < 23000L;
   }

   @SubscribeEvent
   public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player var2 = event.player;
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            if (!player.level().isClientSide()) {
               long g = player.level().getGameTime();
               if (g % 20L == 0L) {
                  returnKeptAndRescue(player);
                  trySacrifice(player);
                  ItemStack main = player.getMainHandItem();
                  if ("item.contract_spirit.hatred_slain".equals(keyOf(main))) {
                     applySlainDebuff(player);
                  }
               }

               if (g % 10L == 0L) {
                  ItemStack held = player.getMainHandItem();
                  String form = formOf(held);
                  if (form.isEmpty() && !held.isEmpty() && EmotionDynamics.isBlade(held)) {
                     form = tryTransform(player, held);
                  }

                  if (!form.isEmpty()) {
                     applyHeldEffects(player, held, form, g);
                  }
               }

            }
         }
      }
   }

   public static String normalTarget(ItemStack stack) {
      if (stack == null || stack.isEmpty() || !formOf(stack).isEmpty() || !EmotionDynamics.isBlade(stack)) {
         return "";
      }

      int y = EmotionEnchantHandler.lvl(stack, "yearning");
      int l = EmotionEnchantHandler.lvl(stack, "love");
      int o = EmotionEnchantHandler.lvl(stack, "obsession");
      int lo = EmotionEnchantHandler.lvl(stack, "loyalty");
      int h = EmotionEnchantHandler.lvl(stack, "hatred");
      int f = EmotionEnchantHandler.lvl(stack, "fear");
      int j = EmotionEnchantHandler.lvl(stack, "joy");
      if (l >= 5 && y >= 5 && lo >= 5 && o < 5 && h < 5 && f < 5) {
         return "";
      } else if (h >= 5) {
         return "";
      } else if (lo >= 5) {
         return "loyalty";
      } else if (l >= 5 && f < 5) {
         return "love";
      } else if (y >= 5 && o < 5) {
         return "yearning";
      } else if (o >= 5 && lo < 5) {
         return "obsession";
      } else if (f >= 5) {
         return l < 3 && lo < 3 ? "dread" : "fear";
      } else {
         return j >= 5 && h < 4 && f < 4 ? "joy" : "";
      }
   }

   private static void applyNormalForm(ServerPlayer player, ItemStack stack, String form) {
      switch (form) {
         case "loyalty":
            transform(player, stack, "loyalty", "item.contract_spirit.extreme_loyalty", 2.0F, 50, 16766044);
            break;
         case "love":
            transform(player, stack, "love", "item.contract_spirit.extreme_love", 2.0F, 50, 16735370);
            break;
         case "yearning":
            transform(player, stack, "yearning", "item.contract_spirit.extreme_yearning", 2.0F, 50, 5224134);
            break;
         case "obsession":
            transform(player, stack, "obsession", "item.contract_spirit.extreme_obsession", 2.5F, 50, 8077284);
            break;
         case "dread":
            transform(player, stack, "dread", "item.contract_spirit.extreme_dread", 1.0F, 50, 7240587);
            break;
         case "fear":
            transform(player, stack, "fear", "item.contract_spirit.extreme_fear", 2.0F, 50, 12572650);
            break;
         case "joy":
            transform(player, stack, "joy", "item.contract_spirit.extreme_joy", 2.0F, 50, 16769126);
      }

   }

   public static String polarByNaming(ServerPlayer player, ItemStack stack) {
      String form = normalTarget(stack);
      if (form.isEmpty()) {
         return "";
      } else {
         applyNormalForm(player, stack, form);
         return form;
      }
   }

   private static String tryTransform(ServerPlayer player, ItemStack stack) {
      int l = EmotionEnchantHandler.lvl(stack, "love");
      int lo = EmotionEnchantHandler.lvl(stack, "loyalty");
      int h = EmotionEnchantHandler.lvl(stack, "hatred");
      int f = EmotionEnchantHandler.lvl(stack, "fear");
      int o = EmotionEnchantHandler.lvl(stack, "obsession");
      return h >= 5 && l < 5 && lo < 5 ? HatredBossManager.polarizeHatred(player, stack, f, o) : "";
   }

   private static void transform(ServerPlayer player, ItemStack stack, String form, String key, float atk, int dur, int color) {
      CompoundTag root = stack.getOrCreateTag();
      applyPolarState(stack, key, atk, dur, color);
      String prevForm = formOf(stack);
      root.putString("ExtremeForm", form);
      if (ArtSystem.onPolarize(stack, prevForm, form)) {
         Msg.important(player, "message.contract_spirit.arts_inherited");
      }

      SoulAppearance.refresh(stack);
      Msg.important(player, "message.contract_spirit.extreme_" + form);
      StoryJournal.advance(stack, "divided");
      StoryJournal.advance(stack, "polarized");
      StoryDirector.play(player, stack, "polar_" + form);
      ServerLevel level = player.serverLevel();
      level.playSound((Player)null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
      AppearanceFx.polarize(player, stack, form);
   }

   public static void applyPolarState(ItemStack stack, String key, float attack, int durability, int color) {
      CompoundTag root = stack.getOrCreateTag();
      root.putString("CTFormName", key);
      root.putInt("CTFormColor", color);
      if (root.contains("bladeState", 10)) {
         CompoundTag blade = root.getCompound("bladeState");
         blade.putFloat("baseAttackModifier", blade.getFloat("baseAttackModifier") + attack);
         blade.putInt("maxDamage", Math.max(blade.getInt("maxDamage"), 100) + durability);
         blade.putInt("SummonedSwordColor", color);
      }
   }

   private static void applyHeldEffects(ServerPlayer player, ItemStack held, String form, long g) {
      switch (form) {
         case "yearning":
            if (isNight(player)) {
               player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 80, 0, false, false));
               if (g % 100L == 0L && player.getHealth() < player.getMaxHealth()) {
                  player.heal(0.5F);
               }
            }
            break;
         case "love":
            if (g % 40L == 0L && player.getHealth() < player.getMaxHealth()) {
               player.heal(0.5F);
            }

            if (g % 200L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 0, false, false));
            }
            break;
         case "obsession":
            if (g % 20L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, false, false));
            }
            break;
         case "loyalty":
            if (g % 20L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));
            }
            break;
         case "joy":
            if (g % 20L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.LUCK, 60, 0, false, false));
            }
            break;
         case "fear":
            if (g % 20L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));
            }
         case "dread":
         default:
            break;
         case "supreme":
            if (g % 20L == 0L) {
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 1, false, false));
               player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, false));
            }
      }

   }

   private static void applySlainDebuff(ServerPlayer player) {
      player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false));
      player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, false, false));
   }

   public static int supremeGuardCost(float amount) {
      return Math.max(1, (int)Math.ceil((double)(amount * 15.0F)));
   }

   private static ItemStack findSupreme(ServerPlayer player) {
      for(ItemStack s : player.getInventory().items) {
         if ("item.contract_spirit.supreme_blade".equals(keyOf(s))) {
            return s;
         }
      }

      if ("item.contract_spirit.supreme_blade".equals(keyOf(player.getOffhandItem()))) {
         return player.getOffhandItem();
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onLivingAttack(LivingAttackEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            ItemStack sup = findSupreme(player);
            if (sup != null) {
               CompoundTag tag = sup.getOrCreateTag();
               CompoundTag bs = tag.contains("bladeState", 10) ? tag.getCompound("bladeState") : null;
               int ps = bs == null ? 0 : bs.getInt("proudSoul");
               int cost = supremeGuardCost(event.getAmount());
               if (ps < cost) {
                  if (player.tickCount % 20 == 0) {
                     Msg.action(player, "message.contract_spirit.supreme_no_soul", cost);
                  }

               } else {
                  bs.putInt("proudSoul", ps - cost);
                  if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                     ServerLevel level = player.serverLevel();
                     BlockPos pos = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
                     player.teleportTo(level, (double)pos.getX() + (double)0.5F, (double)pos.getY() + (double)1.0F, (double)pos.getZ() + (double)0.5F, player.getYRot(), player.getXRot());
                     Msg.important(player, "message.contract_spirit.supreme_void_return");
                  } else {
                     Msg.action(player, "message.contract_spirit.supreme_guard", cost);
                  }

                  event.setCanceled(true);
                  Level var11 = player.level();
                  if (var11 instanceof ServerLevel) {
                     ServerLevel sl = (ServerLevel)var11;
                     sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + (double)1.0F, player.getZ(), 12, (double)0.5F, 0.7, (double)0.5F, 0.05);
                  }

               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         LivingEntity var3 = event.getEntity();
         if (var3 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var3;
            String form = formOf(player.getMainHandItem());
            if ("obsession".equals(form)) {
               event.setAmount(event.getAmount() * 1.1F);
            } else {
               if ("fear".equals(form)) {
                  Entity var5 = event.getSource().getEntity();
                  if (var5 instanceof LivingEntity) {
                     LivingEntity attacker = (LivingEntity)var5;
                     if (attacker.getMaxHealth() >= 20.0F) {
                        event.setAmount(event.getAmount() * 0.9F);
                        return;
                     }
                  }
               }

               if ("dread".equals(form)) {
                  float roll = 0.75F + player.getRandom().nextFloat() * 0.5F;
                  event.setAmount(event.getAmount() * roll);
               }
            }
         } else {
            Entity var7 = event.getSource().getEntity();
            if (var7 instanceof ServerPlayer) {
               ServerPlayer attacker = (ServerPlayer)var7;
               if ("dread".equals(formOf(attacker.getMainHandItem()))) {
                  float roll = 0.75F + attacker.getRandom().nextFloat() * 0.5F;
                  event.setAmount(event.getAmount() * roll);
               }
            }
         }

      }
   }

   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent event) {
      if (!ContractTooltipHandler.detailRequested()) {
         if (!ItemCompat.isContractBlade(event.getItemStack())) {
            String polar = formOf(event.getItemStack());
            if (!polar.isEmpty()) {
               event.getToolTip().add(Component.translatable("tooltip.contract_spirit.compact.polar", new Object[]{Component.translatable("tooltip.contract_spirit.polar_" + polar)}).withStyle(ChatFormatting.LIGHT_PURPLE));
            }

         }
      } else {
         EmotionStates.appendTooltip(event.getItemStack(), event.getToolTip());
         ArtSystem.appendTooltip(event.getItemStack(), event.getToolTip());
         String var10000;
         switch (keyOf(event.getItemStack())) {
            case "item.contract_spirit.extreme_yearning" -> var10000 = "tooltip.contract_spirit.extreme_yearning";
            case "item.contract_spirit.extreme_love" -> var10000 = "tooltip.contract_spirit.extreme_love";
            case "item.contract_spirit.extreme_obsession" -> var10000 = "tooltip.contract_spirit.extreme_obsession";
            case "item.contract_spirit.extreme_loyalty" -> var10000 = "tooltip.contract_spirit.extreme_loyalty";
            case "item.contract_spirit.extreme_joy" -> var10000 = "tooltip.contract_spirit.extreme_joy";
            case "item.contract_spirit.extreme_fear" -> var10000 = "tooltip.contract_spirit.extreme_fear";
            case "item.contract_spirit.extreme_dread" -> var10000 = "tooltip.contract_spirit.extreme_dread";
            case "item.contract_spirit.extreme_hatred" -> var10000 = "tooltip.contract_spirit.extreme_hatred";
            case "item.contract_spirit.hatred_slain" -> var10000 = "tooltip.contract_spirit.hatred_slain";
            case "item.contract_spirit.supreme_blade" -> var10000 = "tooltip.contract_spirit.supreme_blade";
            default -> var10000 = null;
         }

         String tip = var10000;
         if (tip != null) {
            event.getToolTip().add(Component.translatable(tip).withStyle(ChatFormatting.GRAY));
         }

         if (event.getItemStack().getTag() != null && event.getItemStack().getTag().contains("story_progress", 9)) {
            event.getToolTip().add(Component.translatable("tooltip.contract_spirit.story_progress", new Object[]{StoryJournal.progressLine(event.getItemStack())}).withStyle(ChatFormatting.DARK_GRAY));
         }

      }
   }

   private static boolean isKeepKey(String key) {
      return "item.contract_spirit.extreme_loyalty".equals(key) || "item.contract_spirit.supreme_blade".equals(key);
   }

   private static boolean hasKey(ServerPlayer player, String key) {
      for(ItemStack s : player.getInventory().items) {
         if (key.equals(keyOf(s))) {
            return true;
         }
      }

      return key.equals(keyOf(player.getOffhandItem()));
   }

   private static void returnKeptAndRescue(ServerPlayer player) {
      CompoundTag pd = player.getPersistentData();
      if (pd.contains("cti_kept_items", 9) && !player.isDeadOrDying()) {
         ListTag list = pd.getList("cti_kept_items", 10);

         for(int i = 0; i < list.size(); ++i) {
            ItemStack s = ItemStack.of(list.getCompound(i));
            if (!s.isEmpty()) {
               player.getInventory().placeItemBackInInventory(s);
            }
         }

         pd.remove("cti_kept_items");
         Msg.important(player, "message.contract_spirit.keep_return");
      }

      ServerLevel level = player.serverLevel();

      for(ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate((double)48.0F))) {
         String k = keyOf(e.getItem());
         if (isKeepKey(k)) {
            boolean danger = e.isInLava() || e.isOnFire() || e.getY() < (double)level.getMinBuildHeight() - (double)2.0F;
            if (danger) {
               ItemStack give = e.getItem().copy();
               e.discard();
               player.getInventory().placeItemBackInInventory(give);
               Msg.important(player, "message.contract_spirit.keep_return");
               level.playSound((Player)null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.0F);
            }
         }
      }

   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)var2;
            onPlayerDeath(player);
         } else {
            var2 = event.getEntity();
            if (var2 instanceof WitherBoss) {
               WitherBoss wither = (WitherBoss)var2;
               if (wither.getTags().contains("cti_hatred_boss")) {
                  onBossSlain(wither);
               }
            }

         }
      }
   }

   private static void onPlayerDeath(ServerPlayer player) {
      ItemStack sac = findSacrificeBlade(player);
      if (!sac.isEmpty()) {
         CompoundTag root = sac.getOrCreateTag();
         int d = Math.min(3, root.getInt("SacDeaths") + 1);
         root.putInt("SacDeaths", d);
         Msg.important(player, "message.contract_spirit.sac_death_" + d);
         StoryDirector.play(player, sac, "sacrifice_grief");
      }

      ListTag kept = new ListTag();
      NonNullList<ItemStack> items = player.getInventory().items;

      for(int i = 0; i < items.size(); ++i) {
         ItemStack s = (ItemStack)items.get(i);
         if (isKeepKey(keyOf(s))) {
            kept.add(s.copy().save(new CompoundTag()));
            items.set(i, ItemStack.EMPTY);
         }
      }

      ItemStack off = player.getOffhandItem();
      if (isKeepKey(keyOf(off))) {
         kept.add(off.copy().save(new CompoundTag()));
         player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
      }

      if (!kept.isEmpty()) {
         player.getPersistentData().put("cti_kept_items", kept);
      }

   }

   private static ItemStack findSacrificeBlade(ServerPlayer player) {
      for(ItemStack s : player.getInventory().items) {
         if (isSacrificeBlade(s)) {
            return s;
         }
      }

      if (isSacrificeBlade(player.getOffhandItem())) {
         return player.getOffhandItem();
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static boolean isSacrificeBlade(ItemStack s) {
      if (s != null && !s.isEmpty() && EmotionDynamics.isBlade(s)) {
         if (!formOf(s).isEmpty()) {
            return false;
         } else {
            CompoundTag tag = s.getTag();
            if (tag == null) {
               return false;
            } else if (tag.getCompound("ContractTetra").getInt("spirit") < 1) {
               return false;
            } else if (EmotionEnchantHandler.lvl(s, "obsession") < 5 && EmotionEnchantHandler.lvl(s, "hatred") < 5 && EmotionEnchantHandler.lvl(s, "fear") < 5) {
               return EmotionEnchantHandler.lvl(s, "love") >= 5 && EmotionEnchantHandler.lvl(s, "yearning") >= 5 && EmotionEnchantHandler.lvl(s, "loyalty") >= 5;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static void trySacrifice(ServerPlayer player) {
      if (!player.isDeadOrDying()) {
         ItemStack sac = findSacrificeBlade(player);
         if (!sac.isEmpty()) {
            CompoundTag root = sac.getOrCreateTag();
            if (root.getInt("SacDeaths") >= 3) {
               if (!(player.getHealth() > 1.0F)) {
                  boolean fire = player.isInLava() || player.isOnFire() || player.level().getBlockState(player.blockPosition()).is(Blocks.FIRE) || player.level().getBlockState(player.blockPosition()).is(Blocks.SOUL_FIRE) || player.level().getBlockState(player.blockPosition()).is(Blocks.LAVA);
                  if (fire) {
                     completeSacrifice(player, sac);
                  }
               }
            }
         }
      }
   }

   private static void completeSacrifice(ServerPlayer player, ItemStack sac) {
      CompoundTag root = sac.getOrCreateTag();
      CompoundTag bs = root.getCompound("bladeState").copy();
      bs.putString("translationKey", "item.contract_spirit.supreme_blade");
      bs.putFloat("baseAttackModifier", ((Double)ModConfigs.SUPREME_ATTACK.get()).floatValue());
      bs.putInt("maxDamage", 500);
      bs.putString("ModelName", "contract_spirit:model/named/supreme.obj");
      bs.putString("TextureName", "contract_spirit:model/named/supreme.png");
      bs.putInt("SummonedSwordColor", 16770304);
      root.put("bladeState", bs);
      root.putString("ExtremeForm", "supreme");
      root.remove("CTFormName");
      root.remove("CTFormColor");
      ArtSystem.onPolarize(sac, "", "supreme");
      SpiritForm.preserveOnRoot(sac);
      root.remove("ContractTetra");
      root.remove("SacDeaths");
      root.remove("CTEmo");
      root.remove("CTEmoPinned");
      root.remove("CTEmoAcc");
      EmotionDynamics.clearEmotionEnchantments(sac);
      SoulAppearance.refresh(sac);
      Msg.important(player, "message.contract_spirit.sac_complete");
      StoryJournal.advance(sac, "supreme");
      StoryDirector.play(player, sac, "supreme");
      ServerLevel level = player.serverLevel();
      level.playSound((Player)null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.MASTER, 1.0F, 1.0F);
      level.playSound((Player)null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.MASTER, 1.0F, 1.3F);
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + (double)1.0F, player.getZ(), 80, (double)1.0F, 1.2, (double)1.0F, 0.6);
      level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + (double)1.0F, player.getZ(), 60, (double)1.0F, 1.2, (double)1.0F, 0.2);
   }

   private static void triggerHatredBoss(ServerPlayer player, ItemStack stack) {
      HatredBossManager.tryStartRitual(player, stack);
   }

   private static void onBossSlain(WitherBoss wither) {
      CompoundTag pd = wither.getPersistentData();
      UUID ownerId = pd.contains("cti_hatred_owner") ? pd.getUUID("cti_hatred_owner") : null;
      MinecraftServer server = wither.level().getServer();
      ServerPlayer owner = server != null && ownerId != null ? server.getPlayerList().getPlayer(ownerId) : null;
      ItemStack sword = makeSlainSword(pd.getCompound("cti_hatred_blade").copy());
      if (owner != null) {
         owner.getPersistentData().putBoolean("cti_hatred_slain", true);
         StoryJournal.advance(sword, "branch");
         StoryDirector.play(owner, sword, "hatred_end");
         owner.getInventory().placeItemBackInInventory(sword);
         Msg.important(owner, "message.contract_spirit.hatred_boss_slain");
      } else {
         Level var7 = wither.level();
         if (var7 instanceof ServerLevel) {
            ServerLevel sl = (ServerLevel)var7;
            sl.addFreshEntity(new ItemEntity(sl, wither.getX(), wither.getY() + (double)0.5F, wither.getZ(), sword));
         }
      }

      Level var9 = wither.level();
      if (var9 instanceof ServerLevel sl) {
         sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wither.getX(), wither.getY() + (double)1.0F, wither.getZ(), 60, 1.2, 1.2, 1.2, 0.1);
         sl.sendParticles(ParticleTypes.LARGE_SMOKE, wither.getX(), wither.getY() + (double)1.0F, wither.getZ(), 40, 1.2, 1.2, 1.2, 0.05);
         sl.playSound((Player)null, wither.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 1.0F, 0.7F);
      }

   }

   public static ItemStack makeSlainSword(CompoundTag input) {
      CompoundTag root = input.copy();
      CompoundTag bs = root.getCompound("bladeState").copy();
      bs.putString("translationKey", "item.contract_spirit.hatred_slain");
      bs.putFloat("baseAttackModifier", ((Double)ModConfigs.SLAIN_ATTACK.get()).floatValue());
      bs.putInt("maxDamage", 250);
      bs.putString("ModelName", "contract_spirit:model/named/hatred_slain.obj");
      bs.putString("TextureName", "contract_spirit:model/named/hatred_slain.png");
      bs.putInt("SummonedSwordColor", 9109504);
      root.put("bladeState", bs);
      root.putString("ExtremeForm", "slain");
      root.remove("CTFormName");
      root.remove("CTFormColor");
      ItemStack sword = ItemStack.of(root);
      ArtSystem.onPolarize(sword, "", "slain");
      SpiritForm.preserveOnRoot(sword);
      EmotionDynamics.clearEmotionEnchantments(sword);
      sword.enchant(Enchantments.SHARPNESS, 15);
      sword.enchant(Enchantments.SMITE, 12);
      sword.enchant(Enchantments.UNBREAKING, 10);
      sword.enchant(Enchantments.FIRE_ASPECT, 4);
      sword.enchant(Enchantments.MOB_LOOTING, 5);
      CompoundTag sr = sword.getOrCreateTag();
      sr.remove("ContractTetra");
      sr.remove("CTEmo");
      sr.remove("CTEmoPinned");
      sr.remove("SacDeaths");
      SoulAppearance.refresh(sword);
      return sword;
   }
}
