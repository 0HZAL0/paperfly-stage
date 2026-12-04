package cn.paperfly.workbench;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public final class LiveLaunchPolicyTest {
    @Test public void staleRecentTaskNotInLiveRootsFallsBackToColdLaunch() {
        List<LiveLaunchPolicy.RootSnapshot> live = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(99, 0, 0, "com.other.app", "com.other.app", true, true));
        assertEquals(LiveLaunchPolicy.RecentDecision.FALLBACK_COLD_LAUNCH,
                LiveLaunchPolicy.classifyRecentCandidate(42, 0, "com.tencent.mm", live));
    }

    @Test public void isolatedDisplayZeroRootResumes() {
        List<LiveLaunchPolicy.RootSnapshot> live = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(42, 0, 0, "com.tencent.mm", "com.tencent.mm", false, true));
        assertEquals(LiveLaunchPolicy.RecentDecision.RESUME,
                LiveLaunchPolicy.classifyRecentCandidate(42, 0, "com.tencent.mm", live));
    }

    @Test public void nonIsolatedDisplayZeroRootRejectsAsSystemMultiWindow() {
        List<LiveLaunchPolicy.RootSnapshot> live = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(42, 0, 0, "com.tencent.mm", "com.tencent.mm", true, false));
        assertEquals(LiveLaunchPolicy.RecentDecision.REJECT_SYSTEM_MULTI_WINDOW,
                LiveLaunchPolicy.classifyRecentCandidate(42, 0, "com.tencent.mm", live));
    }

    @Test public void taskAlreadyOnOtherDisplayFallsBackToColdLaunch() {
        List<LiveLaunchPolicy.RootSnapshot> live = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(42, 17, 0, "com.tencent.mm", "com.tencent.mm", true, false));
        assertEquals(LiveLaunchPolicy.RecentDecision.FALLBACK_COLD_LAUNCH,
                LiveLaunchPolicy.classifyRecentCandidate(42, 0, "com.tencent.mm", live));
    }

    @Test public void awaitRootReturnsImmediatelyOnFirstHitWithoutSleeping() throws Exception {
        AtomicInteger sleeps = new AtomicInteger();
        String result = LiveLaunchPolicy.awaitRoot(new LiveLaunchPolicy.SettleBackend<String>() {
            @Override public String pollOnce() { return "task-1"; }
            @Override public void sleep(long millis) { sleeps.incrementAndGet(); }
        }, 5, 80L);
        assertEquals("task-1", result);
        assertEquals(0, sleeps.get());
    }

    @Test public void awaitRootRetriesUntilTaskAppears() throws Exception {
        AtomicInteger polls = new AtomicInteger();
        AtomicInteger sleeps = new AtomicInteger();
        String result = LiveLaunchPolicy.awaitRoot(new LiveLaunchPolicy.SettleBackend<String>() {
            @Override public String pollOnce() { return polls.incrementAndGet() >= 3 ? "task-3" : null; }
            @Override public void sleep(long millis) { sleeps.incrementAndGet(); }
        }, 5, 80L);
        assertEquals("task-3", result);
        assertEquals(3, polls.get());
        assertEquals(2, sleeps.get());
    }

    @Test public void missingTaskDiagnosticsIdentifyHostEscapeAndCrossPackageHandoff() {
        List<LiveLaunchPolicy.RootSnapshot> escaped = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(7, 0, 0, "com.google.android.apps.bard",
                        "com.google.android.apps.bard", true, true));
        assertTrue(LiveLaunchPolicy.describeMissingTask("com.google.android.apps.bard", 0, 12, escaped)
                .contains("display 0"));

        List<LiveLaunchPolicy.RootSnapshot> handoff = Collections.singletonList(
                new LiveLaunchPolicy.RootSnapshot(8, 12, 0, "com.vendor.redirect",
                        "com.vendor.redirect", true, false));
        assertTrue(LiveLaunchPolicy.describeMissingTask("com.example.app", 0, 12, handoff)
                .contains("com.vendor.redirect"));

        assertEquals("此应用未进入工作台显示器，已撤销窗口",
                LiveLaunchPolicy.describeMissingTask("com.example.app", 0, 12, Arrays.asList()));
    }
}
