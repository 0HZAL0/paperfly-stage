package cn.paperfly.workbench;

import android.content.Context;
import android.graphics.Insets;
import android.graphics.Rect;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

/** One edge-to-edge background; only the live scene is inset around visible system controls. */
final class InsetBackdropHost extends FrameLayout {
    final StageScene scene;
    private boolean fullscreen,avoidIme;

    InsetBackdropHost(Context context){
        super(context);scene=new StageScene(context);
        addView(scene,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
        setOnApplyWindowInsetsListener((view,insets)->{positionScene(insets);return insets;});
    }

    static Insets safeInsets(WindowInsets insets, int width, int height, float density) {
        Insets safe = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        Insets cutout = insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout());
        int top = StageLayout.sceneTopInset(width, height, density, safe.top, cutout.top);
        return top == safe.top ? safe : Insets.of(safe.left, top, safe.right, safe.bottom);
    }

    void avoidIme(){avoidIme=true;requestApplyInsets();}

    void fullscreen(boolean value){
        fullscreen=value;
        WindowInsets insets=getRootWindowInsets();if(insets!=null)positionScene(insets);
        requestApplyInsets();
    }

    private void positionScene(WindowInsets insets){
        Insets safe;
        if(fullscreen){
            safe=Insets.NONE;
        }else{
            WindowManager wm=getContext().getSystemService(WindowManager.class);
            int w,h;
            if(wm!=null){
                Rect bounds=wm.getCurrentWindowMetrics().getBounds();
                w=bounds.width();h=bounds.height();
            }else{
                w=getWidth();h=getHeight();
            }
            safe=safeInsets(insets,w,h,getResources().getDisplayMetrics().density);
        }
        if(avoidIme)safe=Insets.max(safe,insets.getInsets(WindowInsets.Type.ime()));
        LayoutParams layout=(LayoutParams)scene.getLayoutParams();
        if(layout.leftMargin==safe.left&&layout.topMargin==safe.top&&layout.rightMargin==safe.right&&layout.bottomMargin==safe.bottom)return;
        layout.setMargins(safe.left,safe.top,safe.right,safe.bottom);scene.setLayoutParams(layout);
    }
}
