package com.yourname.contractspirit.block;

import com.yourname.contractspirit.combat.ExtremeBladeHandler;
import com.yourname.contractspirit.combat.GluttonyHandler;
import com.yourname.contractspirit.combat.MadBladeHandler;
import com.yourname.contractspirit.combat.TwinBladeHandler;
import com.yourname.contractspirit.combat.commands.BondNamingRitual;
import com.yourname.contractspirit.combat.imbue.SpiritImprint;
import com.yourname.contractspirit.combat.imbue.SpiritImprints;
import com.yourname.contractspirit.compat.ItemCompat;
import com.yourname.contractspirit.tetra.registration.ModItems;
import com.yourname.contractspirit.util.Msg;
import com.yourname.contractspirit.util.SpiritPresence;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 契灵书的容器菜单：没有物品槽位，全部操作通过书本界面上的点击（网络包）完成。
 * 材料从玩家背包中自动取用；书摆在栖灵书台上（full）才能操作，手持时只读。
 */
public class SpiritBookMenu extends AbstractContainerMenu {
   public static final int ACTION_STABILIZE = 0;
   public static final int ACTION_FORGE = 1;
   public static final int ACTION_REPAIR = 2;
   public static final int ACTION_IMPRINT = 3;
   public static final int ACTION_NAMING = 4;
   public static final int ACTION_LIGHT = 5;
   public static final int DATA_LIT = 0;
   public static final int DATA_AVAIL = 1;

   private final boolean readOnly;
   private final BlockPos lecternPos;
   private final ServerPlayer serverPlayer;
   private final ContainerData clientData;

   public SpiritBookMenu(int id, ServerPlayer player, boolean readOnly, BlockPos pos) {
      super(ModMenus.SPIRIT_BOOK.get(), id);
      this.readOnly = readOnly;
      this.lecternPos = pos;
      this.serverPlayer = player;
      this.clientData = new ContainerData() {
         public int get(int i) {
            return i == DATA_LIT ? SpiritBookMemories.litMask(serverPlayer)
               : SpiritBookMemories.availableMask(serverPlayer, SpiritBookMemories.findBlade(serverPlayer));
         }

         public void set(int i, int v) {
         }

         public int getCount() {
            return 2;
         }
      };
      this.addDataSlots(this.clientData);
   }

   public SpiritBookMenu(int id, Inventory inv, FriendlyByteBuf buf) {
      super(ModMenus.SPIRIT_BOOK.get(), id);
      this.readOnly = buf.readBoolean();
      this.lecternPos = this.readOnly ? BlockPos.ZERO : buf.readBlockPos();
      this.serverPlayer = null;
      this.clientData = new SimpleContainerData(2);
      this.addDataSlots(this.clientData);
   }

   public static void openRead(ServerPlayer player) {
      open(player, true, BlockPos.ZERO);
   }

   public static void openLectern(ServerPlayer player, BlockPos pos) {
      open(player, false, pos);
   }

   private static void open(ServerPlayer player, boolean readOnly, BlockPos pos) {
      NetworkHooks.openScreen(player, new net.minecraft.world.MenuProvider() {
         public Component getDisplayName() {
            return Component.translatable("container.contract_spirit.spirit_book");
         }

         public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
            return new SpiritBookMenu(id, player, readOnly, pos);
         }
      }, buf -> {
         buf.writeBoolean(readOnly);
         if (!readOnly) {
            buf.writeBlockPos(pos);
         }
      });
   }

   public boolean isReadOnly() {
      return this.readOnly;
   }

   public int litMask() {
      return this.clientData.get(DATA_LIT);
   }

   public int availMask() {
      return this.clientData.get(DATA_AVAIL);
   }

   public boolean stillValid(Player player) {
      if (this.readOnly) {
         return true;
      } else if (!(player.level().getBlockState(this.lecternPos).getBlock() instanceof SpiritLecternBlock)) {
         return false;
      } else {
         return player.distanceToSqr((double)this.lecternPos.getX() + 0.5D, (double)this.lecternPos.getY() + 0.5D,
            (double)this.lecternPos.getZ() + 0.5D) <= 64.0D;
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      return ItemStack.EMPTY;
   }

   // ---------- 材料（从背包直接取用） ----------

   private static boolean hasMaterials(ServerPlayer player, Object... pairs) {
      for (int k = 0; k < pairs.length; k += 2) {
         String id = (String)pairs[k];
         int need = (Integer)pairs[k + 1];
         Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
         if (item == null || countItem(player, item) < need) {
            return false;
         }
      }
      return true;
   }

   private static int countItem(ServerPlayer player, Item item) {
      int n = 0;
      for (ItemStack st : player.getInventory().items) {
         if (st.is(item)) {
            n += st.getCount();
         }
      }
      for (ItemStack st : player.getInventory().offhand) {
         if (st.is(item)) {
            n += st.getCount();
         }
      }
      return n;
   }

   private static void consume(ServerPlayer player, String id, int need) {
      Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
      if (item != null) {
         int left = need;
         for (ItemStack st : player.getInventory().items) {
            if (left > 0 && st.is(item)) {
               int take = Math.min(left, st.getCount());
               st.shrink(take);
               left -= take;
            }
         }
         for (ItemStack st : player.getInventory().offhand) {
            if (left > 0 && st.is(item)) {
               int take = Math.min(left, st.getCount());
               st.shrink(take);
               left -= take;
            }
         }
      }
   }

   private static void consumeAll(ServerPlayer player, Object... pairs) {
      for (int k = 0; k < pairs.length; k += 2) {
         consume(player, (String)pairs[k], (Integer)pairs[k + 1]);
      }
   }

   public static boolean meetsTier(ItemStack blade, SpiritImprint im) {
      int need;
      switch (im.tier()) {
         case 0: need = 2; break;
         case 1: need = 3; break;
         case 2: need = 4; break;
         default: need = 99;
      }
      if (im.isSpecial()) {
         return true;
      }
      return com.yourname.contractspirit.combat.EmotionEnchantHandler.lvl(blade, com.yourname.contractspirit.combat.EmotionEnchantHandler.ENCH[im.emotion()]) >= need;
   }

   public static boolean specialGate(SpiritImprint im, ItemStack blade, ServerPlayer player) {
      if (im == SpiritImprint.SHUANG_QI) {
         return blade != null && TwinBladeHandler.isTwin(blade) || TwinBladeHandler.findTwin(player) != null;
      } else if (im == SpiritImprint.TAO_TIE) {
         return GluttonyHandler.isGluttony(blade);
      } else if (im == SpiritImprint.DIAN_WEN) {
         return MadBladeHandler.isMad(blade);
      } else if (im == SpiritImprint.HUI_SUI) {
         return blade != null && "supreme".equals(ExtremeBladeHandler.formOf(blade));
      } else {
         return true;
      }
   }

   private static void sound(ServerPlayer player, float pitch) {
      player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, pitch);
   }

   // ---------- 操作 ----------

   public void handleAction(ServerPlayer player, int action, int param) {
      if (!this.stillValid(player)) {
         return;
      }
      ItemStack blade = SpiritBookMemories.findBlade(player);
      if (blade.isEmpty() || !ItemCompat.isContractBlade(blade)) {
         Msg.action(player, "book.contract_spirit.need_blade");
         return;
      }
      if (this.readOnly) {
         Msg.action(player, "book.contract_spirit.read_only");
         return;
      }
      if (!(!SpiritPresence.hasMaidInside(blade))) {
         switch (action) {
            case ACTION_STABILIZE:
               this.doStabilize(player, blade);
               break;
            case ACTION_FORGE:
               this.doForge(player, blade);
               break;
            case ACTION_REPAIR:
               this.doRepair(player, blade);
               break;
            case ACTION_IMPRINT:
               this.doImprint(player, blade, param);
               break;
            case ACTION_NAMING:
               this.doNaming(player, blade);
               break;
            case ACTION_LIGHT:
               this.doLight(player, param);
         }
         this.broadcastChanges();
      } else {
         Msg.action(player, "message.contract_spirit.forge.no_spirit");
      }
   }

   private void doStabilize(ServerPlayer player, ItemStack blade) {
      if (SpiritImprints.coreStable(blade)) {
         Msg.action(player, "book.contract_spirit.already");
         return;
      }
      if (!hasMaterials(player, "contract_spirit:spirit_ember", 1, "contract_spirit:soul_silk", 1)) {
         Msg.action(player, "message.contract_spirit.forge.need_materials");
         return;
      }
      consumeAll(player, "contract_spirit:spirit_ember", 1, "contract_spirit:soul_silk", 1);
      SpiritImprints.setCoreStable(blade);
      Msg.important(player, "message.contract_spirit.forge.stable");
      sound(player, 1.0F);
   }

   private static String[] forgeNeed(int tier) {
      switch (tier) {
         case 0: return new String[]{"contract_spirit:soul_iron", "2", "contract_spirit:spirit_resin", "1"};
         case 1: return new String[]{"contract_spirit:memory_jade", "2", "contract_spirit:tear_crystal", "1"};
         default: return new String[]{"contract_spirit:sword_marrow", "1", "contract_spirit:fellowship_wood", "2"};
      }
   }

   private void doForge(ServerPlayer player, ItemStack blade) {
      if (!SpiritImprints.coreStable(blade)) {
         Msg.action(player, "message.contract_spirit.forge.need_stable");
         return;
      }
      int tier = SpiritImprints.forgeTier(blade);
      if (tier >= 3) {
         Msg.action(player, "book.contract_spirit.already");
         return;
      }
      if (SpiritImprints.spiritLevel(blade) < tier + 1) {
         Msg.action(player, "message.contract_spirit.forge.need_spirit", tier + 1);
         return;
      }
      String[] need = forgeNeed(tier);
      if (!hasMaterials(player, need[0], Integer.parseInt(need[1]), need[2], Integer.parseInt(need[3]))) {
         Msg.action(player, "message.contract_spirit.forge.need_materials");
         return;
      }
      consumeAll(player, need[0], Integer.parseInt(need[1]), need[2], Integer.parseInt(need[3]));
      SpiritImprints.setForgeTier(blade, tier + 1);
      Msg.important(player, "message.contract_spirit.forge.tier", tier + 1);
      sound(player, 0.8F);
   }

   private void doRepair(ServerPlayer player, ItemStack blade) {
      if (!blade.isDamaged()) {
         Msg.action(player, "book.contract_spirit.already");
         return;
      }
      if (!hasMaterials(player, "contract_spirit:spirit_resin", 1, "contract_spirit:repose_wood", 1)) {
         Msg.action(player, "message.contract_spirit.forge.need_materials");
         return;
      }
      consumeAll(player, "contract_spirit:spirit_resin", 1, "contract_spirit:repose_wood", 1);
      SpiritImprints.repair(blade, 0.25F);
      Msg.important(player, "message.contract_spirit.forge.repair");
      sound(player, 1.2F);
   }

   private void doImprint(ServerPlayer player, ItemStack blade, int param) {
      SpiritImprint[] values = SpiritImprint.values();
      if (param >= 0 && param < values.length) {
         SpiritImprint im = values[param];
         if (SpiritImprints.has(blade, im)) {
            Msg.action(player, "book.contract_spirit.imprint.done");
         } else if (SpiritImprints.branchCount(blade) >= 4) {
            Msg.action(player, "book.contract_spirit.imprint.full");
         } else if (!meetsTier(blade, im)) {
            Msg.action(player, "book.contract_spirit.imprint.tier");
         } else if (!specialGate(im, blade, player)) {
            Msg.action(player, "book.contract_spirit.imprint.special");
         } else if (!hasMaterials(player, im.materialId(), im.materialCount())) {
            Msg.action(player, "message.contract_spirit.forge.need_materials");
         } else {
            consume(player, im.materialId(), im.materialCount());
            SpiritImprints.grant(blade, im);
            if (im == SpiritImprint.ZHE_LIU) {
               SpiritImprints.recordRecall(blade, player);
            }
            Msg.important(player, "message.contract_spirit.forge.imprint", Component.translatable(im.nameKey()));
            sound(player, 1.0F);
         }
      }
   }

   private void doNaming(ServerPlayer player, ItemStack blade) {
      if (!BondNamingRitual.startRitual(player, blade, this.lecternPos)) {
         return;
      }
      player.closeContainer();
   }

   private void doLight(ServerPlayer player, int idx) {
      if (SpiritBookMemories.tryLight(player, idx)) {
         Msg.important(player, "book.contract_spirit.memory.lit", SpiritBookMemories.name(idx));
         player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
      } else {
         Msg.action(player, "book.contract_spirit.memory.not_ready");
      }
   }
}
