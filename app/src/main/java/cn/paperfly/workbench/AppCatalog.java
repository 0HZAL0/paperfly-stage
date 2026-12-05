package cn.paperfly.workbench;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.icu.text.Transliterator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Process-local launcher directory. Labels, search keys, and visible icons publish independently. */
final class AppCatalog {
    interface Observer {
        void directoryChanged(Snapshot snapshot);
        void iconChanged(String component);
        void installDatesChanged();
    }

    enum State { LOADING, READY, FAILED }

    static final class Entry {
        final String name, component, packageName, nameKey, section, searchKey, key;
        final int userId;

        Entry(String name, String component, String packageName, String romanized) {
            this(name,component,packageName,romanized,0);
        }

        Entry(String name, String component, String packageName, String romanized, int userId) {
            this.name = name;
            this.component = component;
            this.packageName = packageName;
            this.userId = userId;
            key = userId + ":" + component;
            nameKey = romanized.toUpperCase(Locale.ROOT).trim();
            section = !nameKey.isEmpty() && nameKey.charAt(0) >= 'A' && nameKey.charAt(0) <= 'Z'
                    ? nameKey.substring(0, 1) : "#";
            searchKey = AppSearchIndex.buildSearchKey(name, packageName, nameKey);
        }
    }

    static boolean appendDistinct(List<Entry> entries, Set<String> seen, Entry entry) {
        if (!seen.add(entry.userId + ":" + entry.packageName + "\0" + entry.name)) return false;
        entries.add(entry);
        return true;
    }

    static final class Snapshot {
        final List<Entry> entries;
        final State state;
        final boolean indexing;

        Snapshot(List<Entry> entries, State state, boolean indexing) {
            this.entries = entries;
            this.state = state;
            this.indexing = indexing;
        }
    }

    private static final class Icon {
        final Drawable.ConstantState state;
        Icon(Drawable drawable) { state = drawable == null ? null : drawable.getConstantState(); }
    }

    private static AppCatalog instance;

    static synchronized AppCatalog get(Context context) {
        if (instance == null) instance = new AppCatalog(context.getApplicationContext());
        return instance;
    }

    private final String ownPackage;
    private final Resources resources;
    private final PackageManager packages;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService directoryWorker = Executors.newSingleThreadExecutor();
    private final ExecutorService iconWorker = Executors.newFixedThreadPool(2);
    private final Set<Observer> observers = new LinkedHashSet<>();
    private final LruCache<String, Icon> icons = new LruCache<>(128);
    private final Map<String, Integer> pendingIcons = new HashMap<>();
    private volatile int generation;
    private volatile int iconGeneration;
    private Snapshot snapshot = new Snapshot(Collections.emptyList(), State.LOADING, false);
    private String locale;
    private android.os.IBinder launchService;
    private boolean started;
    private boolean readingInstalls;
    private boolean hasInstallDates;
    private Map<String, Long> installDates = Collections.emptyMap();
    private Transliterator latin;

    private AppCatalog(Context context) {
        ownPackage = context.getPackageName();
        resources = context.getResources();
        packages = context.getPackageManager();
        // Both observers live for the process so editors outside Stage share the same cache.
        new PackageEvents(context, packageName -> invalidate());
        BroadcastReceiver localeChanges = new BroadcastReceiver() {
            @Override public void onReceive(Context ignored, Intent intent) { invalidate(); }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_LOCALE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(localeChanges, filter, Context.RECEIVER_NOT_EXPORTED);
        else context.registerReceiver(localeChanges, filter);
    }

    Snapshot current() { return snapshot; }

    void prewarm() {
        String currentLocale = resources.getConfiguration().getLocales().toLanguageTags();
        IWorkbenchService service = BridgeState.service();
        android.os.IBinder binder = service == null ? null : service.asBinder();
        if (started && currentLocale.equals(locale) && launchService == binder) return;
        locale = currentLocale;
        launchService = binder;
        reload();
    }

    private void invalidate() {
        iconGeneration++;
        icons.evictAll();
        pendingIcons.clear();
        if (started) {
            locale = resources.getConfiguration().getLocales().toLanguageTags();
            reload();
        }
    }

    void retry() { reload(); }

    void observe(Observer observer) {
        observers.add(observer);
        observer.directoryChanged(snapshot);
        prewarm();
        if (snapshot.state == State.FAILED || snapshot.state == State.READY && snapshot.entries.isEmpty()) reload();
    }

    void removeObserver(Observer observer) { observers.remove(observer); }

    private void reload() {
        started = true;
        int version = ++generation;
        installDates = Collections.emptyMap();
        hasInstallDates = false;
        readingInstalls = false;
        publish(new Snapshot(snapshot.entries, State.LOADING, false));
        directoryWorker.execute(() -> loadDirectory(version));
    }

    private void loadDirectory(int version) {
        if (version != generation) return;
        List<Entry> entries = new ArrayList<>();
        try {
            Intent launchers = AppLaunchEntries.launcherIntent();
            Set<String> seen = new HashSet<>();
            for (ResolveInfo result : packages.queryIntentActivities(launchers, 0)) {
                if (version != generation) return;
                ActivityInfo activity = result.activityInfo;
                if (!AppLaunchEntries.isPublicEntry(activity) || ownPackage.equals(activity.packageName)) continue;
                String component = AppLaunchEntries.component(activity).flattenToString();
                String name = activity.packageName;
                try {
                    CharSequence label = result.loadLabel(packages);
                    if (label != null && label.length() != 0) name = label.toString();
                } catch (RuntimeException missingLabel) {
                    Log.d("AppCatalog", "Launcher label unavailable for " + component, missingLabel);
                }
                appendDistinct(entries, seen, new Entry(name, component, activity.packageName, name));
            }
            loadClones(version, entries, seen);
        } catch (RuntimeException error) {
            Log.w("AppCatalog", "Launcher query failed", error);
            main.post(() -> {
                if (version == generation) publish(new Snapshot(snapshot.entries, State.FAILED, false));
            });
            return;
        }
        List<Entry> labels = Collections.unmodifiableList(entries);
        main.post(() -> {
            if (version == generation) publish(new Snapshot(labels, State.READY, !labels.isEmpty()));
        });
        if (labels.isEmpty() || version != generation) return;
        List<Entry> indexed = new ArrayList<>(entries.size());
        try {
            if (latin == null) latin = Transliterator.getInstance("Han-Latin; Latin-ASCII");
            for (Entry entry : entries) {
                if (version != generation) return;
                indexed.add(new Entry(entry.name, entry.component, entry.packageName,
                        latin.transliterate(AppSearchIndex.prepareForTransliteration(entry.name)), entry.userId));
            }
        } catch (RuntimeException error) {
            Log.w("AppCatalog", "Pinyin index unavailable", error);
            indexed.clear();
            indexed.addAll(labels);
        }
        main.post(() -> {
            if (version == generation)
                publish(new Snapshot(Collections.unmodifiableList(indexed), State.READY, false));
        });
    }

    private void loadClones(int version, List<Entry> entries, Set<String> seen) {
        try {
            IWorkbenchService service = BridgeState.service();
            if (service == null) return;
            android.os.Bundle result = service.cloneApplications();
            if (!result.getBoolean("success")) return;
            List<String> components = result.getStringArrayList("components"), labels = result.getStringArrayList("labels");
            List<String> profiles = result.getStringArrayList("profiles");
            List<Integer> users = result.getIntegerArrayList("users");
            if (components == null || labels == null || profiles == null || users == null
                    || components.size() != labels.size() || components.size() != profiles.size()
                    || components.size() != users.size()) return;
            for (int i = 0; i < components.size(); i++) {
                if (version != generation) return;
                ComponentName name = ComponentName.unflattenFromString(components.get(i));
                int userId = users.get(i);
                if (name == null || userId <= 0 || ownPackage.equals(name.getPackageName())) continue;
                String label = labels.get(i), profile = profiles.get(i);
                appendDistinct(entries, seen, new Entry(label + " · " + profile,
                        name.flattenToString(), name.getPackageName(), label, userId));
            }
        } catch (Exception error) {
            Log.w("AppCatalog", "Clone launcher query failed", error);
        }
    }

    private void publish(Snapshot changed) {
        snapshot = changed;
        for (Observer observer : new ArrayList<>(observers)) observer.directoryChanged(changed);
    }

    Drawable icon(String key, String component, Resources resources, boolean request) {
        Icon cached = icons.get(key);
        if (cached != null) return cached.state == null ? null : cached.state.newDrawable(resources).mutate();
        if (!request) return null;
        int version = iconGeneration;
        if (pendingIcons.putIfAbsent(key, version) == null) iconWorker.execute(() -> {
            if (version != iconGeneration) return;
            Drawable drawable = null;
            ComponentName name = ComponentName.unflattenFromString(component);
            if (name != null) {
                try {
                    drawable = packages.getActivityIcon(name);
                } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                    // Frozen entries or retired icon aliases may require launcher lookup.
                }
                if (drawable == null) {
                    ActivityInfo resolved = AppLaunchEntries.find(packages, name);
                    if (resolved != null) {
                        try {
                            drawable = resolved.loadIcon(packages);
                        } catch (RuntimeException ignored) {
                            // Fall through to application icon.
                        }
                    }
                }
                if (drawable == null) {
                    try {
                        drawable = packages.getApplicationIcon(name.getPackageName());
                    } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                        // A package can disappear while a cached entry is still onscreen.
                    }
                }
            }
            Icon icon = new Icon(drawable);
            main.post(() -> {
                if (version != iconGeneration) return;
                pendingIcons.remove(key);
                icons.put(key, icon);
                for (Observer observer : new ArrayList<>(observers)) observer.iconChanged(key);
            });
        });
        return null;
    }

    Map<String, Long> installDates() { return installDates; }

    boolean readingInstallDates() { return readingInstalls; }

    void loadInstallDates() {
        if (snapshot.state != State.READY || snapshot.entries.isEmpty() || hasInstallDates || readingInstalls) return;
        int version = generation;
        List<Entry> entries = snapshot.entries;
        readingInstalls = true;
        directoryWorker.execute(() -> {
            Map<String, Long> dates = new HashMap<>();
            for (Entry entry : entries) {
                if (version != generation) return;
                try {
                    dates.put(entry.packageName, packages.getPackageInfo(entry.packageName, 0).firstInstallTime);
                } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                    // Unknown dates fall back to name order.
                }
            }
            main.post(() -> {
                if (version != generation) return;
                installDates = Collections.unmodifiableMap(dates);
                readingInstalls = false;
                hasInstallDates = true;
                for (Observer observer : new ArrayList<>(observers)) observer.installDatesChanged();
            });
        });
    }
}
