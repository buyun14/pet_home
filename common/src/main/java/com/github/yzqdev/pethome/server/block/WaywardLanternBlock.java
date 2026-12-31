package com.github.yzqdev.pethome.server.block;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.storage.PHWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

public class WaywardLanternBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Stream.of(
            Block.box(6.5, 15.5, 6.5, 9.5, 19.5, 9.5),
            Block.box(6, 5, 6, 10, 6, 10),
            Block.box(6, 14.5, 6, 10, 15.5, 10),
            Block.box(2, 13.5, 2, 14, 14.5, 14),
            Block.box(4, 7, 4, 12, 14, 12),
            Block.box(7, 0, 7, 9, 10, 9)
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public static BlockBehaviour.Properties makeProperties() {
        return Properties.of().mapColor(MapColor.COLOR_BLACK).pushReaction(PushReaction.IMMOVEABLE).sound(SoundType.LANTERN).strength(0.9F).lightLevel((i) -> 13).noOcclusion();
    }

    public WaywardLanternBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, Boolean.valueOf(false)));
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(PlatformServices.get().registry().lanternBugsParticle(), (double) pos.getX() + 0.5D + random.nextGaussian() * 1, (double) pos.getY() + 0.5D + random.nextGaussian() * 1, (double) pos.getZ() + 0.5D + random.nextGaussian() * 1, (double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D);
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.FLAME, (double) pos.getX() + 0.5D, (double) pos.getY() + 0.65D, (double) pos.getZ() + 0.5D, 0, 0, 0);
        }
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
        boolean flag = fluidstate.getType() == Fluids.WATER;
        return this.defaultBlockState().setValue(WATERLOGGED, Boolean.valueOf(flag));
    }

    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader accessor, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos pos2, BlockState neighbourState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(accessor));
        }

        return super.updateShape(state, accessor, ticks, pos, direction, pos2, neighbourState, random);
    }

    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> context) {
        context.add(WATERLOGGED);
    }


    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaywardLanternBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof WaywardLanternBlockEntity lantern) {
            lantern.claim(player.getUUID());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer owner && level.getBlockEntity(pos) instanceof WaywardLanternBlockEntity lantern) {
            String message;
            if (lantern.owner() == null) {
                boolean claimed = player.isShiftKeyDown() && player.mayBuild() && level.mayInteract(player, pos)
                        && lantern.claim(player.getUUID());
                message = claimed ? "claimed" : "unclaimed";
            } else if (!player.getUUID().equals(lantern.owner())) {
                message = "private";
            } else {
                var data = PHWorldData.get(level);
                if (data == null || lantern.lamp() == null) return InteractionResult.PASS;
                message = data.lanternService().interact(owner, lantern.lamp(), data, player.isShiftKeyDown());
            }
            owner.sendSystemMessage(Component.translatable(LangDefinition.message("lantern." + message)), true);
        }
        return InteractionResult.SUCCESS;
    }
}
