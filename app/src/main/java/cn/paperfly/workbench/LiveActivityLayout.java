package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.IBinder;
import android.view.WindowInsets;
import java.lang.reflect.Method;

/** Reads optional platform layout metadata after the engine has verified the task's ownership. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LiveActivityLayout {
    private LiveActivityLayout() {}

    static Bundle read(Object task, ComponentName top, int width, int height, int density) {
        Bundle result = new Bundle();
        Object activity = field(task, "topActivityInfo");
        if (!(activity instanceof ActivityInfo)) return result;
        ActivityInfo info = (ActivityInfo) activity;
        if (!top.getPackageName().equals(info.packageName)) return result;
        Object compat = field(task, "appCompatTaskInfo");
        boolean letterboxed = isLetterboxed(compat);
        result.putBoolean("success", true);
        result.putString("component", top.flattenToShortString());
        result.putBoolean("fixedPortrait", fixedPortrait(info.screenOrientation));
        result.putBoolean("letterboxed", letterboxed);
        result.putInt("canvasWidth", width);
        result.putInt("canvasHeight", height);
        result.putInt("densityDpi", density);

        if (letterboxed && !Boolean.TRUE.equals(field(task, "isTopActivityTransparent"))) {
            // These coordinates are local to the display. Workbench task areas start at (0, 0).
            Rect bounds = contained(field(compat, "topActivityLetterboxBounds"), width, height);
            if (bounds == null) {
                // Some releases expose app bounds independently of letterbox bounds. Use them
                // only when they agree with the reported inner letterbox dimensions, so that
                // insets inside the Activity never get mistaken for an empty margin.
                Rect appBounds = contained(field(compat, "topActivityAppBounds"), width, height);
                if (appBounds != null
                        && Integer.valueOf(appBounds.width()).equals(field(compat, "topActivityLetterboxWidth"))
                        && Integer.valueOf(appBounds.height()).equals(field(compat, "topActivityLetterboxHeight"))) {
                    bounds = appBounds;
                }
            }
            if (bounds != null) {
                result.putInt("left", bounds.left);
                result.putInt("top", bounds.top);
                result.putInt("right", bounds.right);
                result.putInt("bottom", bounds.bottom);
            }
        }
        return result;
    }

    /** Read display-local IME visibility, including an IME spanning an Activity's margins. */
    static void reportImeVisibility(Bundle result, Object windowManager, int displayId) {
        if (windowManager == null) return;
        try {
            Class<?> stateType = Class.forName("android.view.InsetsState");
            Object state = stateType.getConstructor().newInstance();
            // System bar consumption is returned separately. The filled InsetsState carries
            // visibility for sources on this display, without limiting it to app bounds.
            windowManager.getClass().getMethod("getWindowInsets", int.class, IBinder.class, stateType)
                    .invoke(windowManager, displayId, null, state);
            Object displayFrame = stateType.getMethod("getDisplayFrame").invoke(state);
            if (!(displayFrame instanceof Rect) || ((Rect) displayFrame).isEmpty()) return;
            Method sourceAt = stateType.getMethod("sourceAt", int.class);
            int size = (Integer) stateType.getMethod("sourceSize").invoke(state);
            for (int index = 0; index < size; index++) {
                Object source = sourceAt.invoke(state, index);
                int type = (Integer) source.getClass().getMethod("getType").invoke(source);
                if (type == WindowInsets.Type.ime()
                        && Boolean.TRUE.equals(source.getClass().getMethod("isVisible").invoke(source))) {
                    result.putBoolean("imeVisible", true);
                    return;
                }
            }
            result.putBoolean("imeVisible", false);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            // OEMs may omit these APIs. Leave the visibility state unknown.
        }
    }

    private static boolean fixedPortrait(int orientation) {
        switch (orientation) {
            case ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:
            case ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:
            case ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT:
            case ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT:
                return true;
            default:
                return false;
        }
    }

    private static boolean isLetterboxed(Object compat) {
        if (compat == null) return false;
        try {
            return Boolean.TRUE.equals(compat.getClass().getMethod("isTopActivityLetterboxed").invoke(compat));
        } catch (ReflectiveOperationException | SecurityException unavailable) {
            return Boolean.TRUE.equals(field(compat, "topActivityBoundsLetterboxed"));
        }
    }

    private static Rect contained(Object value, int width, int height) {
        if (!(value instanceof Rect)) return null;
        Rect bounds = (Rect) value;
        return !bounds.isEmpty() && bounds.left >= 0 && bounds.top >= 0
                && bounds.right <= width && bounds.bottom <= height ? bounds : null;
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        try {
            return target.getClass().getField(name).get(target);
        } catch (ReflectiveOperationException | SecurityException unavailable) {
            return null;
        }
    }
}
