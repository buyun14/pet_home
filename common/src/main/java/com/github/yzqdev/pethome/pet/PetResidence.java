package com.github.yzqdev.pethome.pet;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.server.block.PetBedBlock;
import com.github.yzqdev.pethome.storage.PetRecord;
import com.github.yzqdev.pethome.storage.RespawnRequest;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import javax.annotation.Nullable;

/** 实体附件是住所的原始记录。档案快照允许宠物卸载后判断哪座基地负责救援。 */
public final class PetResidence {
    private PetResidence() {}

    public static Optional<GlobalPos> home(LivingEntity pet, @Nullable PetRecord previous) {
        BlockPos bed = TameableUtils.getPetBedPos(pet);
        if (bed == null) return Optional.empty();
        String dim = TameableUtils.getPetBedDimension(pet);
        GlobalPos cached = previous == null ? null : previous.home().orElse(null);
        if (cached != null && cached.pos().equals(bed) && RespawnRequest.matchesDimension(dim, cached.dimension())) {
            return previous.home();
        }
        Identifier id = Identifier.tryParse(dim);
        if (id != null) return Optional.of(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, id), bed));
        // 旧档使用 ResourceKey.toString()。仅枚举已知维度键，不要求加载该维度的地形。
        if (pet.level() instanceof ServerLevel level) {
            for (var key : level.getServer().levelKeys()) {
                if (RespawnRequest.matchesDimension(dim, key)) return Optional.of(GlobalPos.of(key, bed));
            }
        }
        return Optional.empty();
    }

    public static int command(LivingEntity pet) {
        if (pet instanceof IComandableMob commands && PlatformServices.get().config().trinaryCommandSystem()) {
            return commands.getCommand();
        }
        return pet instanceof TamableAnimal tame ? (tame.isOrderedToSit() ? 1 : 2) : -1;
    }

    public static void stay(LivingEntity pet) {
        if (pet instanceof IComandableMob commands) commands.setCommand(1);
        if (pet instanceof TamableAnimal tame) tame.setOrderedToSit(true);
        if (pet instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
    }

    /** 可选的软范围。仅对可见地形内、空闲且自由活动的宠物偶尔发起短距离寻路。 */
    static void guideWanderer(Mob pet, ServerLevel level) {
        int radius = PlatformServices.get().config().recallSettings().homeWanderRadius();
        if (radius <= 0 || !(pet instanceof IComandableMob) || command(pet) != 0
                || !TameableUtils.isTamed(pet) || pet.isPassenger() || pet.isVehicle() || pet.isLeashed()
                || pet.getTarget() != null || !pet.getNavigation().isDone() || pet.isNoAi()) return;
        BlockPos bed = TameableUtils.getPetBedPos(pet);
        if (bed == null || !RespawnRequest.matchesDimension(TameableUtils.getPetBedDimension(pet), level.dimension())
                || !level.hasChunkAt(bed) || !(level.getBlockState(bed).getBlock() instanceof PetBedBlock)) return;
        Vec3 delta = Vec3.atBottomCenterOf(bed).subtract(pet.position());
        if (delta.lengthSqr() <= radius * radius) return;
        Vec3 next = delta.lengthSqr() <= 144 ? Vec3.atBottomCenterOf(bed) : pet.position().add(delta.normalize().scale(12));
        if (level.hasChunkAt(BlockPos.containing(next))) pet.getNavigation().moveTo(next.x, next.y, next.z, 1.0);
    }
}
