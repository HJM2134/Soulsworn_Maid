package com.yourname.contractspirit.compat;

import com.yourname.contractspirit.capability.ContractWeaponProvider;
import com.yourname.contractspirit.capability.IContractWeapon;
import com.yourname.contractspirit.capability.SummonMode;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.EmotionTiers;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.NamingSystem;
import com.yourname.contractspirit.combat.SpiritBlades;
import com.yourname.contractspirit.combat.SpiritBlessingHandler;
import com.yourname.contractspirit.combat.SpiritForm;
import com.yourname.contractspirit.combat.SpiritTrials;
import com.yourname.contractspirit.combat.UnionHandler;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.loading.FMLEnvironment;

@EventBusSubscriber(
   modid = "contract_spirit",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class ContractTooltipHandler {
   private ContractTooltipHandler() {
   }

   public static boolean detailRequested() {
      return !FMLEnvironment.dist.isClient() ? false : Screen.hasShiftDown();
   }

   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent event) {
      ItemStack stack = event.getItemStack();
      if (ItemCompat.isContractBlade(stack)) {
         IContractWeapon cw = (IContractWeapon)ContractWeaponProvider.get(stack).resolve().orElse(null);
         if (cw != null) {
            boolean hasSpirit = cw.hasInjectedSpirit();
            boolean hasData = cw.getContractResonance() > 0 || !cw.getStoredMaidData().isEmpty() || cw.isRealMaidOut() || cw.getKillCount() > 0;
            if (hasSpirit || hasData || ItemCompat.isBladeTetraModular(stack)) {
               List<Component> tip = event.getToolTip();
               String polar = ExtremeBladeHandler.formOf(stack);
               int typeLine = -1;

               for(int i = 0; i < tip.size(); ++i) {
                  if (isSlashBladeTypeLine((Component)tip.get(i))) {
                     typeLine = i;
                     break;
                  }
               }

               if (typeLine >= 0) {
                  if (!polar.isEmpty()) {
                     tip.set(typeLine, Component.translatable("tooltip.contract_spirit.polar_" + polar).withStyle(ChatFormatting.LIGHT_PURPLE));
                  } else {
                     tip.remove(typeLine);
                  }
               } else if (!polar.isEmpty()) {
                  tip.add(Math.min(1, tip.size()), Component.translatable("tooltip.contract_spirit.polar_" + polar).withStyle(ChatFormatting.LIGHT_PURPLE));
               }

               String naming = NamingSystem.display(stack);
               if (!naming.isEmpty() && !tip.isEmpty()) {
                  tip.set(0, Component.literal(naming).withStyle(ChatFormatting.GOLD));
               }

               if (!detailRequested()) {
                  addCompactTip(event, cw, stack, tip, hasSpirit);
               } else {
                  addDetailTip(event, cw, stack, tip, hasSpirit);
               }
            }
         }
      }
   }

   private static boolean isSlashBladeTypeLine(Component c) {
      String s = c.getString();
      if (s.length() > 4) {
         return false;
      } else {
         return s.equals(Component.translatable("slashblade.sword_type.bewitched").getString()) || s.equals(Component.translatable("slashblade.sword_type.enchanted").getString()) || s.equals(Component.translatable("slashblade.sword_type.noname").getString());
      }
   }

   private static void addCompactTip(ItemTooltipEvent event, IContractWeapon cw, ItemStack stack, List<Component> tip, boolean hasSpirit) {
      if (!hasSpirit) {
         tip.add(Component.translatable("tooltip.contract_spirit.compact.no_spirit").withStyle(ChatFormatting.GRAY));
      } else {
         int spiritLv = cw.getSpiritLevel();
         int form = cw.getForm();
         String var10000 = form > 0 ? SpiritForm.key(form) : "none";
         Component formName = Component.translatable("tooltip.contract_spirit.form_short_" + var10000);
         tip.add(Component.translatable("tooltip.contract_spirit.compact.core", new Object[]{spiritLv, 5, cw.getContractResonance(), formName}).withStyle(ChatFormatting.AQUA));
         int domIdx = NamingSystem.dominant(stack);
         String domKey = EmotionDynamics.KEYS[domIdx];
         int domLv = Math.max(EmotionEnchantHandler.lvl(stack, domKey), EmotionDynamics.levelOf(EmotionDynamics.progress(stack, domIdx)));
         ChatFormatting domColor = EmotionEnchantHandler.colorOf(domKey);
         if (domColor == null) {
            domColor = ChatFormatting.LIGHT_PURPLE;
         }
         tip.add(Component.translatable("tooltip.contract_spirit.compact.dominant", new Object[]{Component.translatable("enchantment.contract_spirit." + domKey).withStyle(domColor), Component.literal(String.valueOf(domLv)).withStyle(ChatFormatting.WHITE)}).withStyle(domColor));

         for (String emo : EmotionEnchantHandler.ENCH) {
            int emoLv = EmotionEnchantHandler.lvl(stack, emo);
            if (emoLv > 0) {
               ChatFormatting emoColor = EmotionEnchantHandler.colorOf(emo);
               if (emoColor == null) {
                  emoColor = ChatFormatting.LIGHT_PURPLE;
               }
               tip.add(Component.translatable("tooltip.contract_spirit.emotion_line", new Object[]{Component.translatable("enchantment.contract_spirit." + emo).withStyle(emoColor), Component.translatable("enchantment.level." + emoLv).withStyle(ChatFormatting.WHITE)}).withStyle(emoColor));
            }
         }

         int nameTier = NamingSystem.tier(stack);
         if (nameTier > 0) {
            Object[] var10002 = new Object[]{NamingSystem.display(stack), null};
            String var10005 = NamingSystem.TIER_KEYS[nameTier];
            var10002[1] = Component.translatable("tooltip.contract_spirit.name_tier_" + var10005);
            tip.add(Component.translatable("tooltip.contract_spirit.compact.naming", var10002).withStyle(ChatFormatting.GOLD));
         }

         if (cw.getBoundMaidName() != null && !cw.getBoundMaidName().isEmpty()) {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.maid", new Object[]{cw.getBoundMaidName(), Component.translatable(cw.isRealMaidOut() ? "tooltip.contract_spirit.maid_out" : "tooltip.contract_spirit.maid_stored"), modeName(cw.getSummonMode())}).withStyle(ChatFormatting.GRAY));
         } else {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.no_maid").withStyle(ChatFormatting.GRAY));
         }

         if (UnionHandler.isActive(cw)) {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.union", new Object[]{(cw.getUnionTime() + 19) / 20}).withStyle(ChatFormatting.GOLD));
         }

         if (cw.getLiberationTicks() > 0) {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.liberation", new Object[]{Component.translatable("tooltip.contract_spirit.liberation.active", new Object[]{(cw.getLiberationTicks() + 19) / 20})}).withStyle(ChatFormatting.GOLD));
         } else if (cw.getLiberationCooldown() > 0) {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.liberation", new Object[]{Component.translatable("tooltip.contract_spirit.liberation.cooldown", new Object[]{(cw.getLiberationCooldown() + 19) / 20})}).withStyle(ChatFormatting.GOLD));
         }

         if (GluttonyHandler.isGluttony(stack)) {
            tip.add(Component.translatable("tooltip.contract_spirit.compact.gluttony", new Object[]{GluttonyHandler.satietyLevel(stack)}).withStyle(ChatFormatting.GOLD));
         }
      }

      tip.add(Component.translatable("tooltip.contract_spirit.compact.more").withStyle(ChatFormatting.DARK_GRAY));
   }

   private static void addDetailTip(ItemTooltipEvent event, IContractWeapon cw, ItemStack stack, List<Component> tip, boolean hasSpirit) {
      if (hasSpirit) {
         int spiritLv = cw.getSpiritLevel();
         int nameTier = NamingSystem.tier(stack);
         if (nameTier > 0) {
            Object[] var10002 = new Object[2];
            String var10005 = NamingSystem.TIER_KEYS[nameTier];
            var10002[0] = Component.translatable("tooltip.contract_spirit.name_tier_" + var10005);
            var10002[1] = NamingSystem.display(stack);
            tip.add(Component.translatable("tooltip.contract_spirit.detail.naming", var10002).withStyle(ChatFormatting.GOLD));
            ListTag former = stack.getTag() != null ? stack.getTag().getCompound("ContractTetra").getList("former_names", 8) : new ListTag();
            if (!former.isEmpty()) {
               tip.add(Component.translatable("tooltip.contract_spirit.detail.former", new Object[]{Component.literal(former.getString(former.size() - 1))}).withStyle(ChatFormatting.GRAY));
            }
         }

         tip.add(Component.translatable("tooltip.contract_spirit.spirit", new Object[]{spiritLv, 5}).withStyle(ChatFormatting.AQUA));
         tip.add(Component.translatable("tooltip.contract_spirit.spirit_title_" + spiritLv).withStyle(ChatFormatting.GOLD));
         tip.add(Component.translatable("tooltip.contract_spirit.spirit_haunt_" + spiritLv).withStyle(ChatFormatting.GRAY));
         tip.add(Component.translatable("tooltip.contract_spirit.trials", new Object[]{SpiritTrials.bitCount(cw.getTrialMask()), 6}).withStyle(ChatFormatting.LIGHT_PURPLE));
         if (spiritLv < 5) {
            int missing = SpiritTrials.missingForLevel(spiritLv, cw.getTrialMask());
            if (missing != 0) {
               tip.add(Component.translatable("tooltip.contract_spirit.next_trials", new Object[]{SpiritTrials.missingNames(missing)}).withStyle(ChatFormatting.DARK_AQUA));
            } else {
               tip.add(Component.translatable("tooltip.contract_spirit.next_blood").withStyle(ChatFormatting.DARK_AQUA));
            }
         } else {
            tip.add(Component.translatable("tooltip.contract_spirit.all_trials").withStyle(ChatFormatting.GOLD));
         }

         int form = cw.getForm();
         if (form > 0) {
            tip.add(Component.translatable("tooltip.contract_spirit.form", new Object[]{Component.translatable("tooltip.contract_spirit.form_" + SpiritForm.key(form))}).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (spiritLv >= 5) {
               tip.add(Component.translatable("tooltip.contract_spirit.form_final_" + SpiritForm.key(form)).withStyle(ChatFormatting.GOLD));
            }
         } else {
            tip.add(Component.translatable("tooltip.contract_spirit.form_none").withStyle(ChatFormatting.DARK_GRAY));
         }

         tip.add(Component.translatable("tooltip.contract_spirit.growth", new Object[]{cw.getExpBattle(), cw.getExpGuard(), cw.getExpSoul()}).withStyle(ChatFormatting.DARK_GRAY));
         EmotionEnchantHandler.appendTooltip(stack, tip);
         EmotionTiers.appendTooltip(stack, tip);
         GluttonyHandler.appendTooltip(stack, tip);
         String bladeTip = SpiritBlades.tooltipKey(stack);
         if (!bladeTip.isEmpty()) {
            tip.add(Component.translatable(bladeTip).withStyle(ChatFormatting.AQUA));
         }

         if (spiritLv == 2) {
            tip.add(Component.translatable("tooltip.contract_spirit.hint_manifest").withStyle(ChatFormatting.DARK_AQUA));
         }

         if (spiritLv >= 2 && spiritLv < 5) {
            tip.add(Component.translatable("tooltip.contract_spirit.rite_hint", new Object[]{spiritLv + 1}).withStyle(ChatFormatting.DARK_AQUA));
         }

         if (spiritLv >= 2) {
            tip.add(Component.translatable("tooltip.contract_spirit.spirit_bonus").withStyle(ChatFormatting.GRAY));
            if (SpiritBlessingHandler.hasBoundMaid(cw)) {
               tip.add(Component.translatable("tooltip.contract_spirit.spirit_maid_bonus").withStyle(ChatFormatting.GRAY));
            }
         }

         tip.add(Component.translatable("tooltip.contract_spirit.inscription", new Object[]{cw.getInscriptionLevel()}).withStyle(ChatFormatting.BLUE));
         tip.add(Component.translatable("tooltip.contract_spirit.resonance", new Object[]{cw.getContractResonance()}).withStyle(ChatFormatting.LIGHT_PURPLE));
         tip.add(Component.translatable("tooltip.contract_spirit.mode", new Object[]{modeName(cw.getSummonMode())}).withStyle(ChatFormatting.YELLOW));
         if (cw.getBoundMaidName() != null && !cw.getBoundMaidName().isEmpty()) {
            tip.add(Component.translatable("tooltip.contract_spirit.maid", new Object[]{cw.getBoundMaidName(), Component.translatable(cw.isRealMaidOut() ? "tooltip.contract_spirit.maid_out" : "tooltip.contract_spirit.maid_stored")}).withStyle(ChatFormatting.GRAY));
         }

         if (cw.getKillCount() > 0) {
            tip.add(Component.translatable("tooltip.contract_spirit.kills", new Object[]{cw.getKillCount()}).withStyle(ChatFormatting.DARK_GRAY));
         }

         Component libState;
         if (cw.getLiberationTicks() > 0) {
            libState = Component.translatable("tooltip.contract_spirit.liberation.active", new Object[]{(cw.getLiberationTicks() + 19) / 20});
         } else if (cw.getLiberationCooldown() > 0) {
            libState = Component.translatable("tooltip.contract_spirit.liberation.cooldown", new Object[]{(cw.getLiberationCooldown() + 19) / 20});
         } else {
            libState = Component.translatable("tooltip.contract_spirit.liberation.ready");
         }

         tip.add(Component.translatable("tooltip.contract_spirit.liberation", new Object[]{libState}).withStyle(ChatFormatting.GOLD));
         tip.add(Component.translatable("tooltip.contract_spirit.hint_v").withStyle(ChatFormatting.DARK_GRAY));
         tip.add(Component.translatable("tooltip.contract_spirit.hint_g").withStyle(ChatFormatting.DARK_GRAY));
         tip.add(Component.translatable("tooltip.contract_spirit.hint_bind").withStyle(ChatFormatting.DARK_GRAY));
         if (cw.getSpiritLevel() == 1) {
            tip.add(Component.translatable("tooltip.contract_spirit.hint_convert").withStyle(ChatFormatting.DARK_AQUA));
         }
      } else {
         tip.add(Component.translatable("tooltip.contract_spirit.no_spirit").withStyle(ChatFormatting.GRAY));
         tip.add(Component.translatable("tooltip.contract_spirit.hint_core").withStyle(ChatFormatting.DARK_AQUA));
         tip.add(Component.translatable("tooltip.contract_spirit.hint_ritual").withStyle(ChatFormatting.DARK_GRAY));
      }

   }

   private static Component modeName(SummonMode mode) {
      String var10000 = mode.name();
      String key = "mode.contract_spirit." + var10000.toLowerCase(Locale.ROOT);
      return Component.translatable(key);
   }
}
