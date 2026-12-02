package cn.paperfly.workbench;

/** Keeps input ownership with the selected card instead of an older virtual display. */
final class LiveFocusPolicy {
    private LiveFocusPolicy() {}

    static int withSharedFocus(int flags,int independentFocusFlag){
        return flags & ~independentFocusFlag;
    }
}
