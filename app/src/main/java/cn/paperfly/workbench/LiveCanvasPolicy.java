package cn.paperfly.workbench;

/** Compatibility policies for app canvases on workbench displays. */
final class LiveCanvasPolicy {
    private LiveCanvasPolicy() {}

    static boolean stableCanvasAllowed(String manufacturer,int sdk) {
        return stableCanvasAllowed(manufacturer,null,sdk);
    }
    static boolean stableCanvasAllowed(String manufacturer,String device,int sdk) {
        return stableCanvasAllowed(manufacturer,device,sdk,null);
    }
    static boolean stableCanvasAllowed(String manufacturer,String device,int sdk,String packageName) {
        if(sdk<31)return false;
        // Stable canvas requires a custom TaskDisplayArea plus physical-display fallback IME,
        // which breaks soft keyboard visibility across HyperOS 4, MagicOS, and other OEM builds.
        // Default to ordinary VirtualDisplay (1:1 native pixels + local IME), and only enable
        // stable canvas on combinations verified to keep fallback IME reliable.
        if("lenovo".equalsIgnoreCase(manufacturer)&&sdk==36) {
            if("TB323FU".equalsIgnoreCase(device))return true;
            // On this ZUXOS build the ordinary Bilibili player positions chapters using
            // the display geometry. Keep that geometry equal to its rendered canvas.
            if("TB322FC".equalsIgnoreCase(device))return !"tv.danmaku.bili".equals(packageName);
        }
        return false;
    }
    static boolean needsTaskRevealTransition(String manufacturer, String device, int sdk) {
        return sdk >= 37 && ("xiaomi".equalsIgnoreCase(manufacturer) || "redmi".equalsIgnoreCase(manufacturer));
    }

    /**
     * WindowManager transition type used when revealing a hidden or adopted task on HyperOS 4+.
     * {@code TRANSIT_CHANGE} runs Shell's finish transaction to restore task leash alpha without
     * invoking {@code TRANSIT_TO_FRONT}'s default slide-in animation inside the virtual display.
     */
    static String taskRevealTransitionField() {
        return "TRANSIT_CHANGE";
    }

    static boolean lenovoY700Gen4OnApi36(String manufacturer,String device,int sdk) {
        return sdk==36&&"lenovo".equalsIgnoreCase(manufacturer)&&"TB322FC".equalsIgnoreCase(device);
    }

    static boolean ignoreActivitySizeRestrictions(String manufacturer, String device, int sdk, String packageName) {
        if (sdk < 36) return false;
        if ("tv.danmaku.bilibilihd".equals(packageName) || "tv.danmaku.bili".equals(packageName)) return true;

        // These apps fill the physical landscape display on the 7S Pro, but letterbox on its virtual displays.
        return sdk == 37 && "xiaomi".equalsIgnoreCase(manufacturer) && "violin".equalsIgnoreCase(device)
                && ("com.quark.browser".equals(packageName) || "com.tencent.qqmusic".equals(packageName));
    }
}
