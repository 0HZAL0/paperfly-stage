package cn.paperfly.workbench;

/**
 * Pure Java hysteresis and debounce policy for Stage screen rotation.
 *
 * Prevents accidental rotations from slight tilts or flat-surface jitter by requiring
 * the device orientation to stay well inside a cardinal angle window for a sustained
 * duration before switching.
 */
final class RotationHysteresisPolicy {
    static final int ORIENTATION_UNKNOWN = -1;
    static final int ROTATION_0 = 0;
    static final int ROTATION_90 = 1;
    static final int ROTATION_180 = 2;
    static final int ROTATION_270 = 3;

    // Phone portrait -> landscape requires >= 70 deg tilt (90 +- 20 deg) and 700 ms hold.
    static final int PHONE_TO_LANDSCAPE_TOLERANCE_DEGREES = 20;
    static final long PHONE_TO_LANDSCAPE_HOLD_MS = 700L;

    // Phone returning from landscape -> portrait is more responsive (0 +- 28 deg, 500 ms hold).
    static final int PHONE_TO_PORTRAIT_TOLERANCE_DEGREES = 28;
    static final long PHONE_TO_PORTRAIT_HOLD_MS = 500L;

    // Tablet uses a wider window (>= 62 deg tilt) and 450 ms hold for responsive large-screen rotation.
    static final int TABLET_TOLERANCE_DEGREES = 28;
    static final long TABLET_HOLD_MS = 450L;

    static final long COOLDOWN_MS = 500L;

    private int currentRotation = -1;
    private int pendingRotation = -1;
    private long pendingSinceMs = -1L;
    private long lastSwitchMs = -1L;

    static boolean isNaturalLandscape(int displayRotation, int width, int height) {
        boolean rotated90or270 = displayRotation == ROTATION_90 || displayRotation == ROTATION_270;
        return rotated90or270 ? height > width : width > height;
    }

    static int toleranceDegrees(boolean compactPhone, int targetRotation) {
        if (!compactPhone) return TABLET_TOLERANCE_DEGREES;
        return targetRotation == ROTATION_0
                ? PHONE_TO_PORTRAIT_TOLERANCE_DEGREES
                : PHONE_TO_LANDSCAPE_TOLERANCE_DEGREES;
    }

    static long holdDurationMs(boolean compactPhone, int targetRotation) {
        if (!compactPhone) return TABLET_HOLD_MS;
        return targetRotation == ROTATION_0
                ? PHONE_TO_PORTRAIT_HOLD_MS
                : PHONE_TO_LANDSCAPE_HOLD_MS;
    }

    /**
     * Maps Android OrientationEventListener degrees [0, 359] to a target Surface.ROTATION_* value
     * if within the cardinal angle window, otherwise returns -1 (dead zone / flat).
     *
     * Note on Android sensor convention:
     * - 0 deg   -> device upright          -> Surface.ROTATION_0
     * - 90 deg  -> clockwise 90 deg        -> Surface.ROTATION_270
     * - 180 deg -> upside down             -> Surface.ROTATION_180
     * - 270 deg -> counter-clockwise 90deg -> Surface.ROTATION_90
     */
    static int sensorToSurfaceRotation(int orientationDegrees, boolean compactPhone) {
        if (orientationDegrees == ORIENTATION_UNKNOWN || orientationDegrees < 0) return -1;
        int deg = ((orientationDegrees % 360) + 360) % 360;
        if (angularDistance(deg, 0) <= toleranceDegrees(compactPhone, ROTATION_0)) return ROTATION_0;
        if (angularDistance(deg, 270) <= toleranceDegrees(compactPhone, ROTATION_90)) return ROTATION_90;
        if (angularDistance(deg, 90) <= toleranceDegrees(compactPhone, ROTATION_270)) return ROTATION_270;
        if (!compactPhone && angularDistance(deg, 180) <= toleranceDegrees(compactPhone, ROTATION_180)) {
            return ROTATION_180;
        }
        return -1;
    }

    static int angularDistance(int a, int b) {
        int diff = Math.abs(a - b) % 360;
        return diff > 180 ? 360 - diff : diff;
    }

    void syncCurrentRotation(int surfaceRotation) {
        if (surfaceRotation < ROTATION_0 || surfaceRotation > ROTATION_270) return;
        currentRotation = surfaceRotation;
        clearPending();
    }

    void reset() {
        clearPending();
    }

    int currentRotation() {
        return currentRotation;
    }

    int pendingRotation() {
        return pendingRotation;
    }

    /**
     * Evaluates a sensor orientation sample.
     *
     * @return the new {@code ROTATION_*} to switch to, or {@code -1} if no rotation should occur.
     */
    int onSensorOrientation(int orientationDegrees, long uptimeMs,
                            boolean autoRotateEnabled, boolean compactPhone) {
        if (!autoRotateEnabled || currentRotation < 0) {
            clearPending();
            return -1;
        }
        if (lastSwitchMs >= 0 && uptimeMs - lastSwitchMs < COOLDOWN_MS) {
            clearPending();
            return -1;
        }
        int target = sensorToSurfaceRotation(orientationDegrees, compactPhone);
        if (target < 0 || target == currentRotation) {
            clearPending();
            return -1;
        }
        if (target != pendingRotation) {
            pendingRotation = target;
            pendingSinceMs = uptimeMs;
            return -1;
        }
        if (pendingSinceMs >= 0 && uptimeMs - pendingSinceMs >= holdDurationMs(compactPhone, target)) {
            currentRotation = target;
            clearPending();
            lastSwitchMs = uptimeMs;
            return target;
        }
        return -1;
    }

    private void clearPending() {
        pendingRotation = -1;
        pendingSinceMs = -1L;
    }
}
