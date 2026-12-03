package cn.paperfly.workbench;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/** Looks up effective launch entries while leaving the saved component and window ID intact. */
final class AppLaunchEntries {
    private AppLaunchEntries() {}

    static Intent launcherIntent() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    }

    static boolean isPublicEntry(ActivityInfo info) {
        // These PackageManager queries already apply the user's enabled overrides.
        // ActivityInfo.enabled can still describe the alias's manifest default.
        return info != null && info.packageName != null && info.name != null
                && info.applicationInfo != null && info.applicationInfo.enabled && info.exported;
    }

    static ActivityInfo find(PackageManager packages, ComponentName saved) {
        if (saved == null) return null;
        try {
            try {
                ActivityInfo info = packages.getActivityInfo(saved, 0);
                return isPublicEntry(info) ? info : null;
            } catch (PackageManager.NameNotFoundException unavailable) {
                // A package update or an icon change can retire the saved entry.
                Intent launchers = launcherIntent().setPackage(saved.getPackageName());
                for (ResolveInfo result : packages.queryIntentActivities(launchers, 0)) {
                    ActivityInfo info = result.activityInfo;
                    if (isPublicEntry(info) && saved.getPackageName().equals(info.packageName)) return info;
                }
            }
        } catch (RuntimeException unavailable) {
            // Treat a failed package lookup as temporarily unavailable, including during updates.
        }
        return null;
    }

    static ComponentName component(ActivityInfo info) {
        return new ComponentName(info.packageName, info.name);
    }

    static String label(PackageManager packages, ActivityInfo info) {
        try {
            CharSequence label = info.loadLabel(packages);
            if (label != null && label.length() > 0) return label.toString();
        } catch (RuntimeException unavailable) {
            // Label resources can change while an app is updating.
        }
        return info.packageName;
    }
}
