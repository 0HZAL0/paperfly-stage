package cn.paperfly.workbench;

final class CloneUserPolicy {
    private static final int FLAG_CLONED_PROFILE = 0x04000000;

    private CloneUserPolicy() {}

    static boolean isClone(int ownerUser, int userId, int flags) {
        return userId >= 0 && userId != ownerUser && (flags & FLAG_CLONED_PROFILE) != 0;
    }
}
