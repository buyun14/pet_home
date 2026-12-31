package com.github.yzqdev.pethome.server.block;

import com.github.yzqdev.pethome.platform.PlatformServices;
import com.github.yzqdev.pethome.recall.lantern.LanternService;
import com.github.yzqdev.pethome.server.NbtKeys;
import com.github.yzqdev.pethome.storage.PHWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;
import javax.annotation.Nullable;

/** 只保存归属。区块装卸更新索引，空闲灯笼无需方块实体 ticker。 */
public class WaywardLanternBlockEntity extends BlockEntity {
    @Nullable private UUID owner;
    @Nullable private LanternService.Lamp lamp;

    public WaywardLanternBlockEntity(BlockPos pos, BlockState state) {
        super(PlatformServices.get().registry().waywardLanternBlockEntity(), pos, state);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    @Nullable
    public LanternService.Lamp lamp() {
        return lamp;
    }

    boolean claim(UUID player) {
        if (owner != null || !(level instanceof ServerLevel) || isRemoved()) return false;
        owner = player;
        register();
        setChanged();
        return true;
    }

    private void register() {
        if (lamp != null || owner == null || !(level instanceof ServerLevel server)
                || !server.getServer().isSameThread() || isRemoved()) return;
        var data = PHWorldData.get(server);
        if (data != null) {
            lamp = data.lanternService().register(owner, GlobalPos.of(server.dimension(), getBlockPos()));
        }
    }

    private void unregister() {
        if (lamp == null) return;
        var data = PHWorldData.get(level);
        if (data != null) data.lanternService().unregister(lamp);
        lamp = null;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        register();
    }

    @Override
    public void setRemoved() {
        unregister();
        super.setRemoved();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        unregister();
        // 旧灯只有轮询倒计时，不能用首个路过玩家推断所属者。
        owner = input.read(NbtKeys.PLACER_UUID, UUIDUtil.CODEC).orElse(null);
        register();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store(NbtKeys.PLACER_UUID, UUIDUtil.CODEC, owner);
    }
}
