package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Shell-side adapter. No arbitrary intents, task IDs or commands are accepted from the client. */
@SuppressLint({"PrivateApi","BlockedPrivateApi"})
final class RecentTaskAccess {
    private final Context context;
    private final int ownerUser;
    RecentTaskAccess(Context context,int ownerUid){this.context=context;ownerUser=ownerUid/100000;}

    private void checkUser()throws Exception{
        int current=(Integer)ActivityManager.class.getMethod("getCurrentUser").invoke(null);
        if(current!=ownerUser)throw new SecurityException("当前用户已改变，请重新打开工作台");
    }
    @SuppressWarnings("unchecked")
    private List<ActivityManager.RecentTaskInfo> tasks()throws Exception{
        checkUser();Object manager=LiveTaskCompat.connect().manager();
        Object slice=manager.getClass().getMethod("getRecentTasks",int.class,int.class,int.class).invoke(manager,48,0,ownerUser);
        return (List<ActivityManager.RecentTaskInfo>)slice.getClass().getMethod("getList").invoke(slice);
    }
    private static int number(Object object,String field)throws Exception{return object.getClass().getField(field).getInt(object);}
    private boolean eligible(ActivityManager.RecentTaskInfo task)throws Exception{
        return number(task,"userId")==ownerUser&&number(task,"displayId")==0&&task.numActivities>0&&task.baseActivity!=null
                &&task.baseIntent!=null&&!task.baseIntent.hasCategory(Intent.CATEGORY_HOME)
                &&!task.baseActivity.getPackageName().equals("cn.paperfly.workbench")
                &&!task.baseActivity.getPackageName().equals("com.android.systemui");
    }
    Bundle applications(){
        Bundle result=new Bundle();ArrayList<String> components=new ArrayList<>();
        try{
            HashSet<String> packages=new HashSet<>();
            PackageManager packageManager=context.getPackageManager();
            for(ActivityManager.RecentTaskInfo task:tasks()){
                if(!eligible(task))continue;
                String pkg=task.baseActivity.getPackageName();if(!packages.add(pkg))continue;
                Intent launch=packageManager.getLaunchIntentForPackage(pkg);
                if(launch==null||launch.getComponent()==null)continue;
                ActivityInfo entry=AppLaunchEntries.find(packageManager,launch.getComponent());
                if(entry!=null&&pkg.equals(entry.packageName))components.add(AppLaunchEntries.component(entry).flattenToString());
            }
            result.putBoolean("success",true);result.putStringArrayList("components",components);
        }catch(Exception|LinkageError error){result.putString("detail","无法读取最近应用，请重试或继续上次工作台");}
        return result;
    }
    /** Resolve again immediately before use: client-supplied/stale task IDs never cross the boundary. */
    int resumeOnDisplay(ComponentName component,int display)throws Exception{
        return resumeOnDisplay(component,display,null);
    }
    int resumeOnDisplay(ComponentName component,int display,LiveCanvasArea area)throws Exception{
        ActivityManager.RecentTaskInfo candidate=null;
        for(ActivityManager.RecentTaskInfo task:tasks())if(eligible(task)&&component.getPackageName().equals(task.baseActivity.getPackageName())){
            candidate=task;break;
        }
        if(candidate==null)return -1;
        LiveTaskCompat tasks = LiveTaskCompat.connect();
        final int id=candidate.taskId;
        LiveTaskCompat.Root standalone=standalone(tasks,component,id);
        if(standalone==null)throw new IllegalStateException("请先退出该应用的系统分屏或小窗，再加入工作台");
        return restoreOnDisplay(tasks, component, standalone, display, area, false, false);
    }

    /** Reclaim only the same isolated root that the engine last verified on this display. */
    boolean restoreMovedTask(ComponentName component, int taskId, Object token, int display,
                             LiveCanvasArea area, boolean remainHidden) throws Exception {
        if (taskId < 0 || token == null) return false;
        LiveTaskCompat tasks = LiveTaskCompat.connect();
        LiveTaskCompat.Root source = standalone(tasks, component, taskId);
        if (source == null || !token.equals(source.token) || !tasks.rootsOnDisplay(display).isEmpty())
            return false;
        restoreOnDisplay(tasks, component, source, display, area, true, remainHidden);
        return true;
    }

    private int restoreOnDisplay(LiveTaskCompat tasks, ComponentName component, LiveTaskCompat.Root source,
                                 int display, LiveCanvasArea area, boolean requireEmpty, boolean remainHidden)
            throws Exception {
        // Keep the stopped task invisible through intermediate display configurations.
        // Only the final target configuration should be delivered when it becomes visible.
        checkUser();
        int id = source.id;
        Object token=source.token;
        if(token==null)throw new IllegalStateException("后台任务令牌不可用");
        LiveTaskTransaction transactions = new LiveTaskTransaction();
        boolean moveThroughDisplay=area==null||requireEmpty||LiveCanvasPolicy.lenovoY700Gen4OnApi36(
                Build.MANUFACTURER,Build.DEVICE,Build.VERSION.SDK_INT);
        boolean transitionReveal = area == null && LiveCanvasPolicy.needsTaskRevealTransition(
                Build.MANUFACTURER, Build.DEVICE, Build.VERSION.SDK_INT);
        TaskRestore.run(new TaskRestore.Backend(){
            private boolean moved;

            @Override public void hide()throws Exception{visibility(true);}
            @Override public void move()throws Exception{
                checkUser();LiveTaskCompat.Root fresh=standalone(tasks,component,id);
                if(fresh==null||!token.equals(fresh.token))
                    throw new IllegalStateException("接续前后台任务已变化");
                if (requireEmpty && !tasks.rootsOnDisplay(display).isEmpty())
                    throw new IllegalStateException("接续前目标显示器已包含任务");
                if(moveThroughDisplay){
                    // Let WindowManager perform the cross-display move before attaching the
                    // root to our area, so ZUXOS can update its per-display window decorations.
                    tasks.moveRootToDisplay(fresh,display);
                    if (area != null || transitionReveal) {
                        boolean arrived=false;
                        for(LiveTaskCompat.Root root:tasks.rootsOnDisplay(display)){
                            if(root.id==id&&root.userId==ownerUser&&token.equals(root.token)
                                    &&root.baseActivity!=null&&component.getPackageName().equals(root.baseActivity.getPackageName())){
                                arrived=true;
                                break;
                            }
                        }
                        if(!arrived)throw new IllegalStateException("移动后无法核实后台任务");
                        if (area != null) area.attach(token);
                    }
                }else area.attach(token);
                moved = true;
            }
            @Override public void show() throws Exception {
                if (!moved || !remainHidden) {
                    // Only reveal through a transition after this task has reached our display.
                    transactions.show(token, moved && transitionReveal);
                }
            }
            private void visibility(boolean hidden)throws Exception{
                Object transaction = transactions.create();
                transactions.setHidden(transaction, token, hidden);
                transactions.apply(transaction);
            }
        });
        android.util.Log.i("WorkbenchLive","RESTORE task="+id+" display="+display+" direct="+!moveThroughDisplay+" hidden=true");
        return id;
    }
    /** The engine passes the resumed task's token after checking its destination and owner. */
    void restoreFocusability(Object token) throws Exception {
        checkUser();
        if (token == null) throw new IllegalStateException("接续任务令牌不可用");
        LiveTaskTransaction transactions = new LiveTaskTransaction();
        Object transaction = transactions.create();
        transactions.setFocusableIfSupported(transaction, token, true);
        transactions.apply(transaction);
    }

    private LiveTaskCompat.Root standalone(LiveTaskCompat tasks, ComponentName component, int id)
            throws ReflectiveOperationException {
        LiveTaskCompat.Root standalone = null;
        for (LiveTaskCompat.Root root : tasks.roots()) {
            if (root.id != id) continue;
            if (standalone != null || !TaskTransactionBridge.isIsolatedTarget(root.id, id, root.displayId,
                    root.userId, ownerUser, root.activityType(), root.windowingMode(), root.children())
                    || root.baseActivity == null || !component.getPackageName().equals(root.baseActivity.getPackageName()))
                return null;
            standalone = root;
        }
        return standalone;
    }
}
