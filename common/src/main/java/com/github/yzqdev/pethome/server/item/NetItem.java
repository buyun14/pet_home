package com.github.yzqdev.pethome.server.item;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.pet.PetResidence;
import com.github.yzqdev.pethome.lang.LangDefinition;
import com.github.yzqdev.pethome.server.entity.NetEntity;
import com.github.yzqdev.pethome.util.ItemMobTooltip;
import com.github.yzqdev.pethome.util.TameableUtils;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * 捕网物品（{@code type} 区分空网 {@code EMPTY} 与装了实体的网 {@code HAS_MOB}，是两个注册物品）。
 * 空网右键生物：canCatchMob 校验后把完整实体 NBT 存进 {@code ENTITY_HOLDER} 组件并 discard 原实体；
 * 有内容的网 useOn 在方块上方重建实体；抓到的实体不可再被抓（一网一物）。
 */
public class NetItem extends Item {

    private final Type type;

    public NetItem(Type type, Properties properties) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    /** 放出实体：仅服务端；在点击方块正上方生成存档实体并清空网内容（创造模式换回空网）。 */
    @Override
    @Nonnull
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        if (player == null) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        if (!containsEntity(stack)) return InteractionResult.FAIL;
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!releaseAt(stack, world, context.getClickedPos())) return InteractionResult.FAIL;
        stack.shrink(1);
        if (player.isCreative()) {
            player.setItemInHand(context.getHand(), new ItemStack(PlatformServices.get().registry().netItem()));
        }

        return InteractionResult.SUCCESS;
    }

    /** 手持和发射器共用。仅在实体成功加入世界后才允许消耗生物球。 */
    public static boolean releaseAt(ItemStack stack, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !containsEntity(stack)) return false;
        Entity entity = getEntityFromStack(stack, server, true);
        if (entity == null || server.getEntityInAnyDimension(entity.getUUID()) != null) return false;
        if (entity instanceof LivingEntity pet && TameableUtils.isTamed(pet)) PetResidence.stay(pet);
        entity.snapTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0);
        return server.addFreshEntity(entity);
    }

    /** 只制作带有完整实体数据的生物球。调用方负责在交付成功后移除原实体。 */
    public static ItemStack prepareCapture(@Nullable Player player, Entity target) {
        if (player == null || player.level().isClientSide() || player.level() != target.level()
                || !target.isAlive() || !canCatchMob(target) || !canCaptureBy(player, target)) {
            return ItemStack.EMPTY;
        }
        PetLifecycleService.beforeCapture(target);
        CompoundTag nbt = getNBTfromEntity(target);
        if (nbt == null) return ItemStack.EMPTY;
        ItemStack filled = new ItemStack(PlatformServices.get().registry().filledNet());
        filled.set(PlatformServices.get().registry().entityHolder(), nbt);
        return filled;
    }

    public static boolean captureEntity(Player player, InteractionHand hand, Entity target, ItemStack itemstack) {
        if (player.getItemInHand(hand) != itemstack || !itemstack.is(PlatformServices.get().registry().netItem())
                || containsEntity(itemstack)) return false;
        ItemStack filled = prepareCapture(player, target);
        if (filled.isEmpty()) return false;

        // 捕网不可堆叠，直接替换原槽位，背包已满也无需生成掉落物。
        player.swing(hand, SwingAnimation.DEFAULT, false);
        player.setItemInHand(hand, filled);
        if (target instanceof LivingEntity pet) {
            PetLifecycleService.onPetCapturedByNet(pet, player);
        }
        target.discard();
        player.getCooldowns().addCooldown(itemstack, 5);
        return true;
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (this.type == Type.EMPTY) {
            return captureEntity(player, hand, target, stack) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    /** 装了实体的网作为掉落物的逐 tick 更新：常亮 + 免疫（防被烧毁/炸毁丢实体），掉出世界底部时悬停在 minY 不消失。 */
    public static void protectDroppedNet(ItemStack stack, ItemEntity entity) {
        if (!entity.isCurrentlyGlowing()) {
            entity.setGlowingTag(true);
        }
        if (!entity.isInvulnerable()) {
            entity.setPermanentlyInvulnerable(true);
        }
        if (containsEntity(stack) && entity.getAge() != -32768) {
            // A captured pet must never be lost to the normal five-minute item despawn timer.
            entity.setUnlimitedLifetime();
        }
        Vec3 position = entity.position();
        int minY = entity.level().getMinY();
        if (position.y < minY) {
            entity.setNoGravity(true);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.setPos(position.x, minY, position.z);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltip, Consumer<Component> builder, TooltipFlag tooltipFlag) {

        if (type == Type.HAS_MOB) {
            if (containsEntity(stack)) {
                CompoundTag holder = getEntityData(stack);
                String id = holder.getStringOr("id", "");
                builder.accept(resolveEntityName(id));
                builder.accept(Component.translatable(LangDefinition.health_text)
                        .append(": " + String.format("%.1f", (holder.getDoubleOr("Health", 0.0)))));
            }
        } else {
            super.appendHoverText(stack, context, tooltip, builder, tooltipFlag);
            builder.accept(Component.translatable(LangDefinition.net_launcher_default_only_tamable).withStyle(ChatFormatting.GRAY));
        }

    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (this.type == Type.EMPTY) {
            return Optional.empty();

        } else {
            if (stack.has(PlatformServices.get().registry().entityHolder())) {
                var tag = stack.get(PlatformServices.get().registry().entityHolder());
                return Optional.of(new ItemMobTooltip(tag));
            } else {
                return Optional.empty();
            }

        }
    }

    public static Component getNameFromStoredEntity(ItemStack stack) {
        CompoundTag holder = getEntityData(stack);
        // 26.3 的自定义名称是原生 NBT 组件，可能包含样式或翻译键。
        return holder.read("CustomName", ComponentSerialization.CODEC)
                .orElseGet(() -> resolveEntityName(getEntityID(holder)).copy().withStyle(ChatFormatting.AQUA));
    }

    private static Component resolveEntityName(String rawId) {
        Identifier id = Identifier.tryParse(rawId);
        if (id != null) {
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (type.isPresent()) {
                return type.get().getDescription();
            }
        }
        return Component.literal(rawId);
    }

    @Override
    @Nonnull
    public Component getName(@Nonnull ItemStack stack) {
        Component nameC = super.getName(stack);
        if (!containsEntity(stack)) {
            return nameC;
        } else {

            return nameC.copy()
                    .append(" (")
                    .append(getNameFromStoredEntity(stack))
                    .append(")");
        }
    }

    public NetEntity createNet(Level worldIn, LivingEntity shooter, ItemStack stack) {
        NetEntity net = new NetEntity(shooter.getX(), shooter.getY() + 1.25, shooter.getZ(), worldIn, stack);
        net.setOwner(shooter);
        return net;
    }

    // 辅助方法

    public static boolean containsEntity(ItemStack stack) {
        return stack != null && stack.has(PlatformServices.get().registry().entityHolder());
    }

    public static CompoundTag getEntityData(ItemStack stack) {
        return containsEntity(stack) ? stack.get(PlatformServices.get().registry().entityHolder()) : new CompoundTag();
    }

    public static String getEntityID(CompoundTag nbt) {
        return nbt.getStringOr("id", "");
    }

    public static boolean isBlacklisted(EntityType<?> type) {
        return type == EntityTypes.PLAYER || PlatformServices.get().config().mobcatcherBlackList().contains(type);
    }

    /**
     * 是否允许玩家 {@code player} 抓捕 {@code livingEntity}：未被驯服的目标人人可抓；
     * 已驯服目标只允许其主人抓捕，避免用网带走其他玩家的宠物。
     */
    public static boolean canCaptureBy(Player player, Entity livingEntity) {
        if (player == null || livingEntity == null || livingEntity instanceof Player) {
            return false;
        }
        UUID owner = TameableUtils.getOwnerUUIDOf(livingEntity);
        if (owner == null && livingEntity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
            owner = ownable.getOwnerReference().getUUID();
        }
        // Untamed/wild targets have no owner and may be captured by anyone; owned targets only by their owner.
        return owner == null || owner.equals(player.getUUID());
    }

    /** 抓捕资格：玩家永不可抓；{@code mobcatcherOnlyTamableAnimal} 开启时仅可驯服/有主实体可抓，关闭时仅黑名单排除。 */
    public static boolean canCatchMob(Entity livingEntity) {
        var type = livingEntity.getType();
        if (PlatformServices.get().config().mobcatcherOnlyTamableAnimal()) {
            return !isBlacklisted(type)
                    && (TameableUtils.couldBeTamed(livingEntity) || livingEntity instanceof OwnableEntity);
        } else {
            return !isBlacklisted(type);
        }
    }

    /** 从 NBT 构造实体（{@code withInfo} 时 load 完整数据，恢复血量/驯服状态等）；类型未知返回 {@code null}。 */
    @Nullable
    public static Entity getEntityFromNBT(CompoundTag nbt, Level world, boolean withInfo) {
        Identifier id = Identifier.tryParse(getEntityID(nbt));
        if (id == null) {
            return null;
        }
        Entity entity = BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .map(type -> type.create(world, EntitySpawnReason.COMMAND))
                .orElse(null);
        if (withInfo && entity != null) {
            var tagValue = TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), nbt);
            entity.load(tagValue);
        }
        return entity;
    }

    @Nullable
    public static Entity getEntityFromStack(ItemStack stack, Level world, boolean withInfo) {
        return containsEntity(stack) ? getEntityFromNBT(getEntityData(stack), world, withInfo) : null;
    }

    /**
     * 序列化实体为完整 NBT（带 UUID/位置，放出时原样恢复）。
     * 使用 {@code saveAsPassenger} 绕过原版“骑乘中的实体不保存”的规则，否则捕获骑乘目标会得到空标签并丢失宠物。
     *
     * @return 序列化失败时返回 {@code null}，调用方不得丢弃原实体
     */
    @Nullable
    public static CompoundTag getNBTfromEntity(Entity entity) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(entity.problemPath(), com.github.yzqdev.pethome.PHConstants.LOG)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
            if (!entity.saveAsPassenger(output)) {
                return null;
            }
            CompoundTag result = output.buildResult();
            return result.isEmpty() ? null : result;
        }
    }
}
