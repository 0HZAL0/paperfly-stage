package cn.paperfly.workbench;

/** Per-app display compatibility, independent of card geometry, storage and shell privileges. */
final class WindowCanvasPolicy {
    private WindowCanvasPolicy(){}
    static CanvasSize resolve(String manufacturer,String component,CanvasSize pane,int width,int height,int density){
        if(requiresNativeCanvas(manufacturer,component)&&width>=320&&height>=320&&width<=3200&&height<=3200&&density>=100&&density<=640)
            return CanvasSize.nativeDisplay(width,height,density);
        return pane;
    }
    static boolean requiresNativeCanvas(String manufacturer,String component){
        // Honor's WeChat embedding must keep native coordinates across every presentation change.
        return "HONOR".equalsIgnoreCase(manufacturer)&&component!=null&&component.startsWith("com.tencent.mm/");
    }
}
