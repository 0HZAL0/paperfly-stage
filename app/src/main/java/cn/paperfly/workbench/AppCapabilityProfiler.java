package cn.paperfly.workbench;

import cn.paperfly.workbench.model.AppDisplayProfile;

/**
 * Classifies applications into responsive tiers and determines per-display orientation
 * restriction overrides under Option A (safe borderless portrait window by default for
 * locked-portrait phone apps, with one-tap full-pane reflow).
 */
final class AppCapabilityProfiler {
    enum Tier {
        SPECIAL_NATIVE,
        LANDSCAPE_ONLY,
        UNIVERSAL_ADAPTIVE,
        LOCKED_RESIZABLE,
        STRICT_PORTRAIT
    }

    private AppCapabilityProfiler() {}

    static Tier classify(String manufacturer, String device, int sdk, AppCapabilitySignals signals) {
        if (signals == null) return Tier.UNIVERSAL_ADAPTIVE;
        if (WindowCanvasPolicy.requiresNativeCanvas(manufacturer, signals.component())) {
            return Tier.SPECIAL_NATIVE;
        }
        if (signals.fixedLandscape()) {
            return Tier.LANDSCAPE_ONLY;
        }
        if (LiveCanvasPolicy.ignoreActivitySizeRestrictions(manufacturer, device, sdk, signals.packageName())
                || signals.hasLargeScreenDeclaration()) {
            return Tier.UNIVERSAL_ADAPTIVE;
        }
        if (!signals.fixedPortrait() && signals.resizeableActivity() && !signals.isGame()
                && !signals.hasRestrictiveAspectRatio()) {
            return Tier.UNIVERSAL_ADAPTIVE;
        }
        if (signals.fixedPortrait() && signals.resizeableActivity() && !signals.isGame()
                && !signals.hasRestrictiveAspectRatio()) {
            return Tier.LOCKED_RESIZABLE;
        }
        return Tier.STRICT_PORTRAIT;
    }

    static boolean shouldIgnoreActivitySizeRestrictions(
            String manufacturer,
            String device,
            int sdk,
            AppCapabilitySignals signals,
            AppDisplayProfile profile) {
        if (sdk < 36 || signals == null) return false;
        if (WindowCanvasPolicy.requiresNativeCanvas(manufacturer, signals.component())) return false;
        AppDisplayProfile effective = profile == null ? AppDisplayProfile.DEFAULT : profile;
        if (effective.mode == AppDisplayProfile.Mode.PORTRAIT
                || effective.mode == AppDisplayProfile.Mode.MODERATE) {
            return false;
        }
        if (effective.mode == AppDisplayProfile.Mode.FILL) {
            return !signals.isGame();
        }
        // Option A default: only unlock orientation restrictions automatically for verified
        // large-screen / ActivityEmbedding / CVW apps; locked-portrait phone apps stay in a
        // clean portrait window until the user explicitly chooses FILL.
        return LiveCanvasPolicy.ignoreActivitySizeRestrictions(manufacturer, device, sdk, signals.packageName())
                || signals.hasLargeScreenDeclaration();
    }
}
