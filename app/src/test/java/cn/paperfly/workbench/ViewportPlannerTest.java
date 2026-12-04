package cn.paperfly.workbench;

import cn.paperfly.workbench.model.AppDisplayProfile;
import org.junit.Test;

import static org.junit.Assert.*;

public class ViewportPlannerTest {
    private static final AppCapabilitySignals LOCKED_PHONE_APP = new AppCapabilitySignals(
            "com.eg.android.AlipayGphone", "com.eg.android.AlipayGphone/.AlipayLogin",
            true, false, true, false, false, 34, 0f);
    private static final AppCapabilitySignals ADAPTIVE_APP = new AppCapabilitySignals(
            "cn.wps.moffice_eng", "cn.wps.moffice_eng/.documentmanager.PreStartActivity2",
            false, false, true, true, false, 34, 0f);

    @Test public void lockedPortraitPhoneAppDefaultsToClean9By16WindowInLandscapeAndExpandsOnFill() {
        ViewportPlanner.Plan autoPlan = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, LOCKED_PHONE_APP, AppDisplayProfile.DEFAULT, null);
        assertEquals(ViewportPlanner.Shape.PORTRAIT_9_16, autoPlan.shape());
        assertTrue(autoPlan.canvas().portraitCompatibility);
        assertEquals(1786, autoPlan.canvas().height);
        assertEquals(1004, autoPlan.canvas().width);
        assertFalse(autoPlan.ignoreSizeRestrictions());
        assertTrue(autoPlan.canvas().width * 160 / autoPlan.canvas().density >= 375);
        assertTrue(autoPlan.canvas().height * 160 / autoPlan.canvas().density >= 560);

        StageLayout.Bounds outer = new StageLayout.Bounds(520, 48, 3152, 1834);
        StageLayout.Bounds fitted = StageLayout.fitPortraitCanvas(
                outer, autoPlan.canvas().width, autoPlan.canvas().height, true);
        assertTrue(ViewportPlanner.shouldPromptExpandToFill(
                autoPlan.tier(), autoPlan.shape(), false, outer, fitted));
        assertFalse(ViewportPlanner.shouldPromptExpandToFill(
                autoPlan.tier(), autoPlan.shape(), true, outer, fitted));

        ViewportPlanner.Plan fillPlan = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, LOCKED_PHONE_APP,
                new AppDisplayProfile(AppDisplayProfile.Mode.FILL, AppDisplayProfile.Scale.STANDARD), null);
        assertEquals(ViewportPlanner.Shape.FULL_PANE, fillPlan.shape());
        assertFalse(fillPlan.canvas().portraitCompatibility);
        assertEquals(2632, fillPlan.canvas().width);
        assertEquals(1786, fillPlan.canvas().height);
        assertTrue(fillPlan.ignoreSizeRestrictions());
    }

    @Test public void shortLandscapePaneSwitchesToModerate3By4AndHalfSplitFillsNaturally() {
        // Short landscape pane (height = 760px @ 320dpi -> 380dp < 420dp): 3:4 avoids narrow strip.
        ViewportPlanner.Plan shortPlan = ViewportPlanner.plan(
                2200, 760, 2200, 760, 2800, 1200, 320, true, false,
                "Xiaomi", "piano", 36, LOCKED_PHONE_APP, AppDisplayProfile.DEFAULT, null);
        assertEquals(ViewportPlanner.Shape.MODERATE_3_4, shortPlan.shape());
        assertTrue(shortPlan.canvas().portraitCompatibility);
        assertEquals(570, shortPlan.canvas().width);
        assertEquals(760, shortPlan.canvas().height);

        // 50/50 split on landscape tablet (1310 x 1786 -> width <= height): fills 100% of split pane!
        ViewportPlanner.Plan splitPlan = ViewportPlanner.plan(
                1310, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, LOCKED_PHONE_APP, AppDisplayProfile.DEFAULT, null);
        assertEquals(ViewportPlanner.Shape.FULL_PANE, splitPlan.shape());
        assertFalse(splitPlan.canvas().portraitCompatibility);
        assertEquals(1310, splitPlan.canvas().width);
        assertEquals(1786, splitPlan.canvas().height);
    }

    @Test public void rescuesTabletSw600dpBreakpointWhenInsetsDropPaneInto500To599dpWithoutTouchingPhones() {
        // Tablet device (2800 x 1840 @ 420dpi -> sw=700dp), normal pane height 1380px -> raw 525dp.
        ViewportPlanner.Plan rescuedLandscape = ViewportPlanner.plan(
                2180, 1380, 2180, 1380, 2800, 1840, 420, true, false,
                "HONOR", "YLP-W00", 35, ADAPTIVE_APP, AppDisplayProfile.DEFAULT, null);
        int smallestDp = Math.min(rescuedLandscape.canvas().width, rescuedLandscape.canvas().height)
                * 160 / rescuedLandscape.canvas().density;
        assertTrue("Expected tablet sw>=600dp rescue, got " + smallestDp, smallestDp >= 600);
        assertTrue("Expected comfortable DPI >= 82% native", rescuedLandscape.canvas().density >= Math.round(420 * 0.82f));

        // Portrait tablet stacked split (device 2136 x 3200 @ 320dpi -> sw=1068dp), split pane 1750 x 1146 -> raw 573dp.
        ViewportPlanner.Plan rescuedSplit = ViewportPlanner.plan(
                1750, 1146, 1750, 2320, 2136, 3200, 320, true, false,
                "Xiaomi", "piano", 36, ADAPTIVE_APP, AppDisplayProfile.DEFAULT, null);
        int splitSmallestDp = Math.min(rescuedSplit.canvas().width, rescuedSplit.canvas().height)
                * 160 / rescuedSplit.canvas().density;
        assertTrue("Expected stacked split sw>=600dp rescue, got " + splitSmallestDp, splitSmallestDp >= 600);

        // Phone device (1080 x 2400 @ 440dpi -> sw=392dp): pane 1500 x 1020 must NOT pretend to be a tablet.
        ViewportPlanner.Plan phonePlan = ViewportPlanner.plan(
                1500, 1020, 1500, 1020, 2400, 1080, 440, true, false,
                "Xiaomi", "dali", 36, ADAPTIVE_APP, AppDisplayProfile.DEFAULT, null);
        int phoneSmallestDp = Math.min(phonePlan.canvas().width, phonePlan.canvas().height)
                * 160 / phonePlan.canvas().density;
        assertTrue(phoneSmallestDp < 600);
    }

    @Test public void userContentScalesAndRuntimeLetterboxFallbackStayStableWithoutOscillation() {
        ViewportPlanner.Plan compact = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, ADAPTIVE_APP,
                new AppDisplayProfile(AppDisplayProfile.Mode.AUTO, AppDisplayProfile.Scale.COMPACT), null);
        ViewportPlanner.Plan standard = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, ADAPTIVE_APP, AppDisplayProfile.DEFAULT, null);
        ViewportPlanner.Plan large = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "piano", 36, ADAPTIVE_APP,
                new AppDisplayProfile(AppDisplayProfile.Mode.AUTO, AppDisplayProfile.Scale.LARGE), null);
        assertTrue(compact.canvas().density < standard.canvas().density);
        assertTrue(standard.canvas().density < large.canvas().density);

        // Adaptive manifest app opens a sub-activity that letterboxes at runtime on API 35.
        AppCapabilitySignals unmarkedApp = AppCapabilitySignals.unknown("org.example.mixed", "org.example.mixed/.Main");
        PortraitCompatibility.Window observed = new PortraitCompatibility.Window();
        observed.observe(new PortraitCompatibility.ActivityLayout(
                "org.example.mixed/.ScanQr", true, true, 816, 0, 1816, 1786), 2632, 1786);
        ViewportPlanner.Plan adapted = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "dali", 35, unmarkedApp, AppDisplayProfile.DEFAULT, observed);
        assertEquals(ViewportPlanner.Shape.PORTRAIT_9_16, adapted.shape());

        // Subsequent observation inside the portrait canvas reports letterboxed=false; must NOT oscillate!
        observed.observe(new PortraitCompatibility.ActivityLayout(
                "org.example.mixed/.ScanQr", true, false, 0, 0, adapted.canvas().width, adapted.canvas().height),
                adapted.canvas().width, adapted.canvas().height);
        ViewportPlanner.Plan stillAdapted = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "dali", 35, unmarkedApp, AppDisplayProfile.DEFAULT, observed);
        assertEquals(ViewportPlanner.Shape.PORTRAIT_9_16, stillAdapted.shape());

        // Navigating back to an unrestricted activity clears portrait memory and restores FULL_PANE.
        observed.observe(new PortraitCompatibility.ActivityLayout(
                "org.example.mixed/.Main", false, false, 0, 0, adapted.canvas().width, adapted.canvas().height),
                adapted.canvas().width, adapted.canvas().height);
        ViewportPlanner.Plan restored = ViewportPlanner.plan(
                2632, 1786, 2632, 1786, 3200, 2136, 320, true, false,
                "Xiaomi", "dali", 35, unmarkedApp, AppDisplayProfile.DEFAULT, observed);
        assertEquals(ViewportPlanner.Shape.FULL_PANE, restored.shape());
    }

    @Test public void honorWeChatKeepsSpecialNativeCanvasRegardlessOfProfile() {
        AppCapabilitySignals wechat = new AppCapabilitySignals(
                "com.tencent.mm", "com.tencent.mm/.ui.LauncherUI",
                true, false, true, false, false, 34, 0f);
        ViewportPlanner.Plan plan = ViewportPlanner.plan(
                2180, 1380, 2180, 1380, 2800, 1840, 420, true, false,
                "HONOR", "YLP-W00", 35, wechat,
                new AppDisplayProfile(AppDisplayProfile.Mode.PORTRAIT, AppDisplayProfile.Scale.LARGE), null);
        assertEquals(AppCapabilityProfiler.Tier.SPECIAL_NATIVE, plan.tier());
        assertEquals(2800, plan.canvas().width);
        assertEquals(1840, plan.canvas().height);
        assertEquals(420, plan.canvas().density);
        assertFalse(plan.canvas().portraitCompatibility);
    }
}
