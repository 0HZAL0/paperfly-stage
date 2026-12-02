package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Shell-only task visibility transactions for displays already validated by the engine. */
@SuppressLint({"PrivateApi","BlockedPrivateApi"})
final class LiveTaskVisibility implements LiveWindowActivity.Backend {
    private final Object manager,organizer;
    private final Class<?> transactionType,tokenType;

    LiveTaskVisibility()throws Exception{
        manager=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
        transactionType=Class.forName("android.window.WindowContainerTransaction");
        tokenType=Class.forName("android.window.WindowContainerToken");
        organizer=Class.forName("android.window.WindowOrganizer").getConstructor().newInstance();
    }

    @Override public List<LiveWindowActivity.Task> snapshot()throws Exception{
        List<?> roots=(List<?>)manager.getClass().getMethod("getAllRootTaskInfos").invoke(manager);
        List<LiveWindowActivity.Task> result=new ArrayList<>();
        for(Object root:roots){
            Class<?> type=root.getClass();
            result.add(new LiveWindowActivity.Task(
                    type.getField("taskId").getInt(root),type.getField("displayId").getInt(root),
                    type.getField("userId").getInt(root),type.getField("token").get(root),
                    type.getField("isFocused").getBoolean(root)));
        }
        return result;
    }

    @Override public void apply(List<LiveWindowActivity.Task> tasks,boolean active,Set<Object> inputTokens)throws Exception{
        Object transaction=transactionType.getConstructor().newInstance();
        for(LiveWindowActivity.Task task:tasks){
            transactionType.getMethod("setHidden",tokenType,boolean.class)
                    .invoke(transaction,task.token,!active);
            if(inputTokens.contains(task.token))transactionType.getMethod("setFocusable",tokenType,boolean.class)
                    .invoke(transaction,task.token,active);
        }
        organizer.getClass().getMethod("applyTransaction",transactionType).invoke(organizer,transaction);
        Log.i("WorkbenchLive","VISIBILITY active="+active+" tasks="+tasks.size()+" inputTokens="+inputTokens.size());
    }
}
