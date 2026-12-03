package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** An inline notice that fits entirely in the unused space beside an app. */
final class PortraitLayoutHint extends LinearLayout {
    private static final int MIN_WIDTH_DP = 150;
    private static final int MAX_WIDTH_DP = 190;
    private static final int EDGE_INSET_DP = 8;

    private final TextView notice;
    private final Button primary;
    private final Button secondary;
    private int noticeText;
    private Runnable acceptAction;
    private Runnable followAction;

    PortraitLayoutHint(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setVisibility(GONE);
        int padding = dp(12);
        setPadding(padding, padding, padding, padding);
        setBackground(WorkbenchUi.panel(context, 14));
        setOutlineProvider(null);

        notice = WorkbenchUi.text(context, "", 13, WorkbenchUi.INK);
        notice.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        addView(notice, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        primary = WorkbenchUi.button(context, "", true);
        primary.setOnClickListener(view -> {
            if (acceptAction != null) acceptAction.run();
        });
        addView(primary, actionParams(10));

        secondary = WorkbenchUi.button(context, "", false);
        secondary.setOnClickListener(view -> {
            if (followAction != null) followAction.run();
        });
        addView(secondary, actionParams(6));
    }

    // The scene bounds start at the physical left edge in both layout directions.
    @SuppressLint("RtlHardcoded")
    void show(StageLayout.Bounds outer, StageLayout.Bounds content, boolean suggestFullscreen,
              Runnable accept, Runnable follow) {
        if (content == null || content.width() <= 0 || content.height() <= 0
                || content.left >= outer.right || content.right <= outer.left) {
            hide();
            return;
        }

        float leftSpace = content.left - outer.left;
        float rightSpace = outer.right - content.right;
        boolean placeLeft = leftSpace >= rightSpace;
        int inset = dp(EDGE_INSET_DP);
        int gapStart = (int) Math.ceil(placeLeft ? outer.left : content.right) + inset;
        int gapEnd = (int) Math.floor(placeLeft ? content.left : outer.right) - inset;
        int width = Math.min(dp(MAX_WIDTH_DP), gapEnd - gapStart);
        if (width < dp(MIN_WIDTH_DP) || !(getLayoutParams() instanceof FrameLayout.LayoutParams position)) {
            hide();
            return;
        }

        setLabels(suggestFullscreen);
        measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        int height = getMeasuredHeight();
        int topEdge = (int) Math.ceil(outer.top) + inset;
        int bottomEdge = (int) Math.floor(outer.bottom) - inset;
        if (height > bottomEdge - topEdge) {
            hide();
            return;
        }

        int left = gapStart + (gapEnd - gapStart - width) / 2;
        int top = topEdge + (bottomEdge - topEdge - height) / 2;
        if (position.width != width || position.height != height || position.leftMargin != left
                || position.topMargin != top || position.gravity != (Gravity.LEFT | Gravity.TOP)) {
            position.gravity = Gravity.LEFT | Gravity.TOP;
            position.width = width;
            position.height = height;
            position.leftMargin = left;
            position.topMargin = top;
            setLayoutParams(position);
        }
        acceptAction = accept;
        followAction = follow;
        setVisibility(VISIBLE);
    }

    void hide() {
        setVisibility(GONE);
        acceptAction = null;
        followAction = null;
    }

    private void setLabels(boolean fullscreen) {
        int text = fullscreen ? R.string.portrait_hint_small : R.string.portrait_hint_narrow;
        if (noticeText == text) return;
        noticeText = text;
        notice.setText(text);
        primary.setText(fullscreen ? R.string.portrait_hint_fullscreen : R.string.portrait_hint_use_portrait);
        secondary.setText(fullscreen ? R.string.portrait_hint_dismiss : R.string.portrait_hint_keep_current);
    }

    private LinearLayout.LayoutParams actionParams(int topMarginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMarginDp);
        return params;
    }

    private int dp(int value) {
        return WorkbenchUi.dp(getContext(), value);
    }
}
