package cn.paperfly.workbench;

import java.util.List;

/**
 * Pure-Java launch stability policy: distinguishes stale recent tasks from active system
 * multi-window tasks, polls briefly for launched root task arrival, and formats failure diagnostics.
 */
final class LiveLaunchPolicy {
    static final int LAUNCH_TIMEOUT_SECONDS = 18;
    static final int SETTLE_MAX_ATTEMPTS = 15;
    static final long SETTLE_INTERVAL_MS = 80L;

    enum RecentDecision {
        RESUME,
        FALLBACK_COLD_LAUNCH,
        REJECT_SYSTEM_MULTI_WINDOW
    }

    record RootSnapshot(int id, int displayId, int userId, String basePackage, String topPackage,
                        boolean visible, boolean isolatedTarget) {}

    interface SettleBackend<T> {
        T pollOnce() throws Exception;
        void sleep(long millis) throws InterruptedException;
    }

    private LiveLaunchPolicy() {}

    /**
     * Classify a recent-task candidate against live root tasks on the system.
     *
     * <p>Stale/reclaimed recent entries (not present in active roots) or tasks already moved off
     * display 0 fall back to a clean cold launch instead of falsely claiming system split/freeform.
     * Only an active task still on display 0 belonging to the same user and package that fails
     * isolation checks (e.g. system split-screen or freeform window) is rejected.
     */
    static RecentDecision classifyRecentCandidate(int candidateTaskId, int targetUser, String packageName,
                                                  List<RootSnapshot> liveRoots) {
        if (candidateTaskId < 0 || packageName == null || liveRoots == null) {
            return RecentDecision.FALLBACK_COLD_LAUNCH;
        }
        int matchingCount = 0;
        RootSnapshot matched = null;
        for (RootSnapshot root : liveRoots) {
            if (root.id != candidateTaskId) continue;
            matchingCount++;
            matched = root;
        }
        if (matchingCount == 0 || matched == null) {
            return RecentDecision.FALLBACK_COLD_LAUNCH;
        }
        if (matchingCount > 1) {
            return RecentDecision.REJECT_SYSTEM_MULTI_WINDOW;
        }
        if (matched.userId != targetUser || !packageName.equals(matched.basePackage)) {
            return RecentDecision.FALLBACK_COLD_LAUNCH;
        }
        if (matched.isolatedTarget) {
            return RecentDecision.RESUME;
        }
        // Only reject as system split/freeform when the task is genuinely active on display 0.
        if (matched.displayId == 0) {
            return RecentDecision.REJECT_SYSTEM_MULTI_WINDOW;
        }
        return RecentDecision.FALLBACK_COLD_LAUNCH;
    }

    /**
     * Poll briefly until a launched task settles on the target display (or backend signals abort).
     * Returns immediately on the first hit with zero added latency in the fast path.
     */
    static <T> T awaitRoot(SettleBackend<T> backend, int maxAttempts, long intervalMs) throws Exception {
        int attempts = Math.max(1, maxAttempts);
        for (int attempt = 0; attempt < attempts; attempt++) {
            T found = backend.pollOnce();
            if (found != null) return found;
            if (attempt + 1 < attempts && intervalMs > 0) {
                backend.sleep(intervalMs);
            }
        }
        return null;
    }

    /**
     * Produce a concise diagnostic string when the expected package never arrived on targetDisplay.
     */
    static String describeMissingTask(String packageName, int targetUser, int targetDisplay,
                                      List<RootSnapshot> liveRoots) {
        if (liveRoots != null) {
            for (RootSnapshot root : liveRoots) {
                if (root.userId != targetUser) continue;
                boolean baseMatch = packageName.equals(root.basePackage);
                boolean topMatch = packageName.equals(root.topPackage);
                if ((baseMatch || topMatch) && root.displayId != targetDisplay) {
                    if (root.displayId == 0) {
                        return "此应用跳转到物理主屏(display 0)，未进入工作台显示器，已撤销窗口";
                    }
                    return "此应用跳转到其他显示器(display " + root.displayId + ")，未进入工作台显示器，已撤销窗口";
                }
            }
            for (RootSnapshot root : liveRoots) {
                if (root.displayId == targetDisplay && root.userId == targetUser && root.basePackage != null
                        && !packageName.equals(root.basePackage)) {
                    return "此应用在目标显示器被跨包中转至 " + root.basePackage + "，已撤销窗口";
                }
            }
        }
        return "此应用未进入工作台显示器，已撤销窗口";
    }
}
