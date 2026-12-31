package com.github.yzqdev.pethome.network;


import com.github.yzqdev.pethome.PetHomeMod;
import com.github.yzqdev.pethome.compass.CompassService;
import com.github.yzqdev.pethome.lang.LangDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.function.Consumer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络注册（RegisterPayloadHandlersEvent）：每类消息一个强类型 payload——
 * <ul>
 *   <li>C2S：{@link PetCompassOpenPacket}（罗盘打开）、{@link PetCompassActionPacket}（传送/召回）、
 *       {@link PetCompassForgetRequest}（删除档案）；
 *   <li>S2C：{@link PetCompassDataPacket}（罗盘宠物列表）；
 * </ul>
 * 新增网络功能按同模式新增独立 payload，不再复用单包分发。
 */
@EventBusSubscriber(modid = PetHomeMod.MODID)
public class Networking {
    /** 注册全部 payload，实体附件由 NeoForge 自动从服务端同步。 */
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(PetHomeMod.MODID);
        registrar.playToServer(PetCompassOpenPacket.TYPE, PetCompassOpenPacket.STREAM_CODEC,
                (data, context) -> dispatch(context, CompassService::handleOpenRequest));
        registrar.playToServer(PetCompassActionPacket.TYPE, PetCompassActionPacket.STREAM_CODEC,
                (data, context) -> dispatch(context, player -> CompassService.handleAction(player, data.tag() == null ? new CompoundTag() : data.tag())));
        registrar.playToServer(PetCompassForgetRequest.TYPE, PetCompassForgetRequest.STREAM_CODEC,
                (data, context) -> dispatch(context, player -> CompassService.handleForgetRequest(player, data.tag() == null ? new CompoundTag() : data.tag())));
        registrar.playToClient(PetCompassDataPacket.TYPE, PetCompassDataPacket.STREAM_CODEC);
    }

    private static void dispatch(IPayloadContext context, Consumer<ServerPlayer> handler) {
        context.enqueueWork(() -> handler.accept((ServerPlayer) context.player()))
                .exceptionally(error -> {
                    context.disconnect(Component.translatable(LangDefinition.network_failed, error.getMessage()));
                    return null;
                });
    }
}
