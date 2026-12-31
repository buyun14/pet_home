package com.github.yzqdev.pethome.interaction;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** 马匹和兔子的物品转化。马匹保留宠物数据，替代实体加入世界后再移除原实体。 */
final class PetConversions {
    private PetConversions() {}

    static InteractionResult interact(Player player, InteractionHand hand, LivingEntity target, ItemStack stack) {
        var type = target.getType();
        if (type == EntityTypes.RABBIT && stack.is(PlatformServices.get().registry().sinisterCarrot())) {
            Rabbit rabbit = (Rabbit) target;
            if (!TameableUtils.isTamed(rabbit)) return InteractionResult.PASS;
            // isPetOf 也接受盟友。转化会永久改变宠物，必须核对实际主人。
            if (!rabbit.isAlive() || player.isSpectator() || rabbit.getVariant() == Rabbit.Variant.EVIL
                    || !player.getUUID().equals(TameableUtils.getOwnerUUIDOf(rabbit))) return InteractionResult.FAIL;
            if (target.level().isClientSide()) return InteractionResult.CONSUME;
            if (!PlatformServices.get().entities().canConvert(rabbit, EntityTypes.RABBIT)) return InteractionResult.FAIL;
            convertRabbitToEvil(player, hand, rabbit, stack);
            return InteractionResult.SUCCESS;
        }

        EntityType<? extends AbstractHorse> replacement;
        if (type == EntityTypes.HORSE && stack.is(PlatformServices.get().registry().rottenApple())) {
            replacement = EntityTypes.ZOMBIE_HORSE;
        } else if (type == EntityTypes.ZOMBIE_HORSE && stack.is(PlatformServices.get().registry().sinisterCarrot())) {
            replacement = EntityTypes.SKELETON_HORSE;
        } else {
            return InteractionResult.PASS;
        }

        var horse = (AbstractHorse) target;
        var owner = horse.getOwnerReference();
        if (!horse.isAlive() || player.isSpectator()
                || (owner != null && !player.getUUID().equals(owner.getUUID()))) return InteractionResult.FAIL;
        if (target.level().isClientSide()) return InteractionResult.CONSUME;
        if (!PlatformServices.get().entities().canConvert(target, replacement)) return InteractionResult.FAIL;
        return convertHorse(player, hand, horse,
                replacement.create(target.level(), EntitySpawnReason.CONVERSION), stack)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static boolean convertHorse(Player player, InteractionHand hand, AbstractHorse horse,
                                        AbstractHorse replacement, ItemStack itemstack) {
        if (replacement == null || !(horse.level() instanceof ServerLevel level)) return false;
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, horse.registryAccess());
        horse.saveWithoutId(output);
        transferBasicData(horse, replacement, output.buildResult());

        ItemStack armor = horse instanceof Horse ? horse.getBodyArmorItem().copy() : ItemStack.EMPTY;
        if (!armor.isEmpty()) replacement.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
        PlatformServices.get().entities().onConvert(horse, replacement);
        if (!level.addFreshEntity(replacement)) return false;

        player.swing(hand, SwingAnimation.DEFAULT, false);
        horse.playSound(SoundEvents.HORSE_DEATH, 0.8F, horse.getVoicePitch());
        horse.playSound(SoundEvents.ZOMBIE_INFECT, 0.8F, horse.getVoicePitch());
        spawnSneezeParticles(horse);
        if (!armor.isEmpty()) horse.spawnAtLocation(level, armor);
        horse.discard();
        consumeItem(player, itemstack);
        return true;
    }

    private static void convertRabbitToEvil(Player player, InteractionHand hand, Rabbit rabbit, ItemStack itemstack) {
        player.swing(hand, SwingAnimation.DEFAULT, false);
        rabbit.playSound(SoundEvents.RABBIT_ATTACK, 0.8F, rabbit.getVoicePitch());
        rabbit.playSound(SoundEvents.ZOMBIE_INFECT, 0.8F, rabbit.getVoicePitch());
        PlatformServices.get().entities().makeRabbitEvil(rabbit);
        consumeItem(player, itemstack);
    }

    /**
     * 旧实体 → 新实体的数据搬运：位置/朝向/自定义名/幼年态/拴绳 + load 完整 NBT（extras）。
     * 关键点：extras 先剔除 {@code UUID} 键再 load——26.1 saveWithoutId 会带出旧 UUID，
     * 原样 load 会让新实体撞 UUID 被丢弃（表现为"实体消失"）。仅服务端调用。
     */
    private static void transferBasicData(Mob oldMob, Mob newMob, CompoundTag extras) {
        if (oldMob.isLeashed()) {
            newMob.setLeashedTo(oldMob.getLeashHolder(), true);
        }
        newMob.setPos(oldMob.getX(), oldMob.getY(), oldMob.getZ());
        newMob.setYRot(oldMob.getYRot());
        newMob.setXRot(oldMob.getXRot());
        newMob.setNoAi(oldMob.isNoAi());
        if (oldMob instanceof AgeableMob ageable && newMob instanceof AgeableMob newAgeable) {
            newAgeable.setBaby(ageable.isBaby());
        }
        if (oldMob.hasCustomName()) {
            newMob.setCustomName(oldMob.getCustomName());
            newMob.setCustomNameVisible(oldMob.isCustomNameVisible());
        }
        // 26.1: Entity.saveWithoutId 会把旧实体的 UUID 一并写入，若原样 load，
        // 新实体会沿用旧实体的 UUID；而旧实体此时仍在世界里，PersistentEntitySectionManager
        // 会报 "UUID of added entity already exists" 并丢弃新实体，随后旧实体又被 discard，
        // 表现出来就是"喂完东西马消失了"。这里剔除 UUID，让新实体保留自己新建的 UUID。
        extras.remove("UUID");

        newMob.load(TagValueInput.create(ProblemReporter.DISCARDING, newMob.registryAccess(), extras));
        newMob.setPersistenceRequired();
    }

    private static void spawnSneezeParticles(Entity entity) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 6 + entity.level().getRandom().nextInt(5); i++) {
                serverLevel.sendParticles(ParticleTypes.SNEEZE, entity.getRandomX(1.0F), entity.getRandomY(), entity.getRandomZ(1.0F), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void consumeItem(Player player, ItemStack stack) {
        if (!player.isCreative()) {
            stack.shrink(1);
        }
    }
}
