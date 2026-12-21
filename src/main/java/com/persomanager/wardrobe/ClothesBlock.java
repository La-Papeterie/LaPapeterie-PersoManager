package com.persomanager.wardrobe;

import com.persomanager.clothing.ClothingSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Armoire ({@code slot == null}) ou dressing d'un emplacement : meuble haut de deux blocs. */
public class ClothesBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty CATEGORY = IntegerProperty.create("category", 0, Shop.CATEGORIES.length - 1);

    public final ClothingSlot slot;

    public ClothesBlock(ClothingSlot slot, Properties props) {
        super(props);
        this.slot = slot;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(CATEGORY, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HALF, CATEGORY); }

    /** Les dressings (boutiques) sont réservés aux admins : pose et casse. */
    private boolean allowed(Player p) { return slot == null || (p != null && p.hasPermissions(2)); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos up = c.getClickedPos().above();
        if (!allowed(c.getPlayer()) || up.getY() >= c.getLevel().getMaxBuildHeight() || !c.getLevel().getBlockState(up).canBeReplaced(c)) return null;
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (dir == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN) && (!other.is(this) || other.getValue(HALF) == half))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // en créatif, casser le haut ne doit pas faire tomber le meuble du bas
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos down = pos.below();
            if (level.getBlockState(down).is(this)) level.setBlock(down, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return allowed(player) ? super.getDestroyProgress(state, player, level, pos) : 0f;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // armoire : un vêtement en main est rangé dans la collection (même effet que le clic droit dans le vide)
        if (slot == null && player.getItemInHand(hand).getItem() instanceof com.persomanager.clothing.ClothingItem item)
            return item.use(level, player, hand).getResult();
        if (player instanceof ServerPlayer p)
            Wardrobe.open(p, state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static void setCategory(Level level, BlockPos lower, int category) {
        for (BlockPos p : new BlockPos[]{lower, lower.above()}) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ClothesBlock) level.setBlock(p, s.setValue(CATEGORY, category), Block.UPDATE_ALL);
        }
    }
}
