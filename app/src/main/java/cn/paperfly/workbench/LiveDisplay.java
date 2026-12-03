package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.hardware.display.VirtualDisplayConfig;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.Surface;

/** Creates the engine's display, optionally allowing the app to reflow across pane shapes. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LiveDisplay {
    private LiveDisplay() {}

    static int optionalFlag(Class<?> owner, String name) {
        try {
            return owner.getField(name).getInt(null);
        } catch (NoSuchFieldException | IllegalAccessException | SecurityException unavailable) {
            return 0;
        }
    }

    static int virtualDisplayFlags(Class<?> displayManagerClass, int baseFlags) {
        int flags = baseFlags
                | optionalFlag(displayManagerClass, "VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH")
                | optionalFlag(displayManagerClass, "VIRTUAL_DISPLAY_FLAG_TRUSTED")
                | optionalFlag(displayManagerClass, "VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP");
        // Independent focus can strand the IME client on a card that is no longer selected.
        return LiveFocusPolicy.withSharedFocus(flags,
                optionalFlag(displayManagerClass, "VIRTUAL_DISPLAY_FLAG_OWN_FOCUS"));
    }

    static VirtualDisplay create(DisplayManager manager, String packageName, int width, int height,
            int density, Surface surface, int flags) {
        String name = "OpenWorkbench " + packageName;
        if (Build.VERSION.SDK_INT >= 36 && LiveCanvasPolicy.ignoreActivitySizeRestrictions(Build.MANUFACTURER, Build.DEVICE,
                Build.VERSION.SDK_INT, packageName)) {
            try {
                // Android's optional setting is scoped to this trusted virtual display and
                // must be enabled at creation, before the task reports its first configuration.
                VirtualDisplayConfig.Builder builder = new VirtualDisplayConfig.Builder(name, width, height, density)
                        .setFlags(flags).setSurface(surface);
                VirtualDisplayConfig.Builder.class.getMethod("setIgnoreActivitySizeRestrictions", boolean.class)
                        .invoke(builder, true);
                VirtualDisplay display = manager.createVirtualDisplay(builder.build());
                if (display != null) return display;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
                Log.d("WorkbenchLive", "Per-display size compatibility unavailable", unavailable);
            }
        }
        try {
            return manager.createVirtualDisplay(name, width, height, density, surface, flags);
        } catch (SecurityException denied) {
            // Some Android releases expose these flags but do not grant them to shell.
            int ordinaryFlags = flags & ~(optionalFlag(DisplayManager.class, "VIRTUAL_DISPLAY_FLAG_TRUSTED")
                    | optionalFlag(DisplayManager.class, "VIRTUAL_DISPLAY_FLAG_OWN_DISPLAY_GROUP"));
            if (ordinaryFlags == flags) throw denied;
            Log.i("WorkbenchLive", "Using ordinary virtual display after optional flags were denied");
            return manager.createVirtualDisplay(name, width, height, density, surface, ordinaryFlags);
        }
    }

    static boolean isTrusted(VirtualDisplay display) {
        return (display.getDisplay().getFlags() & optionalFlag(Display.class, "FLAG_TRUSTED")) != 0;
    }
}
