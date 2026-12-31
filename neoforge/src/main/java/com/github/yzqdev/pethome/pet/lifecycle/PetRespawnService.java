package com.github.yzqdev.pethome.pet.lifecycle;

import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** 仅在服务端处理宠物床请求。成功加入世界才消费请求，失败留待下次重试。 */
public final class PetRespawnService {
    private PetRespawnService() {}

    public static void respawnAt(ServerLevel level, BlockPos pos, Direction facing) {
        PHWorldData data = PHWorldData.get(level);
        if (data == null) return;
        for (var request : data.getRespawnRequestsFor(level, pos)) {
            if (restore(level, pos, facing, request)) data.removeRespawnRequest(request);
        }
    }

    public static void cancelAt(ServerLevel level, BlockPos pos, @Nullable Player player) {
        PHWorldData data = PHWorldData.get(level);
        if (data == null) return;
        for (var request : data.cancelRespawnsAt(level, pos)) {
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.pet_home.goodbye", request.nametag()));
            }
        }
    }

    private static boolean restore(ServerLevel level, BlockPos pos, Direction dir, RespawnRequest request) {
        // 重复请求或跨维度重建期间已有同 UUID 的实体，保留请求，不再生成。
        if (request.entityId().map(level::getEntityInAnyDimension).isPresent()) return false;
        EntityType<?> type = request.getEntityType();
        if (type == null || !(type.create(level, EntitySpawnReason.TRIGGERED) instanceof LivingEntity pet)) return false;
        try (var reporter = new ProblemReporter.ScopedCollector(pet.problemPath(), PHConstants.LOG)) {
            ValueInput input = TagValueInput.create(reporter, pet.registryAccess(), request.entityData());
            pet.load(input);
        }
        pet.setPos(Vec3.upFromBottomCenterOf(pos, 0.8F));
        pet.setHealth(pet.getMaxHealth());
        if (!pet.hasCustomName() && !request.nametag().isEmpty()) {
            pet.setCustomName(Component.literal(request.nametag()));
        }
        switch (dir) {
            case NORTH -> pet.setYRot(180);
            case EAST -> pet.setYRot(-90);
            case SOUTH -> pet.setYRot(0);
            case WEST -> pet.setYRot(90);
        }
        if (pet instanceof IComandableMob commandable) commandable.setCommand(1);
        if (pet instanceof TamableAnimal tameable) tameable.setOrderedToSit(true);
        if (!level.addFreshEntity(pet)) return false;
        if (TameableUtils.getOwnerOf(pet) instanceof Player owner) {
            owner.sendSystemMessage(Component.translatable("message.pet_home.respawn", pet.getName()));
        }
        return true;
    }
}
