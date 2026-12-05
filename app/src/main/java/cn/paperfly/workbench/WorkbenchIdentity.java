package cn.paperfly.workbench;

final class WorkbenchIdentity {
    static final String UPSTREAM_PACKAGE = "cn.paperfly.workbench";

    private WorkbenchIdentity() {}

    static boolean isWorkbench(String packageName) {
        return UPSTREAM_PACKAGE.equals(packageName) || BuildConfig.APPLICATION_ID.equals(packageName);
    }
}
