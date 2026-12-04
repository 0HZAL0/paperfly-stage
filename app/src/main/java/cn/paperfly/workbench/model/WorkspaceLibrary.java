package cn.paperfly.workbench.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Auto-saved current draft and explicitly saved recipes have separate ownership. */
public final class WorkspaceLibrary {
    public enum PortraitChoice { FOLLOW, PORTRAIT }

    private static final Pattern PACKAGE_NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)*");
    public final WorkspaceDefinition current;
    public final List<WorkspaceDefinition> saved;
    public final Map<String, PortraitChoice> portraitChoices;
    public final boolean autoImportRecentApps;

    public WorkspaceLibrary(WorkspaceDefinition current, List<WorkspaceDefinition> saved) {
        this(current, saved, Collections.emptyMap());
    }

    public WorkspaceLibrary(WorkspaceDefinition current, List<WorkspaceDefinition> saved,
                            Map<String, PortraitChoice> portraitChoices) {
        this(current, saved, portraitChoices, false);
    }

    public WorkspaceLibrary(WorkspaceDefinition current, List<WorkspaceDefinition> saved,
                            Map<String, PortraitChoice> portraitChoices, boolean autoImportRecentApps) {
        if (!WorkspaceDefinition.CURRENT_ID.equals(current.id)) throw new IllegalArgumentException("Invalid draft ID");
        HashSet<String> ids = new HashSet<>();
        ids.add(current.id);
        for (WorkspaceDefinition definition : saved)
            if (!ids.add(definition.id)) throw new IllegalArgumentException("Duplicate workspace ID");
        this.current = current;
        this.saved = Collections.unmodifiableList(new ArrayList<>(saved));
        Map<String, PortraitChoice> choices = new LinkedHashMap<>();
        for (Map.Entry<String, PortraitChoice> entry : portraitChoices.entrySet()) {
            validatePackageName(entry.getKey());
            if (entry.getValue() == null) throw new IllegalArgumentException("Invalid portrait choice");
            choices.put(entry.getKey(), entry.getValue());
        }
        this.portraitChoices = Collections.unmodifiableMap(choices);
        this.autoImportRecentApps = autoImportRecentApps;
    }

    public boolean shouldAutoImportRecentApps() {
        return autoImportRecentApps && current.cards.isEmpty();
    }

    public WorkspaceLibrary withAutoImportRecentApps(boolean enabled) {
        return autoImportRecentApps == enabled ? this : new WorkspaceLibrary(current, saved, portraitChoices, enabled);
    }

    public WorkspaceLibrary withCurrent(WorkspaceDefinition draft) {
        return new WorkspaceLibrary(draft, saved, portraitChoices, autoImportRecentApps);
    }

    public WorkspaceLibrary withSaved(List<WorkspaceDefinition> recipes) {
        return new WorkspaceLibrary(current, recipes, portraitChoices, autoImportRecentApps);
    }

    /** Choices are shared across the draft and saved recipes. Null restores the undecided state. */
    public WorkspaceLibrary withPortraitChoice(String packageName, PortraitChoice choice) {
        validatePackageName(packageName);
        if (portraitChoices.get(packageName) == choice) return this;
        Map<String, PortraitChoice> choices = new LinkedHashMap<>(portraitChoices);
        if (choice == null) choices.remove(packageName);
        else choices.put(packageName, choice);
        return new WorkspaceLibrary(current, saved, choices, autoImportRecentApps);
    }

    private static void validatePackageName(String packageName) {
        if (packageName == null || !PACKAGE_NAME.matcher(packageName).matches())
            throw new IllegalArgumentException("Invalid package name");
    }
}
