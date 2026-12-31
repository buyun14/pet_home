package com.github.yzqdev.pethome.client.compass;

import com.github.yzqdev.pethome.platform.PlatformServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.UUID;
import javax.annotation.Nullable;

/** 使用当前连接的单目标快照。HUD 显示与准星下的宠物属性提示互相独立。 */
public final class CompassMarker {
    private static final String[] BEARINGS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    @Nullable private static Target target;

    private record Target(WeakReference<ClientPacketListener> session, UUID petId, String name, String dim,
                          BlockPos pos, boolean live) {}

    private CompassMarker() {}

    public static void update(Minecraft minecraft, CompoundTag tag) {
        String id = tag.getStringOr("PetId", "");
        if (id.isEmpty()) {
            target = null;
            return;
        }
        try {
            target = new Target(new WeakReference<>(minecraft.getConnection()), UUID.fromString(id),
                    tag.getStringOr("Name", "?"), tag.getStringOr("Dim", ""),
                    new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0)),
                    tag.getBooleanOr("Loaded", false));
        } catch (IllegalArgumentException invalidId) {
            target = null;
        }
    }

    public static boolean tracks(UUID petId) {
        return target != null && target.petId.equals(petId)
                && target.session.get() == Minecraft.getInstance().getConnection();
    }

    public static void render(Minecraft mc, GuiGraphicsExtractor graphics) {
        if (target == null) return;
        if (target.session.get() != mc.getConnection() || mc.player == null) {
            target = null;
            return;
        }
        if (mc.gui.screen() != null || mc.gui.hud.isHidden()
                || !mc.player.isHolding(PlatformServices.get().registry().petCompass())) return;
        String position = target.pos.toShortString();
        String direction;
        if (target.dim.equals(mc.player.level().dimension().identifier().toString())) {
            var delta = Vec3.atCenterOf(target.pos).subtract(mc.player.position());
            double angle = Math.toDegrees(Math.atan2(-delta.x, delta.z)) - mc.player.getYRot();
            String arrow = delta.horizontalDistanceSqr() < 1 ? "•" : BEARINGS[(int) Math.round(angle / 45) & 7];
            direction = arrow + "  " + CompassTexts.msg("distance", (int) delta.length()).getString();
        } else {
            direction = CompassTexts.dimName(target.dim).getString();
        }
        int limit = Math.max(64, graphics.guiWidth() - 28);
        String title = mc.font.plainSubstrByWidth(target.name + "   " + direction, limit);
        String label = CompassTexts.msg(target.live ? "position" : "last_known_pos").getString();
        String second = mc.font.plainSubstrByWidth(label + position, limit);
        int width = Math.max(mc.font.width(title), mc.font.width(second)) + 12;
        graphics.fill(7, 7, 7 + width, 36, 0xDF101A24);
        graphics.fill(7, 7, 9, 36, target.live ? 0xFF66DCC4 : 0xFFEABB70);
        graphics.text(mc.font, title, 14, 12, 0xFFFFFFFF);
        graphics.text(mc.font, second, 14, 24, target.live ? 0xFF9AEAD8 : 0xFFFFD698);
    }
}
