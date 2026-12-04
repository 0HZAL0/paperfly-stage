package cn.paperfly.workbench;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Two-column tablet command centre with four quick-toggle cards and mode-aware actions. */
final class StageMenu {
    interface Actions {
        void multitask();
        void freeform();
        void railActivity();
        void pairAxis();
        void focusWorkbench();
        void replaceTile();
        void dock();
        void shortcuts();
        void back();
        void fullscreen();
        void combinations();
        void appearance();
        void split();
        void newWindow();
        void memory();
        void remove();
        void exit();
    }
    private static final Object MEMORY_VALUE_TAG=new Object();
    private static final class Action {
        final WorkbenchIcon.Kind icon;final String label,description,status;final Runnable action;
        Action(WorkbenchIcon.Kind icon,String label,String description,Runnable action){this(icon,label,description,null,action);}
        Action(WorkbenchIcon.Kind icon,String label,String description,String status,Runnable action){this.icon=icon;this.label=label;this.description=description;this.status=status;this.action=action;}
    }
    static WorkbenchDialog create(Activity activity,View anchor,String app,String memory,boolean fullscreen,Actions actions){
        return create(activity,anchor,app,memory,fullscreen,false,actions);
    }
    static WorkbenchDialog create(Activity activity,View anchor,String app,String memory,boolean fullscreen,boolean multiMember,Actions actions){
        return create(activity,anchor,app,memory,fullscreen,multiMember,true,actions);
    }
    static WorkbenchDialog create(Activity activity,View anchor,String app,String memory,boolean fullscreen,boolean multiMember,boolean railActive,Actions actions){
        return create(activity,anchor,app,memory,fullscreen,multiMember,railActive,true,true,actions);
    }
    static WorkbenchDialog create(Activity activity,View anchor,String app,String memory,boolean fullscreen,boolean multiMember,boolean railActive,boolean railActivityEditable,boolean cardCommands,Actions actions){
        return create(activity,anchor,app,memory,fullscreen,multiMember,railActive,railActivityEditable,cardCommands,false,false,actions,null,null);
    }
    static WorkbenchDialog create(Activity activity,View anchor,String app,String memory,boolean fullscreen,boolean multiMember,boolean railActive,boolean railActivityEditable,boolean cardCommands,boolean parallelMode,boolean showPairAxis,Actions actions,Runnable collapseControls,String revealHint){
        boolean hasApp=app!=null;
        StageMenuPresentation presentation=new StageMenuPresentation(hasApp,multiMember,fullscreen,railActive,railActivityEditable,cardCommands,parallelMode,showPairAxis);
        WorkbenchDialog d=new WorkbenchDialog(activity,parallelMode?"多任务":"工作台",hasApp?app+(parallelMode?" · 当前窗口":" · 当前应用"):"把常用应用，放在一起",600).anchoredTo(anchor);
        topCards(d,presentation.topRows(),parallelMode,actions);
        memoryRow(d,memory,actions::memory);
        LinearLayout columns=new LinearLayout(d.getContext());columns.setBaselineAligned(false);LinearLayout.LayoutParams columnsParams=new LinearLayout.LayoutParams(-1,-2);columnsParams.topMargin=WorkbenchUi.dp(d.getContext(),12);
        if(hasApp){
            LinearLayout current=group(d,parallelMode?"当前窗口":"当前应用",presentation.currentApplicationRows(),parallelMode,actions);columns.addView(current,new LinearLayout.LayoutParams(0,-1,1));
        }
        LinearLayout workspace=group(d,parallelMode?"多任务":"工作台",presentation.workspaceRows(),parallelMode,actions);
        LinearLayout.LayoutParams workspaceParams=new LinearLayout.LayoutParams(0,-1,1);if(hasApp)workspaceParams.leftMargin=WorkbenchUi.dp(d.getContext(),10);columns.addView(workspace,workspaceParams);
        d.body.addView(columns,columnsParams);
        if(hasApp)d.action("关闭当前窗口",false,()->d.runAfterDismiss(actions::remove)).setContentDescription("关闭当前应用窗口，保留其他窗口");
        Button exit=d.action("退出工作台",false,()->d.runAfterDismiss(actions::exit));
        exit.setTextColor(WorkbenchUi.DANGER);
        exit.setBackground(WorkbenchUi.touchBorder(d.getContext(),WorkbenchUi.DANGER_SURFACE,0x44ff8c82,14));
        return d;
    }
    static void updateMemorySummary(WorkbenchDialog dialog,String memory){
        TextView value=dialog.body.findViewWithTag(MEMORY_VALUE_TAG);if(value==null)return;
        value.setText(memory);View row=(View)value.getParent();row.setContentDescription("内存占用，"+memory+"，点击查看详情");
    }
    private static void topCards(WorkbenchDialog d,List<StageMenuPresentation.Row> rows,boolean parallelMode,Actions actions){
        Context c=d.getContext();LinearLayout cards=new LinearLayout(c);cards.setBaselineAligned(false);
        for(StageMenuPresentation.Row row:rows){
            Action action=action(row,parallelMode,actions);LinearLayout card=WorkbenchUi.column(c);card.setGravity(Gravity.CENTER);
            card.setPadding(WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,10),WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,10));
            boolean active=row.accentBackground();
            card.setBackground(WorkbenchUi.touchBorder(c,row.backgroundColor(),active?0x66ffffff:WorkbenchUi.LINE,18));
            card.setFocusable(true);card.setEnabled(row.enabled);card.setAlpha(row.enabled?1f:.38f);
            card.setContentDescription(row.contentDescription(action.description));card.setTooltipText(action.description);
            FrameLayout badge=new FrameLayout(c);
            badge.setBackground(WorkbenchUi.shape(c,active?0x1c0b192c:0x1cffffff,11));
            badge.addView(WorkbenchUi.icon(c,action.icon,row.iconColor()),new FrameLayout.LayoutParams(WorkbenchUi.dp(c,19),WorkbenchUi.dp(c,19),Gravity.CENTER));
            card.addView(badge,new LinearLayout.LayoutParams(WorkbenchUi.dp(c,32),WorkbenchUi.dp(c,32)));
            TextView label=WorkbenchUi.text(c,action.label,13,row.labelColor());label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));label.setGravity(Gravity.CENTER);label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams=new LinearLayout.LayoutParams(-1,-2);labelParams.topMargin=WorkbenchUi.dp(c,6);card.addView(label,labelParams);
            if(action.status!=null){
                TextView state=WorkbenchUi.text(c,action.status,11,active?0xb80b192c:WorkbenchUi.MUTED);
                state.setGravity(Gravity.CENTER);state.setMaxLines(1);
                LinearLayout.LayoutParams stateParams=new LinearLayout.LayoutParams(-1,-2);stateParams.topMargin=WorkbenchUi.dp(c,2);card.addView(state,stateParams);
            }
            card.setOnClickListener(v->d.runAfterDismiss(action.action));
            LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(0,WorkbenchUi.dp(c,100),1);if(cards.getChildCount()>0)cardParams.leftMargin=WorkbenchUi.dp(c,7);cards.addView(card,cardParams);
        }
        d.body.addView(cards);
    }
    private static void memoryRow(WorkbenchDialog d,String memory,Runnable action){
        Context c=d.getContext();LinearLayout row=WorkbenchUi.row(c,WorkbenchIcon.Kind.MEMORY,"内存占用",null,false,false);
        row.setMinimumHeight(WorkbenchUi.dp(c,52));
        row.setBackground(WorkbenchUi.touchBorder(c,WorkbenchUi.GROUP,0x1effffff,14));
        row.setContentDescription("内存占用，"+memory+"，点击查看详情");row.setTooltipText("查看内存详情");
        TextView value=WorkbenchUi.text(c,memory,14,WorkbenchUi.ACCENT);value.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));value.setMaxLines(1);value.setTag(MEMORY_VALUE_TAG);
        LinearLayout.LayoutParams valueParams=new LinearLayout.LayoutParams(-2,-2);valueParams.leftMargin=WorkbenchUi.dp(c,12);row.addView(value,valueParams);
        ImageView next=WorkbenchUi.icon(c,WorkbenchIcon.Kind.NEXT,WorkbenchUi.MUTED);
        LinearLayout.LayoutParams nextParams=new LinearLayout.LayoutParams(WorkbenchUi.dp(c,15),WorkbenchUi.dp(c,15));nextParams.leftMargin=WorkbenchUi.dp(c,6);row.addView(next,nextParams);
        LinearLayout.LayoutParams rowParams=new LinearLayout.LayoutParams(-1,-2);rowParams.topMargin=WorkbenchUi.dp(c,10);d.body.addView(row,rowParams);
        row.setOnClickListener(v->d.runAfterDismiss(action));
    }
    private static LinearLayout group(WorkbenchDialog d,String label,List<StageMenuPresentation.Row> rows,boolean parallelMode,Actions actions){
        Context c=d.getContext();LinearLayout group=WorkbenchUi.column(c);
        group.setBackground(WorkbenchUi.groupCard(c,16));
        group.setPadding(WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,10),WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,8));
        TextView heading=WorkbenchUi.text(c,label,12,WorkbenchUi.MUTED);heading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));heading.setPadding(WorkbenchUi.dp(c,8),0,0,WorkbenchUi.dp(c,6));group.addView(heading);
        for(StageMenuPresentation.Row row:rows)command(d,group,action(row,parallelMode,actions));
        return group;
    }
    private static Action action(StageMenuPresentation.Row row,boolean parallelMode,Actions actions){
        switch(row.command){
            case MULTITASK:return new Action(WorkbenchIcon.Kind.MULTITASK,row.label,row.checked?"返回工作台侧栏布局":"最多四个窗口同时平铺",row.checked?"已开启":"工作台",actions::multitask);
            case LAYOUT:return new Action(WorkbenchIcon.Kind.APPS,row.label,"分屏或自由排列",actions::freeform);
            case SPLIT_CARD:return new Action(WorkbenchIcon.Kind.SPLIT,row.label,"编辑组内应用",actions::split);
            case NEW_WINDOW:return new Action(WorkbenchIcon.Kind.PLUS,row.label,"多开一个同应用窗口",actions::newWindow);
            case PARALLEL_PAIR_AXIS:return new Action(WorkbenchIcon.Kind.LAYOUT_GRID,row.label,"切换 2 / 3 / 4 窗排列",actions::pairAxis);
            case FOCUS_WORKBENCH:return new Action(WorkbenchIcon.Kind.FULLSCREEN,row.label,"切回工作台并聚焦此应用",actions::focusWorkbench);
            case REPLACE_TILE:return new Action(WorkbenchIcon.Kind.SWITCH_MODE,row.label,"选择新应用放入此格",actions::replaceTile);
            case BACK_APP:return new Action(WorkbenchIcon.Kind.BACK,row.label,"发送一次返回",actions::back);
            case WORKSPACE_FULLSCREEN:return new Action(WorkbenchIcon.Kind.FULLSCREEN,row.label,
                    parallelMode?(row.checked?"恢复顶部状态栏":"隐藏顶部状态栏"):(row.checked?"恢复 Dock 与普通布局":"收起 Dock，铺满主区"),
                    parallelMode?(row.checked?"已隐藏状态栏":"显示状态栏"):(row.checked?"已开启":"常规视图"),actions::fullscreen);
            case RAIL_ACTIVITY:return new Action(WorkbenchIcon.Kind.LIVE,row.label,
                    !row.enabled?"多任务模式无侧栏":row.checked?"侧栏画面持续更新，功耗增加":"暂停侧栏画面，降低功耗，点选时恢复",
                    !row.enabled?"无侧栏":row.checked?"功耗增加":"降低功耗",actions::railActivity);
            case APPEARANCE:return new Action(WorkbenchIcon.Kind.APPEARANCE,row.label,"外观、背景与显示比例","定制样式",actions::appearance);
            case DOCK_SETTINGS:return new Action(WorkbenchIcon.Kind.DOCK,row.label,"固定与自动隐藏",actions::dock);
            case APP_COMBINATIONS:return new Action(WorkbenchIcon.Kind.COLLECTION,row.label,"保存与一键打开",actions::combinations);
            case SHORTCUTS:return new Action(WorkbenchIcon.Kind.KEYBOARD,row.label,"查看操作方式",actions::shortcuts);
            default:throw new AssertionError(row.command);
        }
    }
    private static void command(WorkbenchDialog d,LinearLayout group,Action action){
        Context c=d.getContext();LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(WorkbenchUi.dp(c,58));row.setPadding(WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,6),WorkbenchUi.dp(c,8),WorkbenchUi.dp(c,6));
        row.setBackground(WorkbenchUi.touch(c,0,12));row.setFocusable(true);row.setContentDescription(action.label+"，"+action.description);row.setTooltipText(action.description);
        FrameLayout badge=new FrameLayout(c);badge.setBackground(WorkbenchUi.shape(c,WorkbenchUi.FIELD,10));ImageView icon=WorkbenchUi.icon(c,action.icon,WorkbenchUi.ACCENT);
        FrameLayout.LayoutParams iconParams=new FrameLayout.LayoutParams(WorkbenchUi.dp(c,19),WorkbenchUi.dp(c,19),Gravity.CENTER);badge.addView(icon,iconParams);row.addView(badge,new LinearLayout.LayoutParams(WorkbenchUi.dp(c,36),WorkbenchUi.dp(c,36)));
        LinearLayout words=WorkbenchUi.column(c);TextView label=WorkbenchUi.text(c,action.label,15,WorkbenchUi.INK);label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(label);
        TextView detail=WorkbenchUi.text(c,action.description,12,WorkbenchUi.MUTED);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);detail.setPadding(0,WorkbenchUi.dp(c,3),0,0);words.addView(detail);
        LinearLayout.LayoutParams wordsParams=new LinearLayout.LayoutParams(0,-2,1);wordsParams.leftMargin=WorkbenchUi.dp(c,10);row.addView(words,wordsParams);group.addView(row);row.setOnClickListener(v->d.runAfterDismiss(action.action));
    }
}
