package cn.paperfly.workbench.activation;

final class ShizukuAccess {
    private ShizukuAccess() {}

    static boolean supported(int shizukuVersion, int uid, int androidSdk, boolean primaryUser) {
        return primaryUser && shizukuVersion >= 13
                && (uid == 2000 && androidSdk >= 30 || uid == 0 && androidSdk >= 34);
    }
}
