package cn.paperfly.workbench;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;
import android.view.OrientationEventListener;
import android.view.Surface;

/**
 * Applies {@link RotationHysteresisPolicy} to {@link StageActivity} so slight tilts
 * do not trigger expensive full-stage rotations, while honoring the system auto-rotate setting.
 */
final class StageRotationController {
    private static final String TAG = "WorkbenchRotation";

    private final Activity activity;
    private final RotationHysteresisPolicy policy = new RotationHysteresisPolicy();
    private final OrientationEventListener sensorListener;
    private final ContentObserver autoRotateObserver;

    private boolean active;
    private boolean observerRegistered;
    private boolean lockedByController;
    private boolean naturalLandscape;
    private boolean compactPhone;

    StageRotationController(Activity activity) {
        this.activity = activity;
        this.sensorListener = new OrientationEventListener(activity, SensorManager.SENSOR_DELAY_NORMAL) {
            @Override
            public void onOrientationChanged(int orientation) {
                handleSensorSample(orientation);
            }
        };
        this.autoRotateObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                if (active) syncState();
            }
        };
    }

    void onResume() {
        active = true;
        if (!observerRegistered) {
            try {
                activity.getContentResolver().registerContentObserver(
                        Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                        false,
                        autoRotateObserver);
                observerRegistered = true;
            } catch (Exception ignored) {
            }
        }
        syncState();
    }

    void onPause() {
        active = false;
        sensorListener.disable();
        policy.reset();
        if (observerRegistered) {
            try {
                activity.getContentResolver().unregisterContentObserver(autoRotateObserver);
            } catch (Exception ignored) {
            }
            observerRegistered = false;
        }
    }

    void onStop(boolean changingConfigurations) {
        if (!changingConfigurations) {
            releaseOrientationLock();
        }
    }

    void onConfigurationChanged() {
        if (!active) return;
        updateDeviceMetrics();
        if (shouldControlRotation()) {
            policy.syncCurrentRotation(currentSurfaceRotation());
        } else {
            sensorListener.disable();
            policy.reset();
            releaseOrientationLock();
        }
    }

    void onDestroy() {
        onPause();
        releaseOrientationLock();
    }

    private void syncState() {
        updateDeviceMetrics();
        if (!shouldControlRotation()) {
            sensorListener.disable();
            policy.reset();
            releaseOrientationLock();
            return;
        }
        int rotation = currentSurfaceRotation();
        policy.syncCurrentRotation(rotation);
        applySurfaceRotation(rotation);
        sensorListener.enable();
    }

    private void handleSensorSample(int orientation) {
        if (!active) return;
        if (!shouldControlRotation()) {
            sensorListener.disable();
            policy.reset();
            releaseOrientationLock();
            return;
        }
        int next = policy.onSensorOrientation(orientation, SystemClock.uptimeMillis(), true, compactPhone);
        if (next >= 0) {
            Log.i(TAG, "SWITCH rotation=" + next + " deg=" + orientation
                    + " phone=" + compactPhone + " naturalLandscape=" + naturalLandscape);
            applySurfaceRotation(next);
        }
    }

    private boolean shouldControlRotation() {
        return isAutoRotateEnabled()
                && !activity.isInMultiWindowMode()
                && sensorListener.canDetectOrientation();
    }

    private boolean isAutoRotateEnabled() {
        try {
            return Settings.System.getInt(
                    activity.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void updateDeviceMetrics() {
        Rect bounds = activity.getWindowManager().getCurrentWindowMetrics().getBounds();
        int width = Math.max(1, bounds.width());
        int height = Math.max(1, bounds.height());
        float density = Math.max(1f, activity.getResources().getDisplayMetrics().density);
        compactPhone = Math.min(width, height) / density < 600f;
        naturalLandscape = RotationHysteresisPolicy.isNaturalLandscape(currentSurfaceRotation(), width, height);
    }

    private int currentSurfaceRotation() {
        Display display = activity.getDisplay();
        if (display == null) return RotationHysteresisPolicy.ROTATION_0;
        switch (display.getRotation()) {
            case Surface.ROTATION_90:
                return RotationHysteresisPolicy.ROTATION_90;
            case Surface.ROTATION_180:
                return RotationHysteresisPolicy.ROTATION_180;
            case Surface.ROTATION_270:
                return RotationHysteresisPolicy.ROTATION_270;
            case Surface.ROTATION_0:
            default:
                return RotationHysteresisPolicy.ROTATION_0;
        }
    }

    private void applySurfaceRotation(int surfaceRotation) {
        int requested = screenOrientationFor(naturalLandscape, surfaceRotation);
        lockedByController = true;
        if (activity.getRequestedOrientation() != requested) {
            activity.setRequestedOrientation(requested);
        }
    }

    private void releaseOrientationLock() {
        if (!lockedByController) return;
        lockedByController = false;
        if (activity.getRequestedOrientation() != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        }
    }

    static int screenOrientationFor(boolean naturalLandscape, int surfaceRotation) {
        if (naturalLandscape) {
            switch (surfaceRotation) {
                case RotationHysteresisPolicy.ROTATION_90:
                    return ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT;
                case RotationHysteresisPolicy.ROTATION_180:
                    return ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
                case RotationHysteresisPolicy.ROTATION_270:
                    return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
                case RotationHysteresisPolicy.ROTATION_0:
                default:
                    return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
            }
        }
        switch (surfaceRotation) {
            case RotationHysteresisPolicy.ROTATION_90:
                return ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
            case RotationHysteresisPolicy.ROTATION_180:
                return ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT;
            case RotationHysteresisPolicy.ROTATION_270:
                return ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
            case RotationHysteresisPolicy.ROTATION_0:
            default:
                return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        }
    }
}
