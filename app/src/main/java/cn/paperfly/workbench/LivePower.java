package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.function.IntPredicate;

/** Refreshes only engine-owned display power groups when their live window receives input or focus. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LivePower {
    interface Backend {
        void activity(int display) throws Exception;
        void wake(int display) throws Exception;
    }
    private final Backend backend;
    private final IntPredicate off;

    LivePower(Backend backend,IntPredicate off){this.backend=backend;this.off=off;}

    static LivePower create(Context context){
        try{
            IBinder binder=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"power");
            Object remote=Class.forName("android.os.IPowerManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
            Method activity=remote.getClass().getMethod("userActivity",int.class,long.class,int.class,int.class);
            Method wake=remote.getClass().getMethod("wakeUpWithDisplayId",long.class,int.class,String.class,String.class,int.class);
            Method interactive=remote.getClass().getMethod("isDisplayInteractive",int.class);
            String packageName=context.getPackageName();
            Backend backend=new Backend(){
                @Override public void activity(int display) throws Exception {
                    activity.invoke(remote,display,SystemClock.uptimeMillis(),1,0);
                }
                @Override public void wake(int display) throws Exception {
                    wake.invoke(remote,SystemClock.uptimeMillis(),0,"OpenWorkbench resume",packageName,display);
                }
            };
            return new LivePower(backend,id->{
                try{return !((Boolean)interactive.invoke(remote,id));}catch(Exception error){throw new RuntimeException(error);}
            });
        }catch(Exception|LinkageError error){Log.w("WorkbenchLive","Per-display power controls unavailable",error);return null;}
    }

    void input(int display){
        try{backend.activity(display);}catch(Exception|LinkageError ignored){}
    }
    void focus(int display){
        try{if(off.test(display))backend.wake(display);backend.activity(display);}
        catch(Exception|LinkageError ignored){}
    }
}
