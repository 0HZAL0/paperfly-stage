package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Shell-side adapter that removes owned display tasks and force-stops closed apps. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LiveTaskTermination {
    private static final long FORCE_STOP_COMMAND_TIMEOUT_SECONDS = 5;

    private LiveTaskTermination() {}

    static final class Result {
        final int removedTasks;
        final boolean forceStopped;
        final boolean needsFallbackHandoff;

        Result(int removedTasks, boolean forceStopped, boolean needsFallbackHandoff) {
            this.removedTasks = removedTasks;
            this.forceStopped = forceStopped;
            this.needsFallbackHandoff = needsFallbackHandoff;
        }
    }

    static Result terminate(int ownedDisplayId, String targetPackage, int targetUser, int knownTaskId,
                            Collection<TaskTerminationPolicy.PeerWindow> remainingWindows,
                            Collection<Integer> remainingTaskIds) {
        List<TaskTerminationPolicy.OwnedTask> snapshot = snapshotDisplayTasks(ownedDisplayId);
        TaskTerminationPolicy.Plan plan = TaskTerminationPolicy.plan(
                ownedDisplayId, targetPackage, targetUser, knownTaskId,
                snapshot, remainingWindows, remainingTaskIds);
        int removed = 0;
        for (int taskId : plan.taskIdsToRemove) {
            if (removeTask(taskId)) removed++;
        }
        boolean forceStopped = false;
        if (plan.forceStop) {
            forceStopped = forceStopPackage(targetPackage, targetUser);
        }
        boolean hasRemaining = plan.hasOtherTasksOnDisplay || hasRemainingTasksOnDisplay(ownedDisplayId);
        return new Result(removed, forceStopped, hasRemaining);
    }

    private static List<TaskTerminationPolicy.OwnedTask> snapshotDisplayTasks(int displayId) {
        List<TaskTerminationPolicy.OwnedTask> result = new ArrayList<>();
        if (displayId <= 0) return result;
        try {
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            for (LiveTaskCompat.Root root : tasks.rootsOnDisplay(displayId)) {
                String basePkg = root.baseActivity == null ? null : root.baseActivity.getPackageName();
                String topPkg = root.topActivity == null ? null : root.topActivity.getPackageName();
                result.add(new TaskTerminationPolicy.OwnedTask(
                        root.id, root.displayId, root.userId, basePkg, topPkg));
            }
        } catch (Exception | LinkageError error) {
            Log.w("WorkbenchLive", "Unable to inspect display tasks before close display=" + displayId, error);
        }
        return result;
    }

    private static boolean hasRemainingTasksOnDisplay(int displayId) {
        if (displayId <= 0) return false;
        try {
            LiveTaskCompat tasks = LiveTaskCompat.connect();
            return !tasks.rootsOnDisplay(displayId).isEmpty();
        } catch (Exception | LinkageError error) {
            Log.w("WorkbenchLive", "Unable to confirm display cleared before release display=" + displayId, error);
            return true;
        }
    }

    private static boolean removeTask(int taskId) {
        if (taskId < 0) return false;
        try {
            Object atm = Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
            if (atm != null) {
                Method remove = atm.getClass().getMethod("removeTask", int.class);
                Object result = remove.invoke(atm, taskId);
                return !(result instanceof Boolean) || (Boolean) result;
            }
        } catch (NoSuchMethodException ignored) {
            // Fall through to ActivityManager.removeTask for older Android builds.
        } catch (Exception | LinkageError error) {
            Log.w("WorkbenchLive", "ATM.removeTask failed task=" + taskId, error);
        }
        try {
            Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
            if (am != null) {
                Method remove = am.getClass().getMethod("removeTask", int.class);
                Object result = remove.invoke(am, taskId);
                return !(result instanceof Boolean) || (Boolean) result;
            }
        } catch (Exception | LinkageError error) {
            Log.w("WorkbenchLive", "AM.removeTask failed task=" + taskId, error);
        }
        return false;
    }

    private static boolean forceStopPackage(String packageName, int userId) {
        if (packageName == null || packageName.isEmpty()
                || TaskTerminationPolicy.WORKBENCH_PACKAGE.equals(packageName)
                || userId < 0) {
            return false;
        }
        try {
            Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
            if (am != null) {
                Method forceStop = am.getClass().getMethod("forceStopPackage", String.class, int.class);
                forceStop.invoke(am, packageName, userId);
                return true;
            }
        } catch (Exception | LinkageError error) {
            Log.w("WorkbenchLive", "AM.forceStopPackage failed pkg=" + packageName + " user=" + userId, error);
        }
        return forceStopViaCommand(packageName, userId);
    }

    private static boolean forceStopViaCommand(String packageName, int userId) {
        Process process = null;
        try {
            process = new ProcessBuilder("am", "force-stop", "--user", String.valueOf(userId), packageName)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(FORCE_STOP_COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                Log.w("WorkbenchLive", "am force-stop timed out pkg=" + packageName + " user=" + userId);
                return false;
            }
            return process.exitValue() == 0;
        } catch (Exception error) {
            Log.w("WorkbenchLive", "am force-stop failed pkg=" + packageName + " user=" + userId, error);
            return false;
        } finally {
            if (process != null) process.destroy();
        }
    }
}
