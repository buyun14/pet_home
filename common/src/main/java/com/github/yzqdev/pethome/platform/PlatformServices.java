package com.github.yzqdev.pethome.platform;

import java.util.Objects;

/** 模组入口在注册内容前安装一次。运行中不进行类路径、服务提供者或注册表扫描。 */
public abstract class PlatformServices {
    private static volatile PlatformServices instance;

    public static synchronized void install(PlatformServices platform) {
        if (instance != null) throw new IllegalStateException("Pet Home platform already installed");
        instance = Objects.requireNonNull(platform);
    }

    public static PlatformServices get() {
        var platform = instance;
        if (platform == null) throw new IllegalStateException("Pet Home platform not initialized");
        return platform;
    }

    public abstract boolean isModLoaded(String modId);
    public abstract PlatformNetwork network();
    public abstract PlatformChunkTickets tickets();
    public abstract PlatformPetData data();
    public abstract PlatformConfig config();
    public abstract PlatformRegistry registry();
    public abstract PlatformEntityHooks entities();
}
