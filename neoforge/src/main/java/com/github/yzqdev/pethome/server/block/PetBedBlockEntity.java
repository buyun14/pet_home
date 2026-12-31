package com.github.yzqdev.pethome.server.block;

import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.pet.lifecycle.PetRespawnService;
import com.github.yzqdev.pethome.registry.PHTileEntityRegistry;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/**
 * 宠物床复活执行者：世界时间每天第 1 tick 检查本床的 {@link RespawnRequest}，
 * 用完整实体 NBT 重建宠物（复用原 Entity UUID 与 PetId，满血+朝向放置，停留态），随后移除请求。
 * 床被拆时由 ServerEvent.onBlockBreak 触发 {@link #removeAllRequestsFor}/{@link #resetBedsForNearbyPets}。
 */
public class PetBedBlockEntity extends BlockEntity {

    public PetBedBlockEntity(BlockPos pos, BlockState state) {
        super(PHTileEntityRegistry.PET_BED.get(), pos, state);
    }

    /** 每 tick 调用（BlockEntityTicker）：只在白天第 1 tick（{@code time==1}）执行复活，复活成功才移除请求（失败留到次日重试）。 */
    public static void tick(Level level, BlockPos pos, BlockState state, PetBedBlockEntity blockEntity) {
        if (!PetHomeConfig.petBedRespawns) {
            return;
        }
        long time = level.getOverworldClockTime() % 24000L;
        if (time == 1 && level instanceof ServerLevel server) {
            PetRespawnService.respawnAt(server, pos, state.getValue(PetBedBlock.FACING));
        }
    }

    /** 床被拆/放生时清空本床全部复活请求；{@code message} 非空（拆床玩家）时逐条发 goodbye 消息。 */
    public void removeAllRequestsFor(@Nullable Player message) {
        removeAllRequestsFor(level, getBlockPos(), message);
    }

    /** 任意原因导致床被移除时的请求清理入口；不依赖 BlockEntity 实例仍存在。 */
    public static void removeAllRequestsFor(Level level, BlockPos pos, @Nullable Player message) {
        if (level instanceof ServerLevel server) PetRespawnService.cancelAt(server, pos, message);
    }

    /** 床被拆后重置周边 10×5×10 格内绑定到本床的宠物：解绑其床坐标并通知主人。 */
    public void resetBedsForNearbyPets() {
        resetBedsForNearbyPets(level, getBlockPos());
    }

    /** 不依赖 BlockEntity 实例的周边宠物床绑定清理（爆炸、活塞等非玩家拆除路径使用）。 */
    public static void resetBedsForNearbyPets(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        var area = AABB.ofSize(Vec3.atCenterOf(pos), 20, 10, 20);
        for (LivingEntity pet : level.getEntitiesOfClass(LivingEntity.class, area, EntitySelector.NO_SPECTATORS)) {
            if (!TameableUtils.isTamed(pet) || !pos.equals(TameableUtils.getPetBedPos(pet))
                    || !RespawnRequest.matchesDimension(TameableUtils.getPetBedDimension(pet), level.dimension())) continue;
            TameableUtils.removePetBedPos(pet);
            if (TameableUtils.getOwnerOf(pet) instanceof Player owner) {
                owner.sendSystemMessage(Component.translatable("message.pet_home.remove_respawn", pet.getName()));
            }
        }
    }
}
