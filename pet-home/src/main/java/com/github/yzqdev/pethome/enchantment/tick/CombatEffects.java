package com.github.yzqdev.pethome.enchantment.tick;

import com.github.yzqdev.pethome.ClientHooks;
import com.github.yzqdev.pethome.util.TameableUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.stream.Collectors;

/** 主动攻击与经验恢复。 */
public final class CombatEffects {
    private CombatEffects() {}

    public static void sonicBoom(Mob pet, int level) {
        if (pet.tickCount % 200 != 0 || pet.level().isClientSide()) return;
        var beingAttacked = pet.getTarget();
        // 200 tick 冷却判断前置，范围查询只在真正触发的 tick 做（原先每 tick 白做查询）
        if (beingAttacked != null) {
            if (pet.closerThan(beingAttacked, 10.0, 20.0) || TameableUtils.getNearbyMobs(pet, 10).size() > 3) {
                performSonicBook(pet, beingAttacked, (ServerLevel) pet.level());
            }
        }
    }

    /** 暗影手状态机：服务端推进出拳进度并造成伤害（目标从主人仇恨继承，玩家/驯服动物不可为目标）；客户端只把进度写入本地 {@code ClientHooks.updateShadowHands} 供渲染插值。 */
    public static void shadowHands(Mob mob, int level) {
        if (mob.level().isClientSide()) {
            // 渲染插值用的上一 tick 数据只在客户端本地维护；原先服务端也写这个客户端 Map，
            // 专用服务器上无人消费且实体卸载后不清理（内存泄漏）
            ClientHooks.get().updateShadowHands(mob, TameableUtils.getShadowPunchTimes(mob));
            return;
        }

        var targetEntity = TameableUtils.getPetAttackTarget(mob);
        Entity punching = ((targetEntity instanceof Player) || (targetEntity instanceof TamableAnimal)) ? null : targetEntity;
        int[] punchProgress = TameableUtils.getShadowPunchTimes(mob);

        if (punching != null && punching.isAlive() && mob.hasLineOfSight(punching) && mob.distanceTo(punching) < 16) {
            int[] striking = TameableUtils.getShadowPunchStriking(mob);
            if (punchProgress.length < level || striking.length < level) {
                int[] clean = new int[level];
                TameableUtils.setShadowPunchState(mob, 0, clean, clean);
            } else {
                int cooldown = TameableUtils.getShadowPunchCooldown(mob);
                if (cooldown <= 0) {
                    boolean flag = false;
                    int start = level == 1 ? 0 : mob.getRandom().nextInt(level - 1);
                    for (int i = start; i < level; i++) {
                        if (striking[i] == 0) {
                            striking[i] = 1;
                            flag = true;
                            break;
                        }
                    }
                    if (flag) cooldown = 5;
                } else {
                    cooldown--;
                }
                for (int i = 0; i < Math.min(level, Math.min(striking.length, punchProgress.length)); i++) {
                    if (striking[i] != 0) {
                        if (punchProgress[i] < 10) {
                            punchProgress[i]++;
                        } else {
                            if (punching.level() instanceof ServerLevel punchLevel) {
                                punching.hurtServer(punchLevel, punching.damageSources().mobAttack(mob), Mth.clamp(level, 2, 4));
                            }
                            striking[i] = 0;
                        }
                    }
                    if (striking[i] == 0 && punchProgress[i] > 0) punchProgress[i]--;
                }
                TameableUtils.setShadowPunchState(mob, cooldown, punchProgress, striking);
            }
        } else {
            // 目标失效处理逻辑（含被过滤的目标——玩家/驯服动物不允许作为暗影之手目标，也要回缩并清除）。
            // 收拳递减必须无条件执行：目标实体被移除后 getPetAttackTarget 返回 null，若把递减放在
            // targetEntity!=null 里，打死敌人（实体消失）后 punch 卡在当前值，对应手永久保持握拳姿态
            boolean flag = true;
            for (int i = 0; i < Math.min(level, punchProgress.length); i++) {
                if (punchProgress[i] > 0) {
                    punchProgress[i]--;
                    flag = false;
                }
            }
            if (!flag || targetEntity != null) {
                TameableUtils.setShadowPunchState(mob, TameableUtils.getShadowPunchCooldown(mob),
                        punchProgress, new int[level]);
            }
            // 寻找新目标
            Entity punchingTarget = mob.getTarget();
            if (punchingTarget == null && TameableUtils.getOwnerOf(mob) instanceof LivingEntity owner) {
                if (owner.getLastHurtByMob() != null && owner.getLastHurtByMob().isAlive() && !TameableUtils.hasSameOwnerAs(mob, owner.getLastHurtByMob())) {
                    punchingTarget = owner.getLastHurtByMob();
                } else if (owner.getLastHurtMob() != null && owner.getLastHurtMob().isAlive() && !TameableUtils.hasSameOwnerAs(mob, owner.getLastHurtMob())) {
                    punchingTarget = owner.getLastHurtMob();
                }
            }
            if (punchingTarget != null && punchingTarget.isAlive()) {
                TameableUtils.setPetAttackTarget(mob, punchingTarget.getId());
            } else if (flag) {
                TameableUtils.setPetAttackTarget(mob, -1);
            }
        }
    }

    public static void rejuvenation(Mob pet, int level) {
        absorbExpOrbs(pet);
    }

    public static void performSonicBook(LivingEntity maid, LivingEntity monster, ServerLevel serverLevel) {
        var livings = TameableUtils.getNearbyMobs(maid, 5.0).stream().filter(i -> i instanceof Enemy).collect(Collectors.toSet());
        if (livings.size() > 3) {
            for (var enemy : livings) {
                sonicBoomAttack(maid, enemy, serverLevel);
            }
        } else {
            sonicBoomAttack(maid, monster, serverLevel);
        }
    }

    public static void sonicBoomAttack(LivingEntity maid, LivingEntity monster, ServerLevel serverLevel) {

        Vec3 vec3 = maid.position().add(maid.getAttachments().get(EntityAttachment.WARDEN_CHEST, 0, maid.getYRot()));
        Vec3 vec32 = monster.getEyePosition().subtract(vec3);
        Vec3 vec33 = vec32.normalize();
        int i = Mth.floor(vec32.length()) + 7;

        for (int j = 1; j < i; j++) {
            Vec3 vec34 = vec3.add(vec33.scale(j));
            serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, vec34.x, vec34.y, vec34.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        maid.playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
        if (monster.hurtServer(serverLevel, serverLevel.damageSources().sonicBoom(maid), 10.0F)) {
            double d = 0.5 * (1.0 - monster.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            double e = 2.5 * (1.0 - monster.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            monster.push(vec33.x() * e, vec33.y() * d, vec33.z() * e);
        }
    }

    public static void absorbExpOrbs(LivingEntity living) {
        if (living.getHealth() < living.getMaxHealth() && !living.level().isClientSide()) {
            for (ExperienceOrb experienceorb : living.level().getEntitiesOfClass(ExperienceOrb.class, living.getBoundingBox().inflate(3D))) {
                if (living.getHealth() >= living.getMaxHealth()) {
                    break;
                }
                Vec3 vec3 = new Vec3(living.getX() - experienceorb.getX(), living.getY() + (double) living.getEyeHeight() / 2.0D - experienceorb.getY(), living.getZ() - experienceorb.getZ());
                double d0 = vec3.lengthSqr();
                if (d0 < 2.0D) {
                    if (!living.isDeadOrDying()) {

                        float h = living.getHealth() + experienceorb.getValue();
                        living.setHealth(h);

                        if (h - living.getMaxHealth() > 0) {
                            // 26.1: ExperienceOrb#setValue 已私有，改为用剩余经验重建经验球
                            int leftover = (int) Math.floor(h - living.getMaxHealth());
                            experienceorb.discard();
                            if (leftover > 0 && living.level() instanceof ServerLevel serverLevel) {
                                serverLevel.addFreshEntity(new ExperienceOrb(living.level(), experienceorb.getX(), experienceorb.getY(), experienceorb.getZ(), leftover));
                            }
                            break;
                        } else {
                            experienceorb.discard();
                        }
                    }

                }
                if (d0 < 64.0D) {
                    double d1 = 1.0D - Math.sqrt(d0) / 8.0D;
                    experienceorb.setDeltaMovement(experienceorb.getDeltaMovement().add(vec3.normalize().scale(d1 * d1 * 0.5D)));
                }
            }
        }
    }
}
