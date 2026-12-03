package cn.paperfly.workbench;

/** Compatibility policies for app canvases on workbench displays. */
final class LiveCanvasPolicy {
    private LiveCanvasPolicy() {}

    static boolean stableCanvasAllowed(String manufacturer,int sdk) {
        return stableCanvasAllowed(manufacturer,null,sdk);
    }
    static boolean stableCanvasAllowed(String manufacturer,String device,int sdk) {
        if(sdk<31)return false;
        if("lenovo".equalsIgnoreCase(manufacturer)&&"TB710FU".equalsIgnoreCase(device)&&sdk==35)return false;
        if("honor".equalsIgnoreCase(manufacturer)&&sdk==37)return false;
        if("xiaomi".equalsIgnoreCase(manufacturer)
                &&("violin".equalsIgnoreCase(device)||"dali".equalsIgnoreCase(device))
                &&sdk==37)return false;
        return true;
    }

    static boolean ignoreActivitySizeRestrictions(String packageName) {
        // Both Bilibili variants can reflow when Android does not enforce their requested orientation.
        return "tv.danmaku.bilibilihd".equals(packageName)||"tv.danmaku.bili".equals(packageName);
    }
}
