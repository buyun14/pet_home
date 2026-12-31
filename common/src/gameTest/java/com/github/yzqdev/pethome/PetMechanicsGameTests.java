package com.github.yzqdev.pethome;

import com.github.yzqdev.pethome.enchantment.combat.ImpactProtection;
import com.github.yzqdev.pethome.pet.PetTicks;
import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.server.entity.ModifiedToBeTameable;
import com.github.yzqdev.pethome.server.item.DeedOfOwnershipItem;
import com.github.yzqdev.pethome.server.item.NetItem;
import com.github.yzqdev.pethome.util.IComandableMob;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.github.yzqdev.pethome.worldgen.PetshopStructurePoolElement;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** 两端共用的物品交互、附魔与战利品回归测试。 */
final class PetMechanicsGameTests {
    private static void enchant(Mob pet, ResourceKey<Enchantment> key, int level) {
        var enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchants.set(pet.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
        TameableUtils.addEnchant(pet, enchants.toImmutable());
    }

    private static void tame(Rabbit rabbit, Player owner) {
        var pet = (ModifiedToBeTameable) rabbit;
        pet.setTame(true);
        pet.setTameOwnerUUID(owner.getUUID());
    }

    private static void feed(BiConsumer<Player, Entity> use, Player player, Entity target, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        use.accept(player, target);
    }

    static void carrot(GameTestHelper helper, BiConsumer<Player, Entity> use) {
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var rabbit = helper.spawn(EntityTypes.RABBIT, 1, 1, 1);
        var carrots = new ItemStack(PlatformServices.get().registry().sinisterCarrot(), 4);
        feed(use, owner, rabbit, carrots);
        helper.assertTrue(rabbit.getVariant() != Rabbit.Variant.EVIL && carrots.getCount() == 4, "Wild rabbit");
        tame(rabbit, owner);
        var otherStack = carrots.copy();
        var ally = helper.makeMockPlayer(GameType.SURVIVAL);
        var board = helper.getLevel().getScoreboard();
        var team = board.addPlayerTeam("pet_home_ally");
        try {
            board.addPlayerToTeam(ally.getScoreboardName(), team);
            board.addPlayerToTeam(rabbit.getScoreboardName(), team);
            helper.assertTrue(rabbit.isAlliedTo(ally), "Test player is not allied to rabbit");
            feed(use, ally, rabbit, otherStack);
            helper.assertTrue(rabbit.getVariant() != Rabbit.Variant.EVIL && otherStack.getCount() == 4,
                    "Ally converted another player's rabbit");
        } finally {
            board.removePlayerTeam(team);
        }
        var normal = helper.spawn(EntityTypes.RABBIT, 0, 1, 1);
        tame(normal, owner);
        var single = carrots.copyWithCount(1);
        feed(use, owner, normal, single);
        helper.assertTrue(normal.getVariant() == Rabbit.Variant.EVIL && single.isEmpty(), "Normal conversion failed");
        enchant(rabbit, PHEnchantments.GLUTTONOUS, 1);
        rabbit.setHealth(2);
        ((IComandableMob) rabbit).setCommand(2);
        feed(use, owner, rabbit, carrots);
        helper.assertTrue(rabbit.getVariant() == Rabbit.Variant.EVIL && carrots.getCount() == 3
                && TameableUtils.isPetOf(owner, rabbit), "Gluttonous intercepted conversion");
        helper.assertTrue(rabbit.getHealth() == 2 && rabbit.getMaxHealth() == 30
                && ((IComandableMob) rabbit).getCommand() == 2, "Conversion changed health or command");
        feed(use, owner, rabbit, carrots);
        helper.assertTrue(carrots.getCount() == 3 && rabbit.getHealth() == 2, "Repeated conversion consumed food");
        var food = new ItemStack(Items.APPLE);
        feed(use, owner, rabbit, food);
        helper.assertTrue(food.isEmpty() && rabbit.getHealth() > 2, "Normal feeding failed");
        var horse = helper.spawn(EntityTypes.ZOMBIE_HORSE, 1, 1, 0);
        horse.setTamed(true);
        horse.setOwner(owner);
        feed(use, helper.makeMockPlayer(GameType.SURVIVAL), horse, otherStack);
        helper.assertTrue(horse.isAlive() && otherStack.getCount() == 4, "Non-owner converted zombie horse");
        feed(use, owner, horse, carrots);
        var skeletons = helper.getLevel().getEntitiesOfClass(SkeletonHorse.class, horse.getBoundingBox());
        helper.assertTrue(horse.isRemoved() && carrots.getCount() == 2 && skeletons.size() == 1
                && owner.getUUID().equals(TameableUtils.getOwnerUUIDOf(skeletons.getFirst())),
                "Skeleton horse conversion failed or lost owner");
        feed(use, owner, horse, carrots);
        helper.assertTrue(carrots.getCount() == 2, "Removed horse converted twice");
        helper.succeed();
    }

    static void ownership(GameTestHelper helper, BiConsumer<Player, Entity> use) {
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var ally = helper.makeMockPlayer(GameType.SURVIVAL);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(owner);
        var registry = PlatformServices.get().registry();
        var board = helper.getLevel().getScoreboard();
        var team = board.addPlayerTeam("pet_home_owner");
        try {
            board.addPlayerToTeam(ally.getScoreboardName(), team);
            board.addPlayerToTeam(owner.getScoreboardName(), team);
            board.addPlayerToTeam(wolf.getScoreboardName(), team);
            helper.assertTrue(wolf.isAlliedTo(ally) && owner.isAlliedTo(ally)
                    && !owner.getUUID().equals(ally.getUUID()), "Expected distinct allied players");
            var collar = new ItemStack(registry.collarTag());
            feed(use, ally, owner, collar);
            helper.assertTrue(!collar.isEmpty() && !TameableUtils.hasCollar(owner), "Player wore a collar");
            enchant(wolf, PHEnchantments.TOUGH, 2);
            feed(use, ally, wolf, collar);
            var stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            stored.set(wolf.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(PHEnchantments.AMPHIBIOUS), 1);
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
            feed(use, ally, wolf, book);
            helper.assertTrue(!collar.isEmpty() && !book.isEmpty()
                    && TameableUtils.getEnchantLevel(wolf, PHEnchantments.TOUGH) == 2,
                    "Ally replaced pet equipment");
            var deed = new ItemStack(registry.deedOfOwnership());
            feed(use, ally, wolf, deed);
            helper.assertTrue(!DeedOfOwnershipItem.isBound(deed), "Ally bound deed");
            var bell = new ItemStack(registry.freedomBell());
            feed(use, ally, wolf, bell);
            feed(use, ally, wolf, bell);
            helper.assertTrue(!bell.isEmpty() && TameableUtils.isPetOf(owner, wolf)
                    && !TameableUtils.isPetOf(ally, wolf), "Ally released pet");
            var arrow = helper.spawn(EntityTypes.ARROW, 0, 1, 1);
            arrow.setOwner(ally);
            helper.assertTrue(ImpactProtection.projectile(arrow, wolf), "Lost allied projectile protection");
            feed(use, owner, wolf, deed);
            helper.assertTrue(DeedOfOwnershipItem.isBound(deed), "Owner could not bind deed");
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            feed(use, ally, wolf, deed);
            helper.assertTrue(deed.isEmpty() && TameableUtils.isPetOf(ally, wolf)
                    && !TameableUtils.isPetOf(owner, wolf), "Authorized transfer failed");
        } finally {
            board.removePlayerTeam(team);
        }
        helper.succeed();
    }

    private static ExperienceOrb mergedOrb(GameTestHelper helper, Mob pet, int value, int count) {
        var level = helper.getLevel();
        var orb = new ExperienceOrb(level, pet.getX(), pet.getY(), pet.getZ(), value);
        // 读取原版已有存档格式，避免依赖随机合并或用待测访问器构造输入。
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        orb.saveWithoutId(output);
        var saved = output.buildResult();
        saved.putInt("Count", count);
        orb.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertTrue(level.addFreshEntity(orb), "Could not spawn merged orb");
        return orb;
    }

    static void experience(GameTestHelper helper) {
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        var orb = mergedOrb(helper, wolf, 3, 5);
        TameableUtils.xpTransfer(wolf);
        helper.assertTrue(!orb.isRemoved(), "Missing owner consumed XP");
        wolf.tame(owner);
        TameableUtils.xpTransfer(wolf);
        TameableUtils.xpTransfer(wolf);
        helper.assertTrue(orb.isRemoved() && owner.totalExperience == 15, "Expected 5 x 3 XP exactly once");

        var healing = mergedOrb(helper, wolf, 3, 5);
        wolf.setHealth(wolf.getMaxHealth() - 6);
        TameableUtils.absorbExpOrbs(wolf);
        helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth() && !healing.isRemoved(),
                "Whole units should remain in the original orb");
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, wolf.registryAccess());
        healing.saveWithoutId(output);
        helper.assertTrue(output.buildResult().getIntOr("Count", 0) == 3 && healing.getValue() == 3,
                "Wrong saved remainder after healing");
        wolf.setHealth(wolf.getMaxHealth() - 3.5F);
        TameableUtils.absorbExpOrbs(wolf);
        TameableUtils.absorbExpOrbs(wolf);
        helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), "Partial unit failed to heal");
        TameableUtils.xpTransfer(wolf);
        helper.assertTrue(owner.totalExperience == 20, "Expected 5 XP left after healing 6 + 3.5 HP");

        var small = mergedOrb(helper, wolf, 1, 2);
        wolf.setHealth(wolf.getMaxHealth() - 4);
        TameableUtils.absorbExpOrbs(wolf);
        helper.assertTrue(small.isRemoved() && wolf.getHealth() == wolf.getMaxHealth() - 2,
                "Insufficient XP should heal exactly two HP");
        helper.succeed();
    }

    static void shield(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        enchant(wolf, PHEnchantments.BLAZING_PROTECTION, 3);
        // 只推进附魔逻辑，不依赖测试服墙钟时间或实际帧率。
        for (int i = 0; i < 1300; i++) PetTicks.beforeMobTick(wolf);
        helper.assertTrue(TameableUtils.getBlazingProtectionBars(wolf) == 6 && !wolf.fireImmune(),
                "Level III capacity or fire immunity changed");
        var attacker = helper.spawn(EntityTypes.HUSK, 1, 1, 0);
        float health = wolf.getHealth();
        wolf.hurtServer(helper.getLevel(), attacker.damageSources().mobAttack(attacker), 2);
        helper.assertTrue(wolf.getHealth() == health && TameableUtils.getBlazingProtectionBars(wolf) == 5
                && TameableUtils.getBlazingProtectionCooldown(wolf) == 600 && attacker.isOnFire(),
                "Melee shield response failed");
        for (int i = 0; i < 600; i++) PetTicks.beforeMobTick(wolf);
        helper.assertTrue(TameableUtils.getBlazingProtectionBars(wolf) == 5, "Recharged early");
        PetTicks.beforeMobTick(wolf);
        helper.assertTrue(TameableUtils.getBlazingProtectionBars(wolf) == 6
                && TameableUtils.getBlazingProtectionCooldown(wolf) == 200, "Did not recharge");
        helper.succeed();
    }

    static void counterattack(GameTestHelper helper) {
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        var attacker = helper.spawn(EntityTypes.HUSK, 1, 1, 0);
        var arrow = helper.spawn(EntityTypes.ARROW, 0, 1, 1);
        arrow.setOwner(attacker);
        arrow.setDeltaMovement(1, 0, 0);
        enchant(wolf, PHEnchantments.DEFLECTION, 1);
        helper.assertTrue(ImpactProtection.projectile(arrow, wolf) && arrow.getDeltaMovement().x < 0,
                "Deflection failed to reverse arrow");
        var hit = attacker.damageSources().mobAttack(attacker);
        float health = wolf.getHealth();
        wolf.hurtServer(helper.getLevel(), hit, 4);
        helper.assertTrue(wolf.getHealth() < health, "Deflection prevented melee damage");

        var second = helper.spawn(EntityTypes.WOLF, 0, 1, 0);
        second.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        enchant(second, PHEnchantments.PARALYSIS, 1);
        second.hurtServer(helper.getLevel(), hit, 4);
        for (var effect : java.util.List.of(MobEffects.SLOWNESS, MobEffects.MINING_FATIGUE, MobEffects.WEAKNESS)) {
            var applied = attacker.getEffect(effect);
            helper.assertTrue(applied != null && applied.getDuration() == 20, "Missing paralysis effect " + effect);
        }
        helper.succeed();
    }

    static void share(GameTestHelper helper) {
        // 将受击位置与其他并行测试垂直隔开，避免范围伤害影响它们的实体。
        var level = helper.getLevel();
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var control = helper.spawn(EntityTypes.WOLF, 1, 1, 0);
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        var first = helper.spawn(EntityTypes.SKELETON, 0, 1, 0);
        var second = helper.spawn(EntityTypes.SKELETON, 0, 1, 1);
        var subjects = java.util.List.of(control, wolf, first, second);
        try {
            for (var entity : subjects) entity.setPos(entity.position().add(0, 48, 0));
            control.tame(owner);
            wolf.tame(owner);
            enchant(wolf, PHEnchantments.SHARE, 1);
            var source = first.damageSources().mobAttack(first);
            float original = first.getHealth();
            control.hurtServer(level, source, 10);
            wolf.hurtServer(level, source, 10);
            helper.assertTrue(control.getHealth() < control.getMaxHealth() && control.getHealth() == wolf.getHealth(),
                    "Share changed incoming damage");
            helper.assertTrue(first.getHealth() == original - 3 && second.getHealth() == original - 3,
                    "Share damage: " + first.getHealth() + ", " + second.getHealth());
        } finally {
            subjects.forEach(Entity::discard);
        }
        helper.succeed();
    }

    static void blight(GameTestHelper helper) {
        var level = helper.getLevel();
        var wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
        wolf.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        enchant(wolf, PHEnchantments.BLIGHT_CURSE, 1);
        var center = wolf.blockPosition();
        var floor = BlockPos.betweenClosedStream(center.offset(-1, -1, -1), center.offset(1, -1, 1))
                .map(BlockPos::immutable).toList();
        var rules = level.getGameRules();
        boolean original = rules.get(GameRules.MOB_GRIEFING);
        try {
            rules.set(GameRules.MOB_GRIEFING, false, level.getServer());
            wolf.tickCount = Math.floorMod(-wolf.getId(), 200) + 200;
            wolf.getRandom().setSeed(42L);
            for (var pos : floor) level.setBlockAndUpdate(pos, Blocks.ROOTED_DIRT.defaultBlockState());
            PetTicks.beforeMobTick(wolf);
            helper.assertTrue(floor.stream().allMatch(p -> level.getBlockState(p).is(Blocks.ROOTED_DIRT)),
                    "Blight ignored mob_griefing");
            rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
            boolean reachedLimit = false;
            for (int i = 0; i < 30; i++) {
                for (var pos : floor) level.setBlockAndUpdate(pos, Blocks.ROOTED_DIRT.defaultBlockState());
                wolf.tickCount += 200;
                PetTicks.beforeMobTick(wolf);
                long changed = floor.stream().filter(p -> !level.getBlockState(p).is(Blocks.ROOTED_DIRT)).count();
                helper.assertTrue(changed <= 3, "Blight exceeded per-cycle limit");
                reachedLimit |= changed == 3;
            }
            helper.assertTrue(reachedLimit, "Blight never reached three blocks");
            checkBlightSoil(helper, wolf);
        } finally {
            rules.set(GameRules.MOB_GRIEFING, original, level.getServer());
        }
        helper.succeed();
    }

    private static void checkBlightSoil(GameTestHelper helper, Mob wolf) {
        var level = helper.getLevel();
        var center = wolf.blockPosition();
        var floor = BlockPos.betweenClosedStream(center.offset(-1, -1, -1), center.offset(1, -1, 1))
                .map(BlockPos::immutable).toList();
        for (var pos : floor) {
            var soil = switch (pos.getX() - center.getX()) {
                case -1 -> Blocks.FARMLAND;
                case 0 -> Blocks.ROOTED_DIRT;
                default -> Blocks.GRASS_BLOCK;
            };
            level.setBlockAndUpdate(pos, soil.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Blocks.DANDELION.defaultBlockState());
        }
        // 从触发前一刻开始，随后只取每个 200 刻周期的触发点。
        wolf.tickCount = Math.floorMod(-wolf.getId(), 200) + 199;
        PetTicks.beforeMobTick(wolf);
        helper.assertTrue(floor.stream().allMatch(p -> level.getBlockState(p.above()).is(Blocks.DANDELION)),
                "Blight fired outside its interval");
        wolf.getRandom().setSeed(42L);
        for (int i = 0; i < 30; i++) {
            wolf.tickCount += i == 0 ? 1 : 200;
            PetTicks.beforeMobTick(wolf);
        }
        helper.assertTrue(level.isEmptyBlock(center.offset(1, 1, 0)), "Flowers survived");
        for (int dx : new int[]{-1, 0, 1}) {
            var soil = level.getBlockState(center.offset(dx, -1, 0));
            helper.assertTrue(dx == 1 ? soil.is(Blocks.GRASS_BLOCK)
                    : soil.is(Blocks.DIRT) || soil.is(Blocks.COARSE_DIRT), "Unexpected soil at " + dx);
        }
    }

    /** 验证载入后的表能实际产出目标物品。固定种子，只测可达性。 */
    static void loot(GameTestHelper helper) {
        var level = helper.getLevel();
        var tables = level.getServer().reloadableRegistries();
        var mansion = tables.getLootTable(BuiltInLootTables.WOODLAND_MANSION);
        var fortress = tables.getLootTable(BuiltInLootTables.NETHER_BRIDGE);
        var shop = tables.getLootTable(PetshopStructurePoolElement.PET_LOOT_TABLE);
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        var shield = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(PHEnchantments.BLAZING_PROTECTION);
        var carrot = PlatformServices.get().registry().sinisterCarrot();
        boolean mansionCarrot = false, shopCarrot = false, shieldBook = false;
        for (long seed = 1; seed <= 256 && !(mansionCarrot && shopCarrot && shieldBook); seed++) {
            mansionCarrot |= mansion.getRandomItems(params, seed).stream().anyMatch(stack -> stack.is(carrot));
            shopCarrot |= shop.getRandomItems(params, seed).stream().anyMatch(stack -> stack.is(carrot));
            shieldBook |= fortress.getRandomItems(params, seed).stream().anyMatch(stack ->
                    stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(shield) > 0);
        }
        helper.assertTrue(mansionCarrot, "No sinister carrot in woodland mansion");
        helper.assertTrue(shopCarrot, "No sinister carrot in pet shop");
        helper.assertTrue(shieldBook, "No blazing protection book in nether fortress");
        helper.succeed();
    }

    /** 只在隔离测试服构造，不向世界生成实体。清单只表示类型门槛。 */
    static void capture(GameTestHelper helper) {
        var eligible = new TreeSet<String>();
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals("minecraft") || NetItem.isBlacklisted(type)) continue;
            Entity entity = type.create(helper.getLevel(), EntitySpawnReason.EVENT);
            if (entity != null && NetItem.canCatchMob(entity)) eligible.add(id.getPath());
        }
        helper.assertTrue(eligible.contains("wolf") && !eligible.contains("zombie")
                && NetItem.isBlacklisted(EntityTypes.PLAYER), "Expected default capture policy");
        PHConstants.LOG.info("Pet Home capture candidates = {}", String.join(",", eligible));
        helper.succeed();
    }
}
