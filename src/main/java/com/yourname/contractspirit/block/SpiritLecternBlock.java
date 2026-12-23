package com.yourname.contractspirit.block;

import com.yourname.contractspirit.tetra.registration.ModItems;
import com.yourname.contractspirit.util.Msg;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 栖灵书台：把《契灵书》摆上去，就能翻开书页使用完整功能（稳核 / 升阶 / 温养 / 铭印 / 命名 / 记忆点）。
 */
public class SpiritLecternBlock extends HorizontalDirectionalBlock {
   public static final BooleanProperty BOOK = BooleanProperty.create("book");

   public SpiritLecternBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(BOOK, false));
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(FACING, BOOK);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(BOOK, false);
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      boolean hasBook = state.getValue(BOOK);
      ItemStack held = player.getItemInHand(hand);
      boolean holdingBook = held.is(ModItems.SPIRIT_BOOK.get());
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      }
      ServerPlayer sp = (ServerPlayer)player;
      if (hasBook) {
         if (player.isShiftKeyDown() && !holdingBook) {
            level.setBlock(pos, state.setValue(BOOK, false), 3);
            ItemStack book = new ItemStack(ModItems.SPIRIT_BOOK.get());
            if (!player.addItem(book)) {
               popResource(level, pos, book);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.1F);
            return InteractionResult.SUCCESS;
         }
         SpiritBookMenu.openLectern(sp, pos);
         return InteractionResult.SUCCESS;
      }
      if (holdingBook) {
         level.setBlock(pos, state.setValue(BOOK, true), 3);
         if (!player.getAbilities().instabuild) {
            held.shrink(1);
         }
         level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
         Msg.action(sp, "book.contract_spirit.book_placed");
         return InteractionResult.SUCCESS;
      }
      Msg.action(sp, "book.contract_spirit.need_book_item");
      return InteractionResult.SUCCESS;
   }

   @Override
   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
      if (!state.is(newState.getBlock()) && state.getValue(BOOK)) {
         popResource(level, pos, new ItemStack(ModItems.SPIRIT_BOOK.get()));
      }
      super.onRemove(state, level, pos, newState, moved);
   }
}
