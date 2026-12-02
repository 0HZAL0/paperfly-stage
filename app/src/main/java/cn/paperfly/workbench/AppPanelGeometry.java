package cn.paperfly.workbench;

final class AppPanelGeometry {
    private AppPanelGeometry() {}

    static int width(int safeWidth, int safeHeight, int maxWidth) {
        float fraction = safeWidth >= safeHeight ? .74f : .90f;
        return Math.max(1, Math.min(maxWidth, Math.round(safeWidth * fraction)));
    }

    static int height(int safeHeight, int availableHeight, int verticalMargin) {
        return Math.max(1, Math.min(Math.round(safeHeight * .75f), availableHeight - verticalMargin));
    }
}
