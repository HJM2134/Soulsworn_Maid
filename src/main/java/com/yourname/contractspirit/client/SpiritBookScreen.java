package com.yourname.contractspirit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yourname.contractspirit.block.SpiritBookMemories;
import com.yourname.contractspirit.block.SpiritBookMenu;
import com.yourname.contractspirit.combat.EmotionDynamics;
import com.yourname.contractspirit.combat.EmotionEnchantHandler;
import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.MadBladeHandler;
import com.yourname.contractspirit.combat.NamingSystem;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.combat.imbue.SpiritImprint;
import com.yourname.contractspirit.combat.imbue.SpiritImprints;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.network.PacketForgeAction;
import com.yourname.contractspirit.tetra.registration.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * 契灵书 / 栖灵书台 的粉色双页书界面。全部在 420×364 的逻辑画布上绘制，再按窗口大小等比缩放。
 */
public class SpiritBookScreen extends Screen implements net.minecraft.client.gui.screens.inventory.MenuAccess<SpiritBookMenu> {
   private static final float TW = 420F;
   private static final float TH = 364F;

   private static final int INK = 0xFF4A1A32;
   private static final int INK2 = 0xFF8A4A68;
   private static final int INK3 = 0xFFB9849A;
   private static final int ROSE = 0xFFC4547E;
   private static final int ROSE_D = 0xFF8E2B58;
   private static final int GOLD = 0xFFD9913A;
   private static final int GOLD_D = 0xFFB27A34;
   private static final int PAGE = 0xFFFDE7F1;
   private static final int CARD = 0xFFFFF4F8;
   private static final int CARD_B = 0xFFEFA4C0;
   private static final int COVER = 0xFFB84775;
   private static final int COVER_D = 0xFF6E2444;
   private static final int SLOT_D = 0xFF3A1326;
   private static final int BAR_EMPTY = 0xFFF0C6D8;

   private static final String[] TAB_KEYS = {"forge", "imprint", "naming", "memory", "guide", "chronicle"};
   private static final String[] TAB_LABELS = {"魂锻", "灵印", "命名", "记忆点", "图鉴", "回忆册"};

   private static final String[] EN_SELF = {"yearning", "love", "obsession", "loyalty", "hatred", "fear", "joy"};
   /** 七情两列排布：col0 = 爱/恨/惧/忠，col1 = 思/执/喜。 */
   private static final int[][] EMOTION_ROWS = {
      {1, 4}, {5, 3}, {0, 2}, {6}
   };
   private static final String ROMAN[] = {"0", "I", "II", "III", "IV", "V"};

   private final SpiritBookMenu menu;
   private int tab = 1;
   private float scale = 1.0F;
   private float ox = 0.0F;
   private float oy = 0.0F;
   private int[] tabX = new int[0];
   private int[] tabW = new int[0];
   private int[] tabRects = new int[0];

   public SpiritBookScreen(SpiritBookMenu menu, Inventory inv, Component title) {
      super(title);
      this.menu = menu;
   }

   @Override
   public SpiritBookMenu getMenu() {
      return this.menu;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void onClose() {
      if (this.minecraft != null && this.minecraft.player != null) {
         this.minecraft.player.closeContainer();
      }
   }

   // ================= 绘制 =================

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Player player = this.minecraft == null ? null : this.minecraft.player;
      if (player == null) {
         return;
      }
      this.scale = Math.min(this.width / TW, this.height / TH);
      this.ox = (this.width - TW * this.scale) / 2.0F;
      this.oy = (this.height - TH * this.scale) / 2.0F;
      int lx = (int)Math.floor((mouseX - this.ox) / this.scale);
      int ly = (int)Math.floor((mouseY - this.oy) / this.scale);
      ItemStack blade = this.bladeOf(player);
      PoseStack pose = g.pose();
      pose.pushPose();
      pose.translate(this.ox, this.oy, 0.0F);
      pose.scale(this.scale, this.scale, 1.0F);
      this.drawTabs(g, lx, ly);
      this.drawBook(g);
      if (this.tab == 0 || this.tab == 1 || this.tab == 2) {
         this.drawLeftPage(g, blade);
      }
      switch (this.tab) {
         case 0: this.drawForgePage(g, blade, lx, ly); break;
         case 1: this.drawImprintPage(g, blade, lx, ly); break;
         case 2: this.drawNamingPage(g, blade, lx, ly); break;
         case 3: this.drawMemoryPages(g, lx, ly); break;
         case 4: this.drawNotePages(g, "图鉴 · 尚待续篇", "魂材与物品的说明，会在这里慢慢补齐。"); break;
         case 5: this.drawNotePages(g, "回忆册 · 尚待续篇", "与刀灵走过的路，会在这里写成一本小小的册子。"); break;
         default:
      }
      pose.popPose();
   }

   private ItemStack bladeOf(Player player) {
      if (!this.menu.isReadOnly()) {
         ItemStack main = player.getMainHandItem();
         if (ItemCompat.isContractBlade(main)) {
            return main;
         }
      }
      return SpiritBookMemories.findBlade(player);
   }

   private void computeTabs() {
      int n = TAB_LABELS.length;
      this.tabX = new int[n];
      this.tabW = new int[n];
      int x = 10;
      for (int i = 0; i < n; i++) {
         int w = this.font.width(TAB_LABELS[i]) + 10;
         this.tabX[i] = x;
         this.tabW[i] = w;
         x += w + 2;
      }
   }

   private void drawTabs(GuiGraphics g, int lx, int ly) {
      this.computeTabs();
      for (int i = 0; i < TAB_LABELS.length; i++) {
         boolean active = i == this.tab;
         boolean hover = lx >= this.tabX[i] - 1 && lx <= this.tabX[i] + this.tabW[i] + 1 && ly >= 1 && ly <= 21;
         int bg = active ? 0xFF7C2149 : hover ? 0xFFD57A9F : 0xFFE7A6BF;
         if (active) {
            g.fill(this.tabX[i], 1, this.tabX[i] + this.tabW[i], 21, bg);
            g.fill(this.tabX[i], 65, this.tabX[i] + this.tabW[i], 67, bg);
         } else {
            g.fill(this.tabX[i], 5, this.tabX[i] + this.tabW[i], 20, bg);
            g.fill(this.tabX[i], 20, this.tabX[i] + this.tabW[i], 22, 0xFFC77A99);
         }
         this.text(g, TAB_LABELS[i], this.tabX[i] + 5, active ? 3 : 6, active ? 0xFFFFF4F8 : INK);
      }
   }

   private void drawBook(GuiGraphics g) {
      // 封面
      g.fill(8, 22, 412, 356, COVER);
      g.fill(8, 22, 412, 24, COVER_D);
      g.fill(8, 354, 412, 356, COVER_D);
      g.fill(8, 22, 10, 356, COVER_D);
      g.fill(410, 22, 412, 356, COVER_D);
      g.fill(12, 26, 408, 28, 0xFFD8739A);
      // 书页
      g.fill(16, 32, 204, 346, PAGE);
      g.fill(208, 32, 404, 346, PAGE);
      g.fill(204, 32, 208, 346, 0xFF8A2C52);
      g.fill(16, 32, 204, 33, 0xFFFFF6FA);
      g.fill(208, 32, 404, 33, 0xFFFFF6FA);
      g.fill(16, 345, 204, 346, 0xFFF3C4D8);
      g.fill(208, 345, 404, 346, 0xFFF3C4D8);
      // 书签丝带
      g.fill(374, 346, 379, 362, ROSE);
      g.fill(374, 360, 377, 362, ROSE_D);
      // 角落星光
      this.star(g, 24, 340, ROSE);
      this.star(g, 396, 36, GOLD);
      this.star(g, 398, 338, GOLD);
   }

   private void drawLeftPage(GuiGraphics g, ItemStack blade) {
      int bc = this.branchCountSafe(blade);
      // 横幅
      g.fill(30, 40, 190, 58, ROSE_D);
      g.fill(30, 40, 190, 41, 0xFFB45A86);
      String banner = "契灵书 · " + TAB_LABELS[this.tab] + "之页";
      this.ctext(g, banner, 110, 44, 0xFFFFF4F8);
      // 刀槽
      g.fill(26, 64, 68, 106, GOLD_D);
      g.fill(28, 66, 66, 104, 0xFFF2D49A);
      g.fill(31, 69, 63, 101, SLOT_D);
      if (!blade.isEmpty()) {
         g.renderItem(blade, 39, 77);
      } else {
         this.ctext(g, "？", 47, 78, 0xFFB9849A);
      }
      this.star(g, 59, 71, 0xFFF6C6DA);
      // 名称与状态
      int bx = 74;
      if (!blade.isEmpty()) {
         g.drawString(this.font, NamingSystem.displayComponent(blade), bx, 68, INK, false);
         int lvl = SpiritImprints.spiritLevel(blade);
         String dur = "100";
         if (blade.isDamaged() && blade.getMaxDamage() > 0) {
            dur = String.valueOf(Math.max(0, Math.round((1.0F - (float)blade.getDamageValue() / (float)blade.getMaxDamage()) * 100.0F)));
         }
         this.text(g, "刀灵 Lv." + lvl, bx, 84, INK2);
         this.text(g, "耐久 " + dur + "%", bx, 97, INK2);
      } else {
         this.text(g, "—", bx, 68, INK2);
      }
      // 七情
      this.text(g, "七情", 30, 116, ROSE);
      g.fill(54, 121, 198, 122, 0xFFF0BFD3);
      for (int r = 0; r < EMOTION_ROWS.length; r++) {
         for (int c = 0; c < EMOTION_ROWS[r].length; c++) {
            int idx = EMOTION_ROWS[r][c];
            int cx = c == 0 ? 30 : 118;
            int y = 130 + r * 13;
            this.drawEmotionRow(g, blade, idx, cx, y);
         }
      }
      // 灵印轮盘
      this.drawWheel(g, blade);
   }

   private void drawEmotionRow(GuiGraphics g, ItemStack blade, int idx, int x, int y) {
      String name = EN_SELF[idx];
      int c = 0xFFFFFFFF;
      ChatFormatting cf = EmotionEnchantHandler.colorOf(name);
      if (cf != null && cf.getColor() != null) {
         c = 0xFF000000 | cf.getColor();
      }
      g.fill(x, y + 3, x + 4, y + 7, c);
      Component nm = Component.translatable("enchantment.contract_spirit." + name);
      g.drawString(this.font, nm, x + 6, y, INK, false);
      int lvl = blade.isEmpty() ? 0 : EmotionDynamics.levelOf(EmotionDynamics.progress(blade, idx));
      for (int j = 0; j < 5; j++) {
         int bx = x + 26 + j * 6;
         g.fill(bx, y + 2, bx + 5, y + 6, j < lvl ? c : BAR_EMPTY);
      }
      String rm = ROMAN[Math.min(lvl, 5)];
      this.text(g, rm, x + 80 - this.font.width(rm), y, lvl > 0 ? INK : INK3);
   }

   private void drawWheel(GuiGraphics g, ItemStack blade) {
      float cx = 114.0F;
      float cy = 248.0F;
      float R = 45.0F;
      int n = Math.min(4, this.branchCountSafe(blade));
      List<SpiritImprint> have = blade.isEmpty() ? new ArrayList<>() : SpiritImprints.list(blade);
      // 外圈与光晕
      this.ringDots(g, cx, cy, R + 2.0F, 0xFFF4B6D0, 7);
      for (int a = 0; a < 360; a += 9) {
         double rad = Math.toRadians(a);
         int col = (a / 9) % 2 == 0 ? ROSE : GOLD;
         int x = (int)Math.round(cx + Math.cos(rad) * R);
         int y = (int)Math.round(cy + Math.sin(rad) * R);
         g.fill(x, y, x + 2, y + 2, col);
      }
      this.ringDots(g, cx, cy, R - 7.0F, 0xFFE7A6BF, 11);
      // 六芒星
      float r2 = R - 15.0F;
      for (int i = 0; i < 6; i++) {
         double a1 = Math.toRadians(-90 + i * 60);
         double a2 = Math.toRadians(-90 + (i + 2) * 60);
         this.lineDots(g, cx + (float)Math.cos(a1) * r2, cy + (float)Math.sin(a1) * r2,
            cx + (float)Math.cos(a2) * r2, cy + (float)Math.sin(a2) * r2, 0xFFE6B98C, 3.0F);
      }
      // 中央樱花
      for (int k = 0; k < 5; k++) {
         double a = Math.toRadians(-90 + k * 72);
         float px = cx + (float)Math.cos(a) * 8.0F;
         float py = cy + (float)Math.sin(a) * 8.0F;
         this.disc(g, px, py, 2.6F, 0xFFF2A7C3);
      }
      this.disc(g, cx, cy, 2.2F, GOLD);
      // 六个节点
      for (int i = 0; i < 6; i++) {
         double a = Math.toRadians(-90 + i * 60);
         float nx = cx + (float)Math.cos(a) * 34.0F;
         float ny = cy + (float)Math.sin(a) * 34.0F;
         int ring = i < n ? ((i % 2 == 0) ? ROSE : GOLD) : 0xFFDDAFC2;
         this.disc(g, nx, ny, 11.5F, ring);
         this.disc(g, nx, ny, 10.0F, 0xFFFFF6FA);
         if (i < n) {
            SpiritImprint im = have.get(i);
            String nm = Component.translatable(im.nameKey()).getString();
            String ch = nm.isEmpty() ? "印" : nm.substring(0, 1);
            int col = 0xFFA02E5C;
            ChatFormatting cf = im.isSpecial() ? null : EmotionEnchantHandler.colorOf(EN_SELF[im.emotion()]);
            if (cf != null && cf.getColor() != null) {
               col = 0xFF000000 | cf.getColor();
               if (col == 0xFFFFFFFF) col = 0xFFA02E5C;
            }
            this.ctext(g, ch, Math.round(nx), Math.round(ny) - 4, col);
         } else if (i == n && n < 4) {
            this.ctext(g, "+", Math.round(nx), Math.round(ny) - 4, ROSE);
         } else {
            this.ctext(g, "×", Math.round(nx), Math.round(ny) - 4, 0xFFC9A2B4);
         }
      }
      // 底部计数
      g.fill(56, 298, 172, 316, CARD);
      g.fill(56, 298, 172, 299, CARD_B);
      g.fill(56, 315, 172, 316, CARD_B);
      this.ctext(g, "已刻 " + n + " / 4", 114, 302, INK);
      String note = n >= 4 ? "四格已满" : "余 " + (4 - n) + " 格待上限提升";
      this.ctext(g, note, 114, 320, INK3);
      if (this.menu.isReadOnly()) {
         this.ctext(g, "摆在栖灵书台上才能铭印", 114, 332, INK3);
      }
   }

   private void drawForgePage(GuiGraphics g, ItemStack blade, int lx, int ly) {
      int x = 212;
      int w = 188;
      int y0 = 60;
      int h = 42;
      int gap = 4;
      boolean has = !blade.isEmpty();
      boolean stable = has && SpiritImprints.coreStable(blade);
      int tier = has ? SpiritImprints.forgeTier(blade) : 0;
      boolean forgedMax = tier >= 3;
      int sl = has ? SpiritImprints.spiritLevel(blade) : 0;
      boolean damaged = has && blade.isDamaged();
      for (int i = 0; i < 3; i++) {
         int y = y0 + i * (h + gap);
         boolean hover = lx >= x && lx <= x + w && ly >= y && ly <= y + h;
         boolean done = i == 0 ? stable : i == 1 ? forgedMax : !damaged;
         ItemStack icon = i == 0 ? new ItemStack(ModItems.SPIRIT_EMBER.get())
            : i == 1 ? new ItemStack(ModItems.SOUL_IRON.get()) : new ItemStack(ModItems.SPIRIT_RESIN.get());
         this.card(g, x, y, w, h, hover && !done);
         g.renderItem(icon, x + 5, y + h / 2 - 8);
         String title = i == 0 ? "稳核" : i == 1 ? "锻身 " + tier + "/3" : "温养 · 修复 25%";
         this.text(g, title, x + 26, y + 4, INK);
         String need;
         if (i == 0) {
            need = "需要 " + itemName("contract_spirit:spirit_ember") + "×1、" + itemName("contract_spirit:soul_silk") + "×1";
         } else if (i == 1) {
            String[] nd = forgeNeedStrings(tier);
            need = (sl < tier + 1 ? "刀灵 Lv." + (tier + 1) + " · " : "") + "需要 " + nd[0] + "、" + nd[1];
         } else {
            need = "需要 " + itemName("contract_spirit:spirit_resin") + "×1、" + itemName("contract_spirit:repose_wood") + "×1";
         }
         this.text(g, need, x + 26, y + 15, INK2);
         String state = done ? "已完成" : (i == 1 && sl < tier + 1 ? "刀灵还差一些" : this.menu.isReadOnly() ? "摆在栖灵书台上才能进行" : "点击进行");
         this.text(g, state, x + 26, y + 27, done ? GOLD_D : this.menu.isReadOnly() ? INK3 : ROSE);
      }
      // 底部状态
      int fy = 206;
      this.text(g, has ? "耐久 " + (damaged ? blade.getDamageValue() + "/" + blade.getMaxDamage() : "完好") : "主手没有契约刀", x, fy, INK2);
      this.text(g, "灵印 " + (has ? SpiritImprints.branchCount(blade) : 0) + "/4", x, fy + 12, INK2);
      if (this.menu.isReadOnly()) {
         this.wrap(g, Component.translatable("book.contract_spirit.read_only"), x, fy + 28, w, INK3, 3);
      } else {
         this.wrap(g, Component.literal("材料会从你的背包里自动取用。"), x, fy + 28, w, INK3, 3);
      }
   }

   private static String[] forgeNeedStrings(int tier) {
      switch (tier) {
         case 0: return new String[]{itemName("contract_spirit:soul_iron") + "×2", itemName("contract_spirit:spirit_resin") + "×1"};
         case 1: return new String[]{itemName("contract_spirit:memory_jade") + "×2", itemName("contract_spirit:tear_crystal") + "×1"};
         default: return new String[]{itemName("contract_spirit:sword_marrow") + "×1", itemName("contract_spirit:fellowship_wood") + "×2"};
      }
   }

   private static String itemName(String id) {
      Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
      return item == null ? id : new ItemStack(item).getHoverName().getString();
   }

   private static boolean hasMat(Player player, String id, int need) {
      Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
      if (item == null) {
         return false;
      }
      int n = 0;
      for (ItemStack st : player.getInventory().items) {
         if (st.is(item)) n += st.getCount();
      }
      for (ItemStack st : player.getInventory().offhand) {
         if (st.is(item)) n += st.getCount();
      }
      return n >= need;
   }

   private static boolean clientGate(SpiritImprint im, ItemStack blade) {
      if (im == SpiritImprint.SHUANG_QI) return TwinBladeHandler.isTwin(blade);
      if (im == SpiritImprint.TAO_TIE) return blade != null && GluttonyHandler.isGluttony(blade);
      if (im == SpiritImprint.DIAN_WEN) return blade != null && MadBladeHandler.isMad(blade);
      if (im == SpiritImprint.HUI_SUI) return blade != null && "supreme".equals(ExtremeBladeHandler.formOf(blade));
      return true;
   }

   private List<SpiritImprint> availableImprints(Player player, ItemStack blade) {
      List<SpiritImprint> out = new ArrayList<>();
      if (blade.isEmpty()) {
         return out;
      }
      int n = SpiritImprints.branchCount(blade);
      for (SpiritImprint im : SpiritImprint.values()) {
         if (n >= 4) break;
         if (SpiritImprints.has(blade, im)) continue;
         if (!SpiritBookMenu.meetsTier(blade, im)) continue;
         if (!clientGate(im, blade)) continue;
         if (!hasMat(player, im.materialId(), im.materialCount())) continue;
         out.add(im);
      }
      return out;
   }

   private void drawImprintPage(GuiGraphics g, ItemStack blade, int lx, int ly) {
      Player player = this.minecraft.player;
      if (player == null) return;
      int x = 212;
      int w = 188;
      this.text(g, "可加入的灵印", x + 2, 40, INK);
      this.text(g, "只列出此刻能刻下的灵印", x + 2, 53, INK2);
      List<SpiritImprint> list = this.availableImprints(player, blade);
      int hovered = -1;
      for (int i = 0; i < list.size() && i < 5; i++) {
         int y = 70 + i * 29;
         boolean hover = lx >= x && lx <= x + w && ly >= y && ly <= y + 26;
         if (hover) hovered = i;
         SpiritImprint im = list.get(i);
         g.fill(x, y, x + w, y + 26, hover ? 0xFFFFFAFC : CARD);
         g.fill(x, y, x + w, y + 1, CARD_B);
         g.fill(x, y + 25, x + w, y + 26, CARD_B);
         ItemStack icon = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(im.materialId())));
         g.renderItem(icon, x + 4, y + 5);
         this.text(g, Component.translatable(im.nameKey()).getString(), x + 24, y + 2, INK);
         String nm = Component.translatable("enchantment.contract_spirit." + EN_SELF[im.emotion()]).getString();
         ChatFormatting cf = EmotionEnchantHandler.colorOf(EN_SELF[im.emotion()]);
         int col = 0xFF8A4A68;
         if (cf != null && cf.getColor() != null) {
            col = 0xFF000000 | cf.getColor();
            if (col == 0xFFFFFFFF) col = 0xFF8A4A68;
         }
         int need = im.isSpecial() ? 0 : (im.tier() == 0 ? 2 : (im.tier() == 1 ? 3 : 4));
         this.text(g, nm, x + 24, y + 14, col);
         String tail = (im.isSpecial() ? " · " : " · " + ROMAN[Math.min(need, 5)] + " ") + itemName(im.materialId()) + "×" + im.materialCount();
         this.text(g, tail, x + 24 + this.font.width(nm), y + 14, INK2);
         this.text(g, "+", x + w - 14, y + 8, ROSE);
      }
      this.text(g, "条件未满的灵印已隐去", x + 2, 226, INK3);
      this.text(g, "刻下的灵印不可卸下", x + 2, 238, INK3);
      this.ctext(g, "材料小阵", 314, 252, INK);
      this.drawMaterialCircle(g, list.isEmpty() ? null : list.get(Math.max(0, hovered)), hovered >= 0);
   }

   private void drawMaterialCircle(GuiGraphics g, SpiritImprint target, boolean useTarget) {
      float cx = 314.0F;
      float cy = 301.0F;
      float R = 29.0F;
      this.ringDots(g, cx, cy, R + 4.0F, 0xFFF3BFD6, 8);
      this.ringDots(g, cx, cy, R + 1.0F, 0xFFFFF6FA, 4);
      for (int a = 0; a < 360; a += 10) {
         double rad = Math.toRadians(a);
         int col = (a / 10) % 2 == 0 ? ROSE : GOLD;
         int x = (int)Math.round(cx + Math.cos(rad) * R);
         int y = (int)Math.round(cy + Math.sin(rad) * R);
         g.fill(x, y, x + 2, y + 2, col);
      }
      for (int i = 0; i < 3; i++) {
         double a1 = Math.toRadians(-90 + i * 120);
         double a2 = Math.toRadians(-90 + (i + 2) * 120);
         this.lineDots(g, cx + (float)Math.cos(a1) * 20.0F, cy + (float)Math.sin(a1) * 20.0F,
            cx + (float)Math.cos(a2) * 20.0F, cy + (float)Math.sin(a2) * 20.0F, 0xFFE6B98C, 3.0F);
      }
      String[] generic = {"warm_jade_dew", "tear_crystal", "memory_jade", "frost_essence", "fellowship_wood", "bell_petal"};
      for (int i = 0; i < 6; i++) {
         double a = Math.toRadians(-90 + i * 60);
         float nx = cx + (float)Math.cos(a) * 17.0F;
         float ny = cy + (float)Math.sin(a) * 17.0F;
         this.disc(g, nx, ny, 8.4F, 0xFFE7A6BF);
         this.disc(g, nx, ny, 7.2F, 0xFFFFF6FA);
         String id;
         if (useTarget && target != null) {
            boolean show = i < target.materialCount();
            id = show ? target.materialId().substring("contract_spirit:".length()) : null;
         } else {
            id = generic[i];
         }
         if (id != null) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("contract_spirit:" + id));
            if (item != null) {
               g.renderItem(new ItemStack(item), Math.round(nx) - 8, Math.round(ny) - 8);
            }
         }
      }
   }

   private void drawNamingPage(GuiGraphics g, ItemStack blade, int lx, int ly) {
      int x = 212;
      int w = 188;
      this.text(g, "命名仪式", x + 2, 40, INK);
      String form = blade.isEmpty() ? "" : ExtremeBladeHandler.formOf(blade);
      String target = blade.isEmpty() ? "" : ExtremeBladeHandler.normalTarget(blade);
      if (!form.isEmpty()) {
         this.ctext(g, "已定名", 314, 86, ROSE);
         this.ctext(g, formName(form), 314, 102, INK);
         this.wrap(g, Component.literal("刀型已定，技艺与名字都留在了刀身里。"), x + 6, 126, w - 12, INK2, 3);
      } else if (!target.isEmpty()) {
         this.ctext(g, "刀锋已走到尽头。", 314, 82, INK);
         this.ctext(g, "可以为它定下名字了 ——", 314, 96, INK2);
         this.ctext(g, formName(target), 314, 114, ROSE);
         boolean hover = lx >= 232 && lx <= 392 && ly >= 150 && ly <= 172;
         g.fill(232, 150, 392, 172, hover ? 0xFFD76693 : ROSE);
         g.fill(232, 150, 392, 151, 0xFFFFD6E6);
         g.fill(232, 171, 392, 172, ROSE_D);
         this.ctext(g, "开始命名仪式", 312, 157, 0xFFFFF4F8);
      } else {
         this.ctext(g, "七情还未走到尽头。", 314, 84, INK);
         this.wrap(g, Component.literal("当一条情感走到 V，记得到这里来，为它命名、定下刀型。"), x + 6, 102, w - 12, INK2, 4);
      }
      if (this.menu.isReadOnly()) {
         this.ctext(g, "摆在栖灵书台上才能举行仪式", 314, 300, INK3);
      }
   }

   private static String formName(String key) {
      return Component.translatable("book.contract_spirit.form." + key).getString();
   }

   private void drawMemoryPages(GuiGraphics g, int lx, int ly) {
      int lit = this.menu.litMask();
      int avail = this.menu.availMask();
      for (int idx = 0; idx < SpiritBookMemories.COUNT; idx++) {
         int page = idx / 5;
         int row = idx % 5;
         int x = page == 0 ? 24 : 216;
         int y = 40 + row * 61;
         int w = 176;
         boolean isLit = (lit & 1 << idx) != 0;
         boolean can = (avail & 1 << idx) != 0;
         boolean hover = lx >= x && lx <= x + w && ly >= y && ly <= y + 58;
         if (isLit) {
            g.fill(x, y, x + w, y + 58, hover ? 0xFFFFF6FA : 0xFFFFF0F6);
         } else if (can) {
            g.fill(x, y, x + w, y + 58, hover ? 0xFFFFFAFC : 0xFFFFF6FA);
            this.ringDots(g, x + 7.0F, y + 7.0F, 6.0F, ROSE, 30);
         }
         int dot = isLit ? GOLD : can ? ROSE : 0xFFD9B9C7;
         this.disc(g, x + 7.0F, y + 7.0F, 3.4F, dot);
         String nm = SpiritBookMemories.name(idx).getString();
         this.text(g, nm, x + 16, y + 1, isLit || can ? INK : INK2);
         if (isLit) {
            this.wrap(g, Component.translatable(SpiritBookMemories.textKey(idx)), x + 12, y + 14, w - 18, INK2, 4);
         } else {
            this.wrap(g, Component.translatable(SpiritBookMemories.clueKey(idx)), x + 12, y + 14, w - 18, can ? ROSE_D : INK3, 4);
            if (can) {
               String hint = this.menu.isReadOnly() ? "点亮 · 需摆在栖灵书台上" : "点亮";
               this.text(g, hint, x + w - this.font.width(hint) - 4, y + 48, ROSE);
            }
         }
      }
      this.ctext(g, "记忆点", 110, 30, ROSE_D);
      this.ctext(g, "记忆点", 306, 30, ROSE_D);
   }

   private void drawNotePages(GuiGraphics g, String title, String note) {
      this.ctext(g, title, 110, 150, ROSE_D);
      this.wrap(g, Component.literal(note), 32, 172, 156, INK3, 4);
      this.ctext(g, title, 306, 150, ROSE_D);
      this.wrap(g, Component.literal(note), 224, 172, 156, INK3, 4);
   }

   // ================= 点击 =================

   @Override
   public boolean mouseClicked(double mx, double my, int button) {
      float s = Math.min(this.width / TW, this.height / TH);
      float x0 = (this.width - TW * s) / 2.0F;
      float y0 = (this.height - TH * s) / 2.0F;
      int lx = (int)Math.floor((mx - x0) / s);
      int ly = (int)Math.floor((my - y0) / s);
      this.computeTabs();
      for (int i = 0; i < TAB_LABELS.length; i++) {
         if (lx >= this.tabX[i] && lx <= this.tabX[i] + this.tabW[i] && ly >= 1 && ly <= 22) {
            if (this.tab != i) {
               this.tab = i;
               this.click();
            }
            return true;
         }
      }
      if (this.minecraft == null || this.minecraft.player == null) {
         return super.mouseClicked(mx, my, button);
      }
      Player player = this.minecraft.player;
      ItemStack blade = this.bladeOf(player);
      boolean full = !this.menu.isReadOnly();
      if (this.tab == 0) {
         for (int i = 0; i < 3; i++) {
            int y = 60 + i * 46;
            if (lx >= 212 && lx <= 400 && ly >= y && ly <= y + 42) {
               if (full) {
                  PacketForgeAction.sendToServer(i, 0);
                  this.click();
               }
               return true;
            }
         }
      } else if (this.tab == 1) {
         List<SpiritImprint> list = this.availableImprints(player, blade);
         for (int i = 0; i < list.size() && i < 5; i++) {
            int y = 70 + i * 29;
            if (lx >= 212 && lx <= 400 && ly >= y && ly <= y + 26) {
               if (full) {
                  PacketForgeAction.sendToServer(SpiritBookMenu.ACTION_IMPRINT, list.get(i).ordinal());
                  this.click();
               }
               return true;
            }
         }
      } else if (this.tab == 2) {
         String form = blade.isEmpty() ? "" : ExtremeBladeHandler.formOf(blade);
         String target = blade.isEmpty() ? "" : ExtremeBladeHandler.normalTarget(blade);
         if (form.isEmpty() && !target.isEmpty() && lx >= 232 && lx <= 392 && ly >= 150 && ly <= 172) {
            if (full) {
               PacketForgeAction.sendToServer(SpiritBookMenu.ACTION_NAMING, 0);
               this.click();
            }
            return true;
         }
      } else if (this.tab == 3) {
         int avail = this.menu.availMask();
         for (int idx = 0; idx < SpiritBookMemories.COUNT; idx++) {
            int page = idx / 5;
            int row = idx % 5;
            int x = page == 0 ? 24 : 216;
            int y = 40 + row * 61;
            if (lx >= x && lx <= x + 176 && ly >= y && ly <= y + 58) {
               if ((avail & 1 << idx) != 0) {
                  PacketForgeAction.sendToServer(SpiritBookMenu.ACTION_LIGHT, idx);
                  this.click();
               }
               return true;
            }
         }
      }
      return super.mouseClicked(mx, my, button);
   }

   private void click() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      }
   }

   // ================= 小工具 =================

   private int branchCountSafe(ItemStack blade) {
      return blade.isEmpty() ? 0 : SpiritImprints.branchCount(blade);
   }

   private void card(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
      g.fill(x, y, x + w, y + h, hover ? 0xFFFFFAFC : CARD);
      g.fill(x, y, x + w, y + 1, hover ? ROSE : CARD_B);
      g.fill(x, y + h - 1, x + w, y + h, hover ? ROSE : CARD_B);
      g.fill(x, y, x + 1, y + h, hover ? ROSE : CARD_B);
      g.fill(x + w - 1, y, x + w, y + h, hover ? ROSE : CARD_B);
   }

   private void text(GuiGraphics g, String s, int x, int y, int color) {
      g.drawString(this.font, s, x, y, color | 0xFF000000, false);
   }

   private void ctext(GuiGraphics g, String s, int cx, int y, int color) {
      g.drawString(this.font, s, cx - this.font.width(s) / 2, y, color | 0xFF000000, false);
   }

   private void wrap(GuiGraphics g, Component c, int x, int y, int width, int color, int maxLines) {
      List<FormattedCharSequence> lines = this.font.split(c, width);
      int n = Math.min(maxLines, lines.size());
      for (int i = 0; i < n; i++) {
         g.drawString(this.font, lines.get(i), x, y + i * 10, color | 0xFF000000, false);
      }
   }

   private void disc(GuiGraphics g, float cx, float cy, float r, int color) {
      int x0 = (int)Math.floor(cx - r);
      int x1 = (int)Math.ceil(cx + r);
      int y0 = (int)Math.floor(cy - r);
      int y1 = (int)Math.ceil(cy + r);
      for (int y = y0; y <= y1; y++) {
         for (int x = x0; x <= x1; x++) {
            float dx = x + 0.5F - cx;
            float dy = y + 0.5F - cy;
            if (dx * dx + dy * dy <= r * r) {
               g.fill(x, y, x + 1, y + 1, color);
            }
         }
      }
   }

   private void ringDots(GuiGraphics g, float cx, float cy, float r, int color, int stepDeg) {
      for (int a = 0; a < 360; a += stepDeg) {
         double rad = Math.toRadians(a);
         int x = (int)Math.round(cx + Math.cos(rad) * r);
         int y = (int)Math.round(cy + Math.sin(rad) * r);
         g.fill(x, y, x + 1, y + 1, color);
      }
   }

   private void lineDots(GuiGraphics g, float x1, float y1, float x2, float y2, int color, float gap) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      int n = Math.max(1, (int)(len / gap));
      for (int i = 0; i <= n; i++) {
         int x = (int)Math.round(x1 + dx * i / n);
         int y = (int)Math.round(y1 + dy * i / n);
         g.fill(x, y, x + 1, y + 1, color);
      }
   }

   private void star(GuiGraphics g, int x, int y, int color) {
      g.fill(x - 2, y, x + 3, y + 1, color);
      g.fill(x, y - 2, x + 1, y + 3, color);
   }
}
