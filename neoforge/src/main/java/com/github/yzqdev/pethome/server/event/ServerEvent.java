package com.github.yzqdev.pethome.server.event;

import com.github.yzqdev.pethome.PetHomeConfig;
import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.compass.CompassService;
import com.github.yzqdev.pethome.enchantment.tick.ExperienceTransfer;
import com.github.yzqdev.pethome.enchantment.tick.TetheredTeleport;
import com.github.yzqdev.pethome.interaction.OwnershipItems;
import com.github.yzqdev.pethome.pet.lifecycle.PetLifecycleService;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import com.github.yzqdev.pethome.recall.PetRecallService;
import com.github.yzqdev.pethome.registry.PHEnchantments;
import com.github.yzqdev.pethome.registry.PHItemRegistry;
import com.github.yzqdev.pethome.server.block.PetBedBlock;
import com.github.yzqdev.pethome.server.block.PetBedBlockEntity;
import com.github.yzqdev.pethome.server.entity.*;
import com.github.yzqdev.pethome.server.misc.CollarTickTracker;
import com.github.yzqdev.pethome.util.TameableUtils;
import com.github.yzqdev.pethome.worldgen.PetshopStructurePoolElement;
import com.github.yzqdev.pethome.worldgen.VillageHouseManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import com.github.yzqdev.pethome.platform.PlatformServices;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

/**
 * @author yzqde
 * @date time 2025/1/9 9:47
 * @modified By:
 */

@EventBusSubscriber(modid = PetHomeMod.MODID)
public class ServerEvent {
    /** 有宠物床的宠物死亡不掉落战利品（物品将由复活实体重新拥有），取消掉落事件。 */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (TameableUtils.isTamed(event.getEntity()) && TameableUtils.getPetBedPos(event.getEntity()) != null) {

            event.setCanceled(true);
        }
    }

    /** 服务器启动：注入村庄宠物店房屋到结构池，并在主线程预热宠物店刷怪列表（worldgen worker 线程会读）。 */
    @SubscribeEvent
    public static void serverStart(ServerAboutToStartEvent event) {
        RegistryAccess registryAccess = event.getServer().registryAccess();
        VillageHouseManager.addAllHouses(registryAccess);
        PetshopStructurePoolElement.preloadMobLists();
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        TetheredTeleport.clear();
        CollarTickTracker.clear();
        OwnershipItems.clearPendingReleases();
    }

    /** 各维度处理本地玩家，跨维度队列只在主世界处理一次。 */
    @SubscribeEvent
    public static void onServerTick(LevelTickEvent.Post tick) {
        if (!(tick.getLevel() instanceof ServerLevel level)) return;
        CollarTickTracker.tick(level);
        long time = level.getGameTime();
        if (level.dimension() == Level.OVERWORLD && time % ChunkLoader.REFRESH_INTERVAL == 0) {
            PetRecallService.processRecallQueue(level.getServer(), time, CompassService::refresh);
        }
        if (time % 10 != 0) return;
        ExperienceTransfer.tick(level);
        if (level.dimension() == Level.OVERWORLD) TetheredTeleport.tick();
    }

    /** 玩家换维度：把 20 格内 tethered_teleport 且可跟传的宠物带走（跨维度入 跟随队列）。 */
    @SubscribeEvent
    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!event.isCanceled()) {
            if (event.getEntity().level() instanceof ServerLevel serverLevel && event.getEntity() instanceof Player && event.getDimension() != serverLevel.dimension()) {
                MinecraftServer server = serverLevel.getServer();
                Level toLevel = server.getLevel(event.getDimension());
                if (toLevel != null) {
                    TetheredTeleport.teleportNearbyPets((Player) event.getEntity(), event.getEntity().position(), event.getEntity().position(), event.getEntity().level(), toLevel);
                }
            }
        }
    }

    /** 玩家同维度传送（末影珍珠等）：同上筛选 20 格内可跟传宠物，落点窒息上探 + PORTAL 票据防未加载。 */
    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer) {
            TetheredTeleport.teleportNearbyPets((Player) event.getEntity(), event.getPrev(), event.getTarget(), event.getEntity().level(), event.getEntity().level());
        }
    }

    /** 玩家主动下巨泡时阻止下潜取消（泡未破前骑乘者无法自行脱离）；破泡导致的下客走 ejectPassengers 不受影响。 */
    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getEntityBeingMounted() instanceof GiantBubbleEntity && event.isDismounting() && event.getEntityBeingMounted().isAlive()) {
            event.setCanceled(true);
        }
    }

    /**
     * 实体进入世界（仅服务端）：① 罗盘档案更新（区块加载/维度切换/宠物床复活，复活实体带原 PetId 重新绑定）；
     * ② health_boost 宠物用安全血量恢复血上限；③ 已驯服实体 join 时清除其全部迷途灯笼请求。
     */
    @SubscribeEvent
    public static void onEntityJoinWorldEvent(EntityJoinLevelEvent event) {

        if (!(event.getEntity() instanceof LivingEntity pet)) return;
        PetLifecycleService.onJoin(pet);
        if (TameableUtils.couldBeTamed(pet) && TameableUtils.hasEnchant(pet, PHEnchantments.HEALTH_BOOST)) {
            pet.setHealth((float) Math.max(pet.getHealth(), TameableUtils.getSafePetHealth(pet)));
        }
    }

    @SubscribeEvent
    public static void onEntityLeaveWorld(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof LivingEntity pet)) return;
        PetLifecycleService.onLeave(pet);
        if (TameableUtils.couldBeTamed(pet) && TameableUtils.hasEnchant(pet, PHEnchantments.HEALTH_BOOST)) {
            TameableUtils.setSafePetHealth(pet, pet.getHealth());
        }
    }

    @SubscribeEvent
    public static void onLivingDie(LivingDeathEvent event) {
        LivingEntity pet = event.getEntity();
        if (!(pet.level() instanceof ServerLevel level) || !TameableUtils.isTamed(pet)) return;
        PetLifecycleService.onPetDeath(pet);
        if (!(pet instanceof TamableAnimal) && level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES)
                && TameableUtils.getOwnerOf(pet) instanceof ServerPlayer owner) {
            owner.sendSystemMessage(pet.getCombatTracker().getDeathMessage());
        }
    }

    /** 宠物床被拆：清掉本床的全部复活请求（发 goodbye 消息）并重绑周边 10 格宠物的床绑定。 */
    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        if (event.getState().getBlock() instanceof PetBedBlock) {
            if (event.getLevel().getBlockEntity(event.getPos()) instanceof PetBedBlockEntity petBedBlockEntity) {
                petBedBlockEntity.removeAllRequestsFor(event.getPlayer());
                petBedBlockEntity.resetBedsForNearbyPets();
            }
        }
    }

    /** 苹果掉落物到期消失时按概率（0.1×数量）变烂苹果（rottenApple 配置开启才生效），并续命 10 tick。 */
    @SubscribeEvent
    public static void onItemDespawnEvent(ItemExpireEvent event) {
        if (event.getEntity().getItem().getItem() == Items.APPLE && PetHomeConfig.rottenApple) {
            if (event.getEntity().getRandom().nextFloat() < 0.1F * event.getEntity().getItem().getCount()) {
                event.getEntity().getItem().shrink(1);
                event.setExtraLife(10);
                ItemEntity rotten = new ItemEntity(event.getEntity().level(), event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), new ItemStack(PHItemRegistry.ROTTEN_APPLE.get()));

                if (event.getEntity().level() instanceof ServerLevel serverLevel) {
                    serverLevel.addFreshEntity(rotten);
                }
            }
        }
    }

    private static final String[] KEY_TYPES = {"desc", "description", "info"};

    private static MutableComponent getDescription(String baseKey, int level) {
        for (String keyType : KEY_TYPES) {
            String key = baseKey + keyType;
            if (Language.getInstance().has(key)) {
                return Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY);
            }
            key = key + "." + level;
            if (Language.getInstance().has(key)) {
                return Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY);
            }
        }
        return null;
    }

    private static MutableComponent getDescription(Holder<Enchantment> enchantment, Identifier id, int level) {
        MutableComponent description = getDescription("enchantment." + id.getNamespace() + "." + id.getPath() + ".", level);
        if (description == null && enchantment.value().description().getContents() instanceof TranslatableContents translatable) {
            description = getDescription(translatable.getKey() + ".", level);
        }
        return description;
    }

    /**
     * show enchantment description
     *
     * @param event
     */
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        var tooltip = event.getToolTip();
        var stack = event.getItemStack();
        if (!PlatformServices.get().isModLoaded("enchdesc") && !stack.isEmpty() && stack.is(Items.ENCHANTED_BOOK)) {
            var enchantments = stack.get(DataComponents.STORED_ENCHANTMENTS);
            if (enchantments != null && !enchantments.isEmpty()) {
                for (Holder<Enchantment> enchantmentHolder : enchantments.keySet()) {
                    enchantmentHolder.unwrapKey().ifPresent(enchantmentResourceKey -> {
                        if (enchantmentResourceKey.identifier().getNamespace().contains(PetHomeMod.MODID)) {
                            final MutableComponent description = getDescription(enchantmentHolder, enchantmentHolder.unwrapKey().orElseThrow().identifier(), enchantmentHolder.value().getMaxLevel());
                            if (description != null) {

                                tooltip.add(description);
                            }
                        }
                    });
                }
            }

        }
    }
}
