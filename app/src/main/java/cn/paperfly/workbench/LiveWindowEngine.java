package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputEvent;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Helper-owned displays feed app-owned Surfaces directly. No screenshots or video encoding. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LiveWindowEngine {
    private final Context context;
    private final int ownerUser;
    private final Map<Integer, Window> windows = new java.util.concurrent.ConcurrentHashMap<>();
    private Object inputManager;
    private Method inject, setDisplay;
    private int host = -1;
    private int focusedDisplay = -1;
    private boolean stagePresented = true;
    private final RecentTaskAccess recentTasks;
    private final LivePower power;
    private static final class Window implements LiveWindowActivity.Window {
        final VirtualDisplay display;
        LiveCanvasArea area;
        Surface surface;
        final String component;
        final int user;
        final java.util.Set<Object> inputTokens=java.util.concurrent.ConcurrentHashMap.newKeySet();
        String windowId;
        int width,height,density;
        int taskId = -1;
        Object taskToken;
        volatile boolean surfaceAttached = true;
        boolean restorePending, reusedTask, frameRecoveryRequested;
        volatile boolean active=true;
        Window(VirtualDisplay d, Surface s, String c,int w,int h,int dpi,int user) { display=d; surface=s; component=c;width=w;height=h;density=dpi;this.user=user; }
        @Override public int displayId(){return display.getDisplay().getDisplayId();}
        @Override public int userId(){return user;}
        @Override public boolean isActive(){return active;}
        @Override public void setActive(boolean value){active=value;}
        @Override public java.util.Set<Object> inputTokens(){return inputTokens;}
    }
    LiveWindowEngine(Context context,RecentTaskAccess recentTasks,int ownerUser) {
        this.context=context;this.recentTasks=recentTasks;this.ownerUser=ownerUser;power=LivePower.create(context);
    }

    Bundle open(String value, Surface surface, int width, int height, int density, int hostTask) {
        return openInstance(new cn.paperfly.workbench.model.AppTarget(value).id,value,surface,width,height,density,hostTask);
    }
    Bundle openInstance(String windowId,String value,Surface surface,int width,int height,int density,int hostTask){
        return openInstance(windowId,value,surface,width,height,density,hostTask,LiveCanvasArea.BUFFER_EDGE);
    }
    Bundle openInstance(String windowId,String value,Surface surface,int width,int height,int density,int hostTask,int bufferEdge){
        Bundle result = new Bundle();
        VirtualDisplay display = null;
        LiveCanvasArea area = null;
        try {
            if (!stagePresented) throw new IllegalStateException("工作台已暂离");
            if (surface == null || !surface.isValid() || width < 320 || height < 320
                    || width > 3200 || height > 3200 || density < 100 || density > 640)
                throw new IllegalArgumentException("窗口画面参数无效");
            cn.paperfly.workbench.model.AppTarget target=new cn.paperfly.workbench.model.AppTarget(windowId,value);
            boolean additional=target.additionalInstance();
            ComponentName component = ComponentName.unflattenFromString(value);
            if (component == null || component.getPackageName().equals("cn.paperfly.workbench"))
                throw new IllegalArgumentException("应用无效");
            ActivityInfo info = AppLaunchEntries.find(context.getPackageManager(), component);
            if (info == null) throw new SecurityException("此应用入口不可用");
            if(additional&&!InstancePolicy.supports(info.launchMode))throw new IllegalArgumentException("此应用不支持独立多窗口");
            for(Window window:windows.values())if(windowId.equals(window.windowId))throw new IllegalArgumentException("窗口已在工作台中");
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            List<LiveTaskCompat.Root> beforeLaunch = tasks.roots();
            boolean hostFound = false;
            for (LiveTaskCompat.Root task : beforeLaunch) {
                if (isVisibleHost(task, hostTask)) hostFound = true;
            }
            if (!hostFound || (host >= 0 && host != hostTask)) throw new SecurityException("工作台任务已变化");
            host = hostTask;
            Map<Integer, LiveTaskCompat.Root> priorTasks = new java.util.HashMap<>();
            if (additional) for (LiveTaskCompat.Root task : beforeLaunch) {
                Window previous = windows.get(task.displayId);
                if (previous != null && previous.user == task.userId && task.token != null) priorTasks.put(task.id, task);
            }
            int baseFlags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC | DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                    | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY;
            int flags = LiveDisplay.virtualDisplayFlags(DisplayManager.class, baseFlags);
            // On this ZUXOS build a public display leaves system window decorations
            // associated with a released display after the launcher reuses the task.
            if (LiveCanvasPolicy.lenovoY700Gen4OnApi36(Build.MANUFACTURER, Build.DEVICE, Build.VERSION.SDK_INT))
                flags &= ~DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC;
            // No DESTROY_CONTENT_ON_REMOVAL: Android returns tasks to the physical display on release/death.
            DisplayManager dm = context.getSystemService(DisplayManager.class);
            display = LiveDisplay.create(dm, component.getPackageName(), width, height, density, surface, flags);
            if (display == null) throw new IllegalStateException("系统未创建应用显示器");
            int id = display.getDisplay().getDisplayId();
            Object wm = windowManager();
            // WindowManager lazily creates DisplayContent; establish it before creating our area.
            boolean trusted = LiveDisplay.isTrusted(display);
            if (trusted) setDisplayImePolicy(wm, id, 0);
            if (bufferEdge != 0 && (bufferEdge < LiveCanvasArea.BUFFER_EDGE || bufferEdge > LiveCanvasArea.MAX_BUFFER_EDGE))
                throw new IllegalArgumentException("窗口缓冲参数无效");
            boolean stable = trusted && LiveCanvasPolicy.stableCanvasAllowed(Build.MANUFACTURER, Build.DEVICE,
                    Build.VERSION.SDK_INT, component.getPackageName());
            if (stable) {
                area = LiveCanvasArea.create(id, width, height, density, bufferEdge);
                if (bufferEdge > LiveCanvasArea.BUFFER_EDGE && area == null)
                    throw new IllegalStateException("高分辨率稳定画布不可用");
            }
            if (area != null) display.resize(area.bufferEdge(), area.bufferEdge(), 160);
            // Stable display buffers exceed the clipped app viewport. Let Android place IME
            // on the physical display so every key remains reachable, while input still targets
            // this app. Ordinary displays keep their local or system fallback policy.
            if (area != null) setDisplayImePolicy(wm, id, 1);
            int resumedTask = additional ? -1 : recentTasks.resumeOnDisplay(component, id, area);
            if (resumedTask < 0) {
                WorkbenchService.CommandResult launch = launchOnDisplay(
                        AppLaunchEntries.component(info), ownerUser, id, additional);
                if (!launch.ok()) throw new IllegalStateException(launch.describe());
            }
            List<LiveTaskCompat.Root> afterLaunch = tasks.roots();
            if (additional) {
                // A launcher redirect must not steal a task from another owned window.
                boolean stolen = false;
                for (LiveTaskCompat.Root task : afterLaunch) {
                    LiveTaskCompat.Root previous = priorTasks.get(task.id);
                    if (previous == null || previous.displayId == task.displayId || previous.userId != task.userId
                            || !previous.token.equals(task.token)) continue;
                    stolen = true;
                    if (task.displayId == id) tasks.moveRootToDisplay(task, previous.displayId);
                }
                if (stolen) {
                    result.putString("userMessage","此应用无法保持两个独立窗口");
                    throw new IllegalStateException("Application redirected an existing owned task");
                }
            }
            LiveTaskCompat.Root found = null;
            for (LiveTaskCompat.Root task : afterLaunch) {
                if (task.displayId == id && task.userId == ownerUser && task.baseActivity != null
                        && task.baseActivity.getPackageName().equals(component.getPackageName())) found = task;
            }
            if (found == null) throw new IllegalStateException("此应用未进入工作台显示器，已撤销窗口");
            if (area != null && resumedTask < 0) area.attach(found.token);
            if (resumedTask >= 0 && found.id != resumedTask) throw new IllegalStateException("后台任务已变化，已撤销窗口");
            // HyperOS can keep a resumed task temporarily non-focusable and block IME binding.
            if (resumedTask >= 0 && LiveFocusPolicy.restoreTaskFocusability(
                    Build.MANUFACTURER, Build.DEVICE, Build.VERSION.SDK_INT)) {
                recentTasks.restoreFocusability(found.token);
            }
            Window window = new Window(display, surface, value, width, height, density, ownerUser);
            window.windowId = windowId;
            window.area = area;
            rememberTask(window, found);
            windows.put(id, window);
            focusedDisplay = -1;
            result.putBoolean("success", true);
            result.putInt("bufferEdge",area==null?0:area.bufferEdge());
            window.reusedTask = resumedTask >= 0;
            result.putBoolean("reusedTask",window.reusedTask);
            result.putInt("displayId", id); result.putInt("taskId", found.id);
            result.putString("detail", "实时窗口 " + id + " · 任务 " + found.id);
            System.out.println("OPEN display="+id+" task="+found.id+" "+value);
        } catch (Exception | LinkageError e) {
            if (display != null){
                // A failed launch may still have created a task. Hand it back behind the host
                // before releasing this newly-created display, using only its owned identity.
                try {
                    int id = display.getDisplay().getDisplayId();
                    LiveTaskHandoff.returnBehind(java.util.Collections.singletonMap(id, ownerUser));
                } catch (Exception | LinkageError cleanup) {
                    Log.w("WorkbenchLive", "Unable to hand off failed launch", cleanup);
                }
                display.release();
            }
            if(area!=null)area.close();
            if (surface != null) surface.release();
            Throwable cause=e; while(cause.getCause()!=null) cause=cause.getCause();
            result.putString("detail", cause.toString());
            Log.e("WorkbenchLive", "Open failed", e);
            e.printStackTrace();
        }
        return result;
    }

    private boolean isVisibleHost(LiveTaskCompat.Root root, int taskId) {
        return root.id == taskId && root.displayId == 0 && root.userId == ownerUser && root.visible
                && root.topActivity != null
                && "cn.paperfly.workbench.StageActivity".equals(root.topActivity.getClassName());
    }

    private static WorkbenchService.CommandResult launchOnDisplay(ComponentName launcher, int user,
            int display, boolean additional) {
        return WorkbenchService.run("/system/bin/am", "start", "-W", "--user", Integer.toString(user),
                "--display", Integer.toString(display), "--windowingMode", "1", "-a", "android.intent.action.MAIN",
                "-c", "android.intent.category.LAUNCHER", "-n", launcher.flattenToString(),
                "-f", additional ? "0x18000000" : "0x10000000");
    }

    private static Object windowManager() {
        try {
            android.os.IBinder windowBinder = (android.os.IBinder) Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String.class).invoke(null, "window");
            if (windowBinder == null) return null;
            return Class.forName("android.view.IWindowManager$Stub")
                    .getMethod("asInterface", android.os.IBinder.class).invoke(null, windowBinder);
        } catch (ReflectiveOperationException | SecurityException | LinkageError unavailable) {
            Log.w("WorkbenchLive", "WindowManager service unavailable", unavailable);
            return null;
        }
    }

    private static void setDisplayImePolicy(Object wm, int displayId, int policy) {
        if (wm == null) return;
        try {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
                wm.getClass().getMethod("setShouldShowIme", int.class, boolean.class)
                        .invoke(wm, displayId, policy == 0);
            } else {
                wm.getClass().getMethod("setDisplayImePolicy", int.class, int.class).invoke(wm, displayId, policy);
            }
        } catch (ReflectiveOperationException | SecurityException | LinkageError unavailable) {
            Log.w("WorkbenchLive", "Display IME policy unavailable display=" + displayId + " policy=" + policy, unavailable);
        }
    }

    Bundle activityLayout(int id) {
        Window window = windows.get(id);
        if (window == null || !window.active || !window.surfaceAttached || window.restorePending
                || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
            return new Bundle();
        ComponentName expected = ComponentName.unflattenFromString(window.component);
        if (expected == null) return new Bundle();
        try {
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            LiveTaskCompat.Root visible = null;
            for (LiveTaskCompat.Root task : tasks.rootsOnDisplay(id)) {
                if (task.displayId != id || !task.visible) continue;
                // Another task can render in the margins, so only trust a single owned root.
                if (visible != null || task.userId != ownerUser) return new Bundle();
                visible = task;
            }
            if (visible == null || visible.baseActivity == null || visible.topActivity == null)
                return new Bundle();
            String packageName = expected.getPackageName();
            if (!packageName.equals(visible.baseActivity.getPackageName())
                    || !packageName.equals(visible.topActivity.getPackageName())) return new Bundle();
            Bundle result = LiveActivityLayout.read(visible.taskInfo(), visible.topActivity,
                    window.width, window.height, window.density);
            if (result.getBoolean("success") && (result.getBoolean("fixedPortrait") || window.width < window.height))
                LiveActivityLayout.reportImeVisibility(result, windowManager(), id);
            return result;
        } catch (Exception | LinkageError unavailable) {
            return new Bundle();
        }
    }

    synchronized void touch(int id, MotionEvent event) {
        if(event==null||!canPresentInput(id))return;
        try {
            LiveWindowActivity.runInputIfActive(windows,id,()->{
                if(event.getPointerCount()>10)return;
                int source=event.getSource();if(source==0){source=InputDevice.SOURCE_TOUCHSCREEN;event.setSource(source);}
                if(!InputPolicy.allowedPointerSource(source))return;
                int action=event.getActionMasked();
                if(action==MotionEvent.ACTION_OUTSIDE)return;
                if(action==MotionEvent.ACTION_DOWN){
                    if(power!=null)power.input(id);
                    if(focusedDisplay!=id)focus(id);
                }
                inject(id,event);
            });
        } catch (Exception e) { Log.e("WorkbenchLive", "Touch failed", e); e.printStackTrace(); }
    }
    synchronized void keyEvent(int id,KeyEvent event){
        if(event==null||!canPresentInput(id))return;
        try{
            LiveWindowActivity.runInputIfActive(windows,id,()->{
                if(!InputPolicy.allowedKey(event.getKeyCode())||event.getRepeatCount()>1000)return;
                if(event.getAction()!=KeyEvent.ACTION_DOWN&&event.getAction()!=KeyEvent.ACTION_UP)return;
                if(event.getAction()==KeyEvent.ACTION_DOWN&&power!=null)power.input(id);
                inject(id,event);
            });
        }catch(Exception error){Log.w("WorkbenchLive","Keyboard input failed",error);}
    }
    synchronized boolean key(int id, int code) {
        if (!canPresentInput(id) || !windows.get(id).active || (code != KeyEvent.KEYCODE_BACK && code != KeyEvent.KEYCODE_ENTER
                && code != KeyEvent.KEYCODE_DEL && code != KeyEvent.KEYCODE_TAB)) return false;
        focus(id);
        long down=SystemClock.uptimeMillis();
        try {
            inject(id,new KeyEvent(down,down,KeyEvent.ACTION_DOWN,code,0,0,
                    android.view.KeyCharacterMap.VIRTUAL_KEYBOARD,0,KeyEvent.FLAG_FROM_SYSTEM,InputDevice.SOURCE_KEYBOARD),2);
            inject(id,new KeyEvent(down,SystemClock.uptimeMillis(),KeyEvent.ACTION_UP,code,0,0,
                    android.view.KeyCharacterMap.VIRTUAL_KEYBOARD,0,KeyEvent.FLAG_FROM_SYSTEM,InputDevice.SOURCE_KEYBOARD),2);
            if(code==KeyEvent.KEYCODE_BACK){
                // MAIN activities may finish at their root on a presentation display, which has no launcher.
                // Restore only this owned app into the same display when Back leaves it empty.
                SystemClock.sleep(180);
                boolean occupied=false;
                LiveTaskCompat tasks = LiveTaskCompat.connect();
                for (LiveTaskCompat.Root task : tasks.roots())
                    if (task.displayId == id && task.visible && task.topActivity != null) occupied = true;
                Window window=windows.get(id);
                if(!occupied&&window!=null){
                    ComponentName component = ComponentName.unflattenFromString(window.component);
                    ActivityInfo info = AppLaunchEntries.find(context.getPackageManager(), component);
                    if (info == null) return false;
                    boolean additional = new cn.paperfly.workbench.model.AppTarget(
                            window.windowId, window.component).additionalInstance();
                    WorkbenchService.CommandResult restored = launchOnDisplay(
                            AppLaunchEntries.component(info), window.user, id, additional);
                    Log.i("WorkbenchLive","BACK_ROOT_RESTORE display="+id+" ok="+restored.ok());if(!restored.ok())return false;
                    for (LiveTaskCompat.Root task : tasks.rootsOnDisplay(id))
                        if (task.displayId == id && task.userId == window.user && task.baseActivity != null
                                && component.getPackageName().equals(task.baseActivity.getPackageName())) {
                            if (window.area != null) window.area.attach(task.token);
                            rememberTask(window, task);
                        }
                }
            }
            return true;
        } catch (Exception e) { Log.e("WorkbenchLive", "Key failed", e);return false; }
    }
    synchronized void focus(int id){
        if(id!=0&&(!canPresentInput(id)||!windows.get(id).active))return;
        if(id!=0&&power!=null)power.focus(id);
        try{
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            Window window = windows.get(id);
            if (id == 0) {
                boolean hostVisible = false;
                for (LiveTaskCompat.Root task : tasks.roots())
                    if (task.id == host && task.displayId == 0 && task.userId == ownerUser && task.visible) hostVisible = true;
                if (!hostVisible) return;
            }
            focusedDisplay = -1;
            tasks.focusDisplay(id, host, ownerUser);
            LiveTaskCompat.Root focused = tasks.focusedRoot();
            if (focused == null || focused.displayId != id || focused.userId != ownerUser) return;
            focusedDisplay = id;
            // Retain confirmed input ownership after a host menu takes focus.
            if (window != null && focused.token != null) window.inputTokens.add(focused.token);
        }
        catch(Exception e){System.err.println("Unable to focus live display "+id);e.printStackTrace();}
    }
    private boolean canPresentInput(int id) {
        Window window = windows.get(id);
        return stagePresented && window != null && window.surfaceAttached && !window.restorePending;
    }
    private void inject(int id, InputEvent event) throws Exception { inject(id,event,0); }
    private void inject(int id, InputEvent event,int mode) throws Exception {
        if (inputManager == null) {
            Class<?> type;
            try { type=Class.forName("android.hardware.input.InputManagerGlobal"); }
            catch (ClassNotFoundException ignored) { type=Class.forName("android.hardware.input.InputManager"); }
            inputManager=type.getMethod("getInstance").invoke(null);
            inject=type.getMethod("injectInputEvent",InputEvent.class,int.class);
            setDisplay=InputEvent.class.getMethod("setDisplayId",int.class);
        }
        setDisplay.invoke(event,id);
        if (!((Boolean)inject.invoke(inputManager,event,mode))) Log.w("WorkbenchLive","Input rejected display="+id);
    }

    synchronized Bundle setLiveWindowsActive(int[] displayIds,boolean active){
        if (!stagePresented) {
            Bundle result = new Bundle();
            result.putBoolean("success", false);
            result.putString("detail", "工作台已暂离");
            return result;
        }
        return changeActive(displayIds,active,true);
    }

    private enum ReclaimOutcome { PRESENT, RECLAIMED, HOST_NOT_VISIBLE, MISSING }

    synchronized Bundle setStagePresented(boolean presented) {
        stagePresented = presented;
        focusedDisplay = -1;
        List<LiveTaskCompat.Root> roots = parkedTaskSnapshot(presented);
        List<Integer> failed = new ArrayList<>();
        boolean hostPending = false;
        for (Window window : windows.values()) {
            int id = window.displayId();
            try {
                if (presented) {
                    if (resumePresentation(window, true) == ReclaimOutcome.HOST_NOT_VISIBLE) {
                        hostPending = true;
                    }
                } else if (window.surfaceAttached) {
                    LiveTaskCompat.Root root = ownedRoot(window, roots);
                    if (root != null) rememberTask(window, root);
                    window.restorePending = true;
                    // DisplayManager no longer asks SurfaceFlinger to dequeue from the
                    // app-owned queue, which may stop answering while the host is frozen.
                    window.display.setSurface(null);
                    window.surfaceAttached = false;
                }
            } catch (Exception | LinkageError error) {
                failed.add(id);
                Log.w("WorkbenchLive", "Stage presentation failed display=" + id + " presented=" + presented, error);
            }
        }
        Bundle result = new Bundle();
        result.putBoolean("success", failed.isEmpty() && !hostPending);
        result.putBoolean("hostPending", hostPending);
        result.putIntArray("failedDisplays", toIntArray(failed));
        if (!failed.isEmpty()) result.putString("detail", presented ? "部分应用窗口暂时无法接续" : "部分应用窗口暂离失败");
        Log.i("WorkbenchLive", "STAGE_PRESENTED presented=" + presented + " windows=" + windows.size()
                + " failures=" + failed + " hostPending=" + hostPending);
        return result;
    }

    synchronized Bundle reconcileStage(boolean snapshotOnly) {
        Bundle result = new Bundle();
        if (snapshotOnly) {
            List<LiveTaskCompat.Root> roots = parkedTaskSnapshot(false);
            for (Window window : windows.values()) {
                LiveTaskCompat.Root root = ownedRoot(window, roots);
                if (root != null) rememberTask(window, root);
            }
            result.putBoolean("success", true);
            result.putIntArray("reclaimedDisplays", new int[0]);
            result.putIntArray("failedDisplays", new int[0]);
            return result;
        }
        List<Integer> reclaimed = new ArrayList<>();
        List<Integer> failed = new ArrayList<>();
        boolean hostPending = false;
        if (stagePresented && !windows.isEmpty()) {
            try {
                LiveTaskCompat tasks = LiveTaskCompat.connect();
                boolean hostVisible = isHostVisible(tasks);
                for (Window window : windows.values()) {
                    int id = window.displayId();
                    try {
                        ReclaimOutcome outcome = reclaimWindowTask(window, tasks, hostVisible);
                        if (outcome == ReclaimOutcome.PRESENT) {
                            window.restorePending = false;
                        } else if (outcome == ReclaimOutcome.RECLAIMED) {
                            window.restorePending = false;
                            reclaimed.add(id);
                        } else if (outcome == ReclaimOutcome.HOST_NOT_VISIBLE) {
                            hostPending = true;
                        } else {
                            window.restorePending = true;
                            failed.add(id);
                        }
                    } catch (Exception | LinkageError error) {
                        window.restorePending = true;
                        failed.add(id);
                        Log.w("WorkbenchLive", "Stage task reconcile failed display=" + id, error);
                    }
                }
            } catch (Exception | LinkageError error) {
                for (Window window : windows.values()) {
                    window.restorePending = true;
                    failed.add(window.displayId());
                }
                Log.w("WorkbenchLive", "Stage task reconcile failed", error);
            }
        }
        if (!reclaimed.isEmpty() || !failed.isEmpty()) focusedDisplay = -1;
        result.putBoolean("success", failed.isEmpty() && !hostPending);
        result.putBoolean("hostPending", hostPending);
        result.putIntArray("reclaimedDisplays", toIntArray(reclaimed));
        result.putIntArray("failedDisplays", toIntArray(failed));
        if (!failed.isEmpty()) result.putString("detail", "部分应用窗口暂时无法接续");
        if (!reclaimed.isEmpty() || !failed.isEmpty() || hostPending) {
            Log.i("WorkbenchLive", "STAGE_RECONCILE windows=" + windows.size()
                    + " reclaimed=" + reclaimed + " failures=" + failed + " hostPending=" + hostPending);
        }
        return result;
    }

    private static int[] toIntArray(List<Integer> values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < result.length; i++) result[i] = values.get(i);
        return result;
    }

    private boolean isHostVisible(LiveTaskCompat tasks) throws ReflectiveOperationException {
        for (LiveTaskCompat.Root candidate : tasks.rootsOnDisplay(0)) {
            if (isVisibleHost(candidate, host)) return true;
        }
        return false;
    }

    /** Repair an already attached task without replacing its display or Surface. */
    synchronized boolean recoverFirstFrame(int id) {
        Window window = windows.get(id);
        if (!canPresentInput(id) || !window.active || !window.reusedTask || window.frameRecoveryRequested
                || window.area != null || !window.surface.isValid()
                || !LiveCanvasPolicy.needsTaskRevealTransition(
                        Build.MANUFACTURER, Build.DEVICE, Build.VERSION.SDK_INT)) return false;

        try {
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            boolean hostVisible = false;
            for (LiveTaskCompat.Root root : tasks.rootsOnDisplay(0)) {
                if (isVisibleHost(root, host)) hostVisible = true;
            }
            if (!hostVisible) return false;
            List<LiveTaskCompat.Root> roots = tasks.rootsOnDisplay(id);
            if (roots.size() != 1) return false;
            LiveTaskCompat.Root root = ownedRoot(window, roots);
            if (root == null || !root.visible || root.id != window.taskId
                    || !root.token.equals(window.taskToken)) return false;

            LiveTaskTransaction transactions = new LiveTaskTransaction();
            Object hide = transactions.create();
            transactions.setHidden(hide, root.token, true);
            window.frameRecoveryRequested = true;
            try { transactions.apply(hide); }
            finally { transactions.show(root.token, true); }
            Log.i("WorkbenchLive", "FRAME_RECOVERY display=" + id + " task=" + root.id);
            return true;
        } catch (Exception | LinkageError failure) {
            Log.w("WorkbenchLive", "Frame recovery failed display=" + id, failure);
            return false;
        }
    }

    private List<LiveTaskCompat.Root> parkedTaskSnapshot(boolean presented) {
        if (!presented && !windows.isEmpty()) {
            try {
                return LiveTaskCompat.connect().roots();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                Log.w("WorkbenchLive", "Unable to read tasks before parking display surfaces", error);
            }
        }
        return java.util.Collections.emptyList();
    }

    private ReclaimOutcome resumePresentation(Window window, boolean deferWhenHostHidden) throws Exception {
        if (!window.surfaceAttached) {
            // If the host recreated its TextureView, rebind() will supply the new queue
            // and finish any task recovery while keeping this display.
            if (!window.surface.isValid()) return ReclaimOutcome.PRESENT;
            window.display.setSurface(window.surface);
            window.surfaceAttached = true;
        }
        if (!window.restorePending) return ReclaimOutcome.PRESENT;

        LiveTaskCompat tasks = LiveTaskCompat.connect();
        ReclaimOutcome outcome = reclaimWindowTask(window, tasks, isHostVisible(tasks));
        if (outcome == ReclaimOutcome.HOST_NOT_VISIBLE && deferWhenHostHidden) return outcome;
        if (outcome != ReclaimOutcome.PRESENT && outcome != ReclaimOutcome.RECLAIMED)
            throw new IllegalStateException("无法核实当前应用任务");
        window.restorePending = false;
        return outcome;
    }

    private ReclaimOutcome reclaimWindowTask(Window window, LiveTaskCompat tasks, boolean hostVisible)
            throws Exception {
        int id = window.displayId();
        List<LiveTaskCompat.Root> destination = tasks.rootsOnDisplay(id);
        LiveTaskCompat.Root root = ownedRoot(window, destination);
        if (root != null) {
            rememberTask(window, root);
            return ReclaimOutcome.PRESENT;
        }
        if (destination.isEmpty()) {
            if (!hostVisible) return ReclaimOutcome.HOST_NOT_VISIBLE;
            ComponentName component = ComponentName.unflattenFromString(window.component);
            if (component != null && recentTasks.restoreMovedTask(
                    component, window.taskId, window.taskToken, id, window.area, !window.active)) {
                root = ownedRoot(window, tasks.rootsOnDisplay(id));
                if (root != null) {
                    rememberTask(window, root);
                    // The Stage requests focus after the restore reply. Waking the
                    // display here can black out the game during Surface reattachment.
                    if (window.active && LiveFocusPolicy.restoreTaskFocusability(
                            Build.MANUFACTURER, Build.DEVICE, Build.VERSION.SDK_INT)) {
                        recentTasks.restoreFocusability(root.token);
                    }
                    Log.i("WorkbenchLive", "STAGE_RECLAIM display=" + id + " task=" + root.id);
                    return ReclaimOutcome.RECLAIMED;
                }
            }
        }
        return ReclaimOutcome.MISSING;
    }

    private static LiveTaskCompat.Root ownedRoot(Window window, List<LiveTaskCompat.Root> roots) {
        ComponentName component = ComponentName.unflattenFromString(window.component);
        if (component == null) return null;
        LiveTaskCompat.Root found = null;
        boolean ambiguous = false;
        for (LiveTaskCompat.Root root : roots) {
            if (root.displayId != window.displayId() || root.userId != window.user || root.token == null
                    || root.baseActivity == null
                    || !component.getPackageName().equals(root.baseActivity.getPackageName())) continue;
            if (root.id == window.taskId && root.token.equals(window.taskToken)) return root;
            if (found != null) ambiguous = true;
            found = root;
        }
        return ambiguous ? null : found;
    }

    private static void rememberTask(Window window, LiveTaskCompat.Root task) {
        window.taskId = task.id;
        window.taskToken = task.token;
    }
    private Bundle changeActive(int[] displayIds,boolean active,boolean wake){
        LiveWindowActivity.Result changed;
        try{
            changed=LiveWindowActivity.setActive(new ArrayList<LiveWindowActivity.Window>(windows.values()),
                    displayIds==null?null:displayIds.clone(),active,new LiveTaskVisibility());
        }catch(Exception|LinkageError error){
            Throwable cause=error;while(cause.getCause()!=null)cause=cause.getCause();
            changed=new LiveWindowActivity.Result(false,"窗口状态事务不可用："+cause);
        }
        Bundle result=new Bundle();result.putBoolean("success",changed.success);result.putString("detail",changed.detail);
        if(changed.success&&active&&wake&&power!=null)for(int id:displayIds)power.focus(id);
        Log.i("WorkbenchLive","SET_ACTIVE active="+active+" success="+changed.success+" "+changed.detail);
        return result;
    }
    private void restoreBeforeHandoff(List<Window> candidates){
        List<Integer> paused=new ArrayList<>();
        for(Window window:candidates)if(!window.active)paused.add(window.displayId());
        if(paused.isEmpty())return;
        int[] displays=new int[paused.size()];for(int i=0;i<displays.length;i++)displays[i]=paused.get(i);
        Bundle restored=changeActive(displays,true,false);
        if(!restored.getBoolean("success"))Log.w("WorkbenchLive","Unable to restore paused tasks before handoff: "+restored.getString("detail"));
    }

    synchronized String remove(int id) {
        return remove(id,true);
    }
    private String remove(int id,boolean keepHost) {
        Window window=windows.get(id);
        if (window == null) return "窗口已移除";
        if(keepHost)restoreBeforeHandoff(java.util.Collections.singletonList(window));
        window=windows.remove(id);
        // Single-card removal needs the same hidden handoff as a whole-session exit.
        // Never bring the removed application in front of the host, even for one frame.
        if(keepHost)try{LiveTaskHandoff.returnBehind(java.util.Collections.singletonMap(id,window.user),window.inputTokens);}
        catch(Exception|LinkageError error){Log.w("WorkbenchLive","Unable to return removed task behind host",error);}
        try { window.display.release(); }
        finally { if(window.area!=null)window.area.close();window.surface.release(); }
        Log.i("WorkbenchLive","CLOSE display="+id);
        return "应用已返回系统任务";
    }

    Bundle memory() {
        java.util.Set<String> packages = new java.util.LinkedHashSet<>();
        for (Window window : windows.values()) {
            ComponentName component = ComponentName.unflattenFromString(window.component);
            if (component != null) packages.add(component.getPackageName());
        }
        return MemorySampler.sample(context, packages);
    }

    synchronized Bundle rebind(String component,Surface surface){
        Bundle result=new Bundle();boolean adopted=false;
        try{
            if(surface==null||!surface.isValid())throw new IllegalArgumentException("画面 Surface 不可用");
            for(Window w:windows.values())if(w.windowId.equals(component)){
                if (w.surfaceAttached) {
                    w.display.setSurface(null);
                    w.surfaceAttached = false;
                }
                if (stagePresented) {
                    w.display.setSurface(surface);
                    w.surfaceAttached = true;
                }
                Surface old = w.surface;
                w.surface = surface;
                adopted = true;
                old.release();
                if (stagePresented) resumePresentation(w, false);
                result.putBoolean("success",true);result.putBoolean("reusedTask",true);result.putInt("displayId",w.display.getDisplay().getDisplayId());
                result.putInt("bufferEdge",w.area==null?0:w.area.bufferEdge());
                result.putString("detail","已恢复应用画面");System.out.println("REBIND display="+w.display.getDisplay().getDisplayId()+" "+component);return result;
            }
            throw new IllegalStateException("应用窗口已移出");
        }catch(Exception | LinkageError e){result.putString("detail",e.toString());Log.e("WorkbenchLive","Surface rebind failed",e);return result;}
        finally{if(!adopted&&surface!=null)surface.release();}
    }

    Bundle resizeOne(int id,int width,int height,int density,boolean fullscreen){
        Bundle result=new Bundle();result.putBoolean("resumed",false);Window w=windows.get(id);
        try{
            if(w==null||width<320||height<320||width>3200||height>3200||density<100||density>640)throw new IllegalArgumentException("窗口参数无效");
            if (!stagePresented) throw new IllegalStateException("工作台已暂离");
            boolean changed=w.width!=width||w.height!=height||w.density!=density;long[] frameAfter={0};
            LiveWindowActivity.Result resized=LiveWindowActivity.runResumed(
                    new ArrayList<LiveWindowActivity.Window>(windows.values()),new int[]{id},()->new LiveTaskVisibility(),()->{
                        if(changed)frameAfter[0]=fullscreen&&w.area==null&&Build.VERSION.SDK_INT==Build.VERSION_CODES.R
                                ?reattachResizedSurface(w,width,height,density):resizeWindow(w,width,height,density);
                        w.width=width;w.height=height;w.density=density;
                    });
            for(int display:resized.resumedDisplays())if(display==id)result.putBoolean("resumed",true);
            result.putBoolean("success",resized.success);
            if(resized.success&&changed)result.putLong("frameAfterNanos",frameAfter[0]);
            if(!resized.success)result.putString("detail",resized.detail);
        }catch(Exception e){result.putString("detail",e.toString());}return result;
    }
    Bundle resize(int width,int height,int density){
        Bundle result=new Bundle();result.putIntArray("resumedDisplays",new int[0]);List<Window> changed=new ArrayList<>();
        try{
            if(width<320||height<320||width>3200||height>3200||density<100||density>640)throw new IllegalArgumentException("画布尺寸无效");
            if (!stagePresented) throw new IllegalStateException("工作台已暂离");
            List<Window> targets=new ArrayList<>(windows.values());int[] displays=new int[targets.size()];
            for(int i=0;i<displays.length;i++)displays[i]=targets.get(i).displayId();
            LiveWindowActivity.Result resized=LiveWindowActivity.runResumed(
                    new ArrayList<LiveWindowActivity.Window>(targets),displays,()->new LiveTaskVisibility(),()->{
                        try{
                            for(Window w:targets){resizeWindow(w,width,height,density);changed.add(w);}
                            for(Window w:changed){w.width=width;w.height=height;w.density=density;}
                        }catch(Exception error){
                            for(Window w:changed)try{resizeWindow(w,w.width,w.height,w.density);}catch(Exception rollback){Log.e("WorkbenchLive","Resize rollback failed",rollback);}
                            throw error;
                        }
                    });
            result.putBoolean("success",resized.success);result.putIntArray("resumedDisplays",resized.resumedDisplays());
            if(!resized.success){result.putString("detail",resized.detail);Log.e("WorkbenchLive","Resize failed: "+resized.detail);}
            else System.out.println("RESIZE windows="+changed.size()+" "+width+"x"+height+" density="+density);
        }catch(Exception e){
            result.putString("detail",e.toString());Log.e("WorkbenchLive","Resize failed",e);
        }
        return result;
    }
    private long resizeWindow(Window window,int width,int height,int density)throws Exception{
        if(window.area!=null)return window.area.resize(width,height,density);
        // Ordinary displays have no synchronized WM transaction. Frames queued before the
        // resize call completes can still contain the previous display geometry.
        window.display.resize(width,height,density);
        return System.nanoTime();
    }
    private long reattachResizedSurface(Window window,int width,int height,int density)throws Exception{
        // Android 11 can keep the previous compositor projection after resizing in place.
        // Give its detached state a display traversal before reattaching the same producer.
        if (!window.surfaceAttached) return resizeWindow(window,width,height,density);
        window.display.setSurface(null);
        try{
            android.os.SystemClock.sleep(50);
            window.display.resize(width,height,density);
            return System.nanoTime();
        }finally{window.display.setSurface(window.surface);}
    }
    synchronized String close() {
        long identity=android.os.Binder.clearCallingIdentity();
        try {
            restoreBeforeHandoff(new ArrayList<>(windows.values()));
            // Releasing a populated display brings its apps in front of Home. First hand our
            // tasks back while hidden, then reveal them behind the current physical foreground.
            Map<Integer,Integer> owned=new java.util.HashMap<>();
            java.util.Set<Object> inputTokens=new java.util.HashSet<>();
            for(Map.Entry<Integer,Window> entry:windows.entrySet()){
                owned.put(entry.getKey(),entry.getValue().user);
                inputTokens.addAll(entry.getValue().inputTokens);
            }
            if(!owned.isEmpty())try{LiveTaskHandoff.returnBehind(owned,inputTokens);}
            catch(Exception|LinkageError error){Log.w("WorkbenchLive","Background handoff unavailable; returning displays normally",error);}
            for (int id : new ArrayList<>(windows.keySet())) {
                try { remove(id,false); } catch (Exception e) { Log.e("WorkbenchLive","Release failed",e); }
            }
            host=-1;
            focusedDisplay = -1;
            stagePresented = true;
            return "工作台已退出";
        } finally { android.os.Binder.restoreCallingIdentity(identity); }
    }
}
