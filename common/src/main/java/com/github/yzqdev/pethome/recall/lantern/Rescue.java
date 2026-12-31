package com.github.yzqdev.pethome.recall.lantern;

import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.pet.identity.PetIdentity;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.recall.RecallBudget;
import com.github.yzqdev.pethome.recall.RecallSettings;
import com.github.yzqdev.pethome.recall.SafePetPlacement;
import com.github.yzqdev.pethome.server.block.PetBedBlock;
import com.github.yzqdev.pethome.storage.LanternRequest;
import com.github.yzqdev.pethome.storage.PHWorldData;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/** 每位主人至多一项在途救援。bed 为空表示主人明确点击的无床救援。 */
record Rescue(LanternRequest request, LanternService.Lamp lamp, @Nullable GlobalPos bed, long deadline, int session) {

    boolean finished(ServerPlayer owner, PHWorldData data, RecallSettings settings, long now) {
        var id = request.getPetUUID();
        if (data.getLanternRequest(id) != request || request.isPaused() || !owner.getUUID().equals(request.getOwnerUUID())) return true;
        var record = data.findPetByEntity(id);
        if (!LanternService.eligible(data, request, record)) return true;
        var destination = owner.level();
        if (bed != null && (bed.dimension() != destination.dimension()
                || bed.pos().distSqr(lamp.location.pos()) > settings.lanternRadius() * settings.lanternRadius()
                || !destination.hasChunkAt(bed.pos())
                || !(destination.getBlockState(bed.pos()).getBlock() instanceof PetBedBlock))) return true;
        if (now >= deadline) return retry(now);
        var entity = destination.getEntityInAnyDimension(id);
        if (entity == null) {
            var key = request.getDimensionKey();
            if (!settings.lanternCrossDimension() && key != destination.dimension()) return true;
            var level = key == null ? null : destination.getServer().getLevel(key);
            if (level == null || request.getEntityType() == null) return retry(now);
            var result = data.budget().request(level, request.getChunkPosition(), now, settings.recallConcurrency());
            if (result == RecallBudget.Result.MISSING) return retry(now);
            return false;
        }
        if (!(entity instanceof LivingEntity pet) || pet.getType() != request.getEntityType()
                || !pet.isAlive() || !TameableUtils.isPetOf(owner, pet) || !TameableUtils.shouldUnloadToLantern(pet)
                || (record != null && !record.petId().equals(PetIdentity.getPetId(pet)))
                || (pet.level() == destination && pet.distanceToSqr(owner) <= 64)) {
            data.removeLanternRequest(request);
            return true;
        }
        if (!settings.lanternCrossDimension() && pet.level() != destination) return true;
        if (!PetRecallService.canMove(pet)) return retry(now);
        // 加载旧档实体后以实际绑定为准。未加载或无法识别的床绝不按无床处理。
        var actual = PetResidence.home(pet, record).orElse(null);
        if (bed != null ? !bed.equals(actual) : TameableUtils.getPetBedPos(pet) != null
                && (actual == null || !LanternService.missingBed(owner, actual))) {
            PetLifecycleService.updateRecord(pet);
            return true;
        }
        if (!data.budget().tryMove(now, settings.recallTransfersPerTick())) return false;
        var safe = SafePetPlacement.find(destination, pet, bed == null ? lamp.location.pos() : bed.pos());
        if (safe == null) {
            owner.sendSystemMessage(Component.translatable(LangDefinition.message("lantern.unsafe"), pet.getName()), true);
            return retry(now);
        }
        if (!(PetRecallService.transfer(pet, destination, safe) instanceof LivingEntity arrived)) return retry(now);
        if (bed == null && actual != null) TameableUtils.removePetBedPos(arrived);
        PetResidence.stay(arrived);
        data.removeLanternRequest(request);
        PetLifecycleService.updateRecord(arrived);
        destination.sendParticles(ParticleTypes.HAPPY_VILLAGER, safe.x, safe.y + 0.5, safe.z, 6, 0.25, 0.2, 0.25, 0);
        owner.sendSystemMessage(Component.translatable(LangDefinition.MESSAGE_WAYWARD_LANTERN_RETURN, arrived.getName()), true);
        return true;
    }

    private boolean retry(long now) {
        request.backOff(now);
        return true;
    }
}
