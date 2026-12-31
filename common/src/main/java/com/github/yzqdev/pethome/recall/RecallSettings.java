package com.github.yzqdev.pethome.recall;

/** 两端在配置加载/重载时一次性生成快照。现有罗盘、复活开关仍由各自原键控制。 */
public record RecallSettings(int whistleRange, boolean whistleLoadChunks, int lanternRadius,
                             int lanternOwnerRange, int lanternDelaySeconds, boolean lanternCrossDimension,
                             int recallConcurrency, int recallTransfersPerTick, int homeWanderRadius) {
    public static final RecallSettings DEFAULT = new RecallSettings(128, false, 16, 32, 5, true, 4, 2, 0);

    /** 预设只用于主动填入选项，绝不在读档时覆盖用户配置。 */
    public enum Preset {
        CONVENIENT("convenient", true, 0, true, true, true),
        SURVIVAL("survival", false, 128, false, true, true),
        HARDCORE("hardcore", false, 32, false, false, false);

        public final String key;
        public final boolean teleport, remoteWhistle, crossDimension, respawn;
        public final int range;

        Preset(String key, boolean teleport, int range, boolean remoteWhistle, boolean crossDimension, boolean respawn) {
            this.key = key;
            this.teleport = teleport;
            this.range = range;
            this.remoteWhistle = remoteWhistle;
            this.crossDimension = crossDimension;
            this.respawn = respawn;
        }
    }
}
