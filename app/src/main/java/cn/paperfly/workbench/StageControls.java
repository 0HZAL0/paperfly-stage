package cn.paperfly.workbench;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Navigation fitted to the rail above the app cards. */
@SuppressLint("ViewConstructor")
final class StageControls extends FrameLayout {
    private static final int BUTTON_DP = 48;
    private static final int CORNER_DP = 12;
    private static final int INSET_X_DP = 3;
    private static final int INSET_Y_DP = 8;
    private static final int THREE_BUTTONS_MIN_DP = 112;
    private static final int MENU_ICON_DP = 22;
    private static final int MENU_LABEL_GAP_DP = 6;
    private static final int MENU_SIDE_PADDING_DP = 12;

    private final LinearLayout strip, menuButton;
    private final ImageButton backButton, modeButton;
    private final TextView menuLabel;
    private final int chromeDescendantFocusability=getDescendantFocusability();
    private boolean chromeInteractive=true;

    StageControls(Context c, Runnable back, Runnable openMenu) {
        this(c, back, openMenu, null);
    }

    StageControls(Context c, Runnable back, Runnable openMenu, Runnable switchMode) {
        super(c);
        strip = new LinearLayout(c);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBackground(insetChrome(WorkbenchUi.glass(c, CORNER_DP)));
        // Insets shape the drawing without changing measurement or the button hit areas.
        strip.setPadding(0, 0, 0, 0);
        strip.setElevation(dp(2));
        GradientDrawable separator = WorkbenchUi.shape(c, WorkbenchUi.LINE, 0);
        separator.setSize(dp(1), dp(10));
        strip.setDividerDrawable(separator);
        strip.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        strip.setDividerPadding(dp(19));

        backButton = WorkbenchUi.iconButton(c, WorkbenchIcon.Kind.BACK, c.getString(R.string.stage_back_home));
        backButton.setBackground(insetChrome(WorkbenchUi.touch(c, 0, CORNER_DP)));
        backButton.setPadding(dp(6), dp(13), dp(6), dp(13));
        backButton.setOnClickListener(v -> back.run());
        strip.addView(backButton, actionSize());

        boolean modeAvailable = switchMode != null;
        String modeLabel = c.getString(modeAvailable ? R.string.stage_switch_mode : R.string.stage_switch_mode_unavailable);
        modeButton = WorkbenchUi.iconButton(c, WorkbenchIcon.Kind.MULTITASK, modeLabel);
        modeButton.setBackground(insetChrome(WorkbenchUi.touch(c, 0, CORNER_DP)));
        modeButton.setPadding(dp(6), dp(13), dp(6), dp(13));
        if (modeAvailable) {
            modeButton.setOnClickListener(v -> switchMode.run());
        } else {
            modeButton.setEnabled(false);
            modeButton.setFocusable(false);
            modeButton.setAlpha(.4f);
        }
        strip.addView(modeButton, actionSize());

        menuButton = new LinearLayout(c);
        menuButton.setGravity(Gravity.CENTER);
        menuButton.setBackground(insetChrome(WorkbenchUi.touch(c, 0, CORNER_DP)));
        menuButton.setPadding(0, 0, 0, 0);
        menuButton.setFocusable(true);
        menuButton.setOnClickListener(v -> openMenu.run());
        menuButton.setContentDescription(c.getString(R.string.stage_menu_description));
        menuButton.setTooltipText(c.getString(R.string.stage_menu_description));
        ImageView icon = WorkbenchUi.icon(c, WorkbenchIcon.Kind.MENU, WorkbenchUi.ACCENT);
        menuButton.addView(icon, new LinearLayout.LayoutParams(dp(MENU_ICON_DP), dp(MENU_ICON_DP)));
        menuLabel = WorkbenchUi.text(c, c.getString(R.string.stage_menu), 13, WorkbenchUi.INK);
        menuLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        menuLabel.setSingleLine(true);
        menuLabel.setVisibility(GONE);
        menuLabel.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams labelSize = new LinearLayout.LayoutParams(-2, -2);
        labelSize.setMarginStart(dp(MENU_LABEL_GAP_DP));
        menuButton.addView(menuLabel, labelSize);
        strip.addView(menuButton, actionSize());
        addView(strip, new LayoutParams(-2, dp(BUTTON_DP), Gravity.CENTER));
    }

    View menuAnchor() { return strip; }

    void setChromeInteractive(boolean value) {
        if (chromeInteractive == value) return;
        chromeInteractive = value;
        if (!value) clearFocus();
        setDescendantFocusability(value ? chromeDescendantFocusability : FOCUS_BLOCK_DESCENDANTS);
        setImportantForAccessibility(value ? IMPORTANT_FOR_ACCESSIBILITY_AUTO : IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        return chromeInteractive && super.dispatchTouchEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return chromeInteractive && super.dispatchGenericMotionEvent(event);
    }

    void appName(String name) {
        menuButton.setContentDescription(getContext().getString(R.string.stage_menu_current_app, name));
        menuButton.setTooltipText(getContext().getString(R.string.stage_menu_tooltip, name));
    }

    void fit(int width) {
        int button = dp(BUTTON_DP);
        int separator = dp(1);
        boolean showMode = width >= dp(THREE_BUTTONS_MIN_DP);
        boolean showBack = width >= 2 * button + separator;
        int actionWidth = showMode ? Math.min(button, (width - 2 * separator) / 3) : button;
        int menuSpace = width - (showBack ? actionWidth + separator : 0) - (showMode ? actionWidth + separator : 0);
        int labeledWidth = dp(MENU_ICON_DP) + dp(MENU_LABEL_GAP_DP) + 2 * dp(MENU_SIDE_PADDING_DP)
                + (int) Math.ceil(menuLabel.getPaint().measureText(menuLabel.getText().toString()));
        boolean showLabel = showMode && menuSpace >= labeledWidth;

        backButton.setVisibility(showBack ? VISIBLE : GONE);
        modeButton.setVisibility(showMode ? VISIBLE : GONE);
        menuLabel.setVisibility(showLabel ? VISIBLE : GONE);
        setActionWidth(backButton, actionWidth);
        setActionWidth(modeButton, actionWidth);
        setActionWidth(menuButton, showLabel ? labeledWidth : Math.min(actionWidth, menuSpace));
    }

    private LinearLayout.LayoutParams actionSize() {
        return new LinearLayout.LayoutParams(dp(BUTTON_DP), dp(BUTTON_DP));
    }

    private Drawable insetChrome(Drawable drawable) {
        return new InsetDrawable(drawable, dp(INSET_X_DP), dp(INSET_Y_DP), dp(INSET_X_DP), dp(INSET_Y_DP));
    }

    private static void setActionWidth(View view, int width) {
        LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) view.getLayoutParams();
        if (size.width == width) return;
        size.width = width;
        view.setLayoutParams(size);
    }

    private int dp(float value) { return WorkbenchUi.dp(getContext(), value); }
}
