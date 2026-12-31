package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.server.block.*;
import com.github.yzqdev.pethome.server.entity.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 共享端使用注册完成的对象，不依赖加载器的延迟注册类型。 */
public interface PlatformRegistry {
    BlockEntityType<DrumBlockEntity> drumBlockEntity();
    BlockEntityType<PetBedBlockEntity> petBedBlockEntity();
    BlockEntityType<WaywardLanternBlockEntity> waywardLanternBlockEntity();
    DataComponentType<Boolean> releaseMode();
    DataComponentType<CompoundTag> boundPet();
    DataComponentType<CompoundTag> entityHolder();
    EntityType<ChainLightningEntity> chainLightningEntity();
    EntityType<FeatherEntity> featherEntity();
    EntityType<FollowingJukeboxEntity> followingJukeboxEntity();
    EntityType<HighlightedBlockEntity> highlightedBlockEntity();
    EntityType<NetEntity> netEntity();
    EntityType<PsychicWallEntity> psychicWallEntity();
    Holder<MobEffect> drunkEffect();
    Item filledNet();
    Item netItem();
    Item petCompass();
    SimpleParticleType blightParticle();
    SimpleParticleType giantPopParticle();
    SimpleParticleType intimidationParticle();
    SimpleParticleType lanternBugsParticle();
    SimpleParticleType magnetParticle();
    SimpleParticleType psychicWallParticle();
    SimpleParticleType questionMarkParticle();
    SimpleParticleType simpleBubbleParticle();
    SimpleParticleType sniffParticle();
    SimpleParticleType zzzParticle();
    SoundEvent drumSound();
    SoundEvent giantBubblePopSound();
    SoundEvent magnetLoopSound();
    SoundEvent psychicWallDeflectSound();
    SoundEvent psychicWallSound();
}
