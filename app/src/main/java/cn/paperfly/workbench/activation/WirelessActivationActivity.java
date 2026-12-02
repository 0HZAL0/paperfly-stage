package cn.paperfly.workbench.activation;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import cn.paperfly.workbench.MainActivity;

/** A task-oriented connection wizard; all pairing and service behavior stays in the activation model. */
public final class WirelessActivationActivity extends Activity implements WirelessActivation.Listener {
    private WirelessActivation activation;
    private TextView statusHeadline,status,advancedToggle;
    private View statusDot;
    private EditText pairingPort,code,connectPort;
    private Button prepare,pair,connect,automaticConnect,cancel;
    private LinearLayout advanced;
    private boolean launchSettingsAfterPermission,resumed,returnAfterActivation,navigatingHome,advancedVisible;
    static final String RETURN_AFTER_ACTIVATION="return_after_activation";
    private static final String SHOW_ADVANCED="show_advanced";
    private static final int PAPER=0xfff4f5f7,INK=0xff14161a,MUTED=0xff606670,STEEL=0xff22252b,ICE=0xffeaecf0;
    private View step1Bar,step2Bar,step3Bar;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);returnAfterActivation=(state!=null&&state.getBoolean(RETURN_AFTER_ACTIVATION))||getIntent().getBooleanExtra(RETURN_AFTER_ACTIVATION,false);
        advancedVisible=state!=null&&state.getBoolean(SHOW_ADVANCED);activation=WirelessActivation.get(this);getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setBackgroundColor(PAPER);
        LinearLayout outer=column();outer.setGravity(Gravity.CENTER_HORIZONTAL);scroll.addView(outer);
        int width=getWindowManager().getCurrentWindowMetrics().getBounds().width();boolean wide=width>=dp(760);
        LinearLayout box=column();box.setPadding(dp(24),dp(16),dp(24),dp(28));outer.addView(box,new LinearLayout.LayoutParams(Math.min(width,dp(980)),-2));setContentView(scroll);
        LinearLayout navigation=row();Button back=button("‹  首页",false);back.setOnClickListener(v->home());navigation.addView(back,new LinearLayout.LayoutParams(-2,dp(48)));
        TextView local=text("安全连接 · 仅限本机",13,MUTED,false);local.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);navigation.addView(local,new LinearLayout.LayoutParams(0,dp(48),1));box.addView(navigation);

        LinearLayout content=new LinearLayout(this);content.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);content.setGravity(Gravity.TOP);add(box,content,20);
        LinearLayout intro=column(),actions=column();
        if(wide){content.addView(intro,new LinearLayout.LayoutParams(0,-2,.9f));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,-2,1.1f);ap.leftMargin=dp(32);content.addView(actions,ap);}
        else{content.addView(intro,new LinearLayout.LayoutParams(-1,-2));content.addView(actions,new LinearLayout.LayoutParams(-1,-2));}

        ImageView mark=new ImageView(this);mark.setImageResource(cn.paperfly.workbench.R.drawable.ic_workbench);intro.addView(mark,new LinearLayout.LayoutParams(dp(64),dp(64)));
        add(intro,text("开启工作台",32,INK,true),20);add(intro,text("在这台平板上完成一次安全连接，即可把多个应用放在一起使用。",16,MUTED,false),12);
        LinearLayout stateCard=card(ICE);stateCard.setPadding(dp(18),dp(16),dp(18),dp(16));
        LinearLayout stateRow=row();statusDot=new View(this);GradientDrawable dot=round(STEEL);dot.setShape(GradientDrawable.OVAL);statusDot.setBackground(dot);stateRow.addView(statusDot,new LinearLayout.LayoutParams(dp(10),dp(10)));
        statusHeadline=text("正在检查连接…",17,INK,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,-2,1);hp.leftMargin=dp(12);stateRow.addView(statusHeadline,hp);
        cancel=button("取消",false);cancel.setOnClickListener(v->service(WirelessActivationService.CANCEL,null,0));cancel.setVisibility(View.GONE);stateRow.addView(cancel,new LinearLayout.LayoutParams(dp(76),dp(44)));stateCard.addView(stateRow);
        status=text("",14,MUTED,false);status.setPadding(dp(22),dp(8),0,0);stateCard.addView(status);add(intro,stateCard,24);
        TextView privacy=text("配对信息仅保存在本机，不会上传。连接完成后即可进入工作台。",13,MUTED,false);add(intro,privacy,18);

        LinearLayout connectCard=card(Color.WHITE);connectCard.setPadding(dp(22),dp(22),dp(22),dp(22));
        connectCard.addView(text("开始使用",21,INK,true));add(connectCard,text("之前连接过这台平板，直接继续即可。",14,MUTED,false),8);
        automaticConnect=button("连接并继续",true);automaticConnect.setOnClickListener(v->{if(ActivationPresentation.primaryAction(activation.snapshot().ready)==ActivationPresentation.PrimaryAction.ENTER_WORKBENCH){startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();}else service(WirelessActivationService.CONNECT,null,0);});add(connectCard,automaticConnect,18);
        prepare=button("首次连接 / 重新配对",false);prepare.setOnClickListener(v->requestPreparation());add(connectCard,prepare,10);add(actions,connectCard,0);

        LinearLayout guide=card(0xffeceef2);guide.setPadding(dp(20),dp(18),dp(20),dp(18));guide.addView(text("3 步完成首次连接",17,INK,true));
        LinearLayout steps=row();
        step1Bar=stepPill(STEEL);step2Bar=stepPill(0x2822252b);step3Bar=stepPill(0x2822252b);
        steps.addView(step1Bar,stepParams(false));steps.addView(step2Bar,stepParams(true));steps.addView(step3Bar,stepParams(true));
        add(guide,steps,10);
        add(guide,text("1. 在开发者选项中开启“无线调试”\n2. 选择“使用配对码配对”，保持弹窗打开\n3. 下拉通知，在激活通知中输入 6 位配对码",14,INK,false),12);
        if(AdbPrerequisites.needsChargingGuide(android.os.Build.MANUFACTURER))add(guide,text("荣耀 / 华为还需开启“仅充电模式下允许 ADB 调试”，避免拔线后调试服务停止。",13,MUTED,false),12);
        Button settings=button("打开无线调试设置",false);settings.setOnClickListener(v->openSettings());add(guide,settings,12);add(actions,guide,14);

        advancedToggle=text("高级选项  ›",14,STEEL,true);advancedToggle.setGravity(Gravity.CENTER_VERTICAL);advancedToggle.setPadding(dp(4),dp(14),dp(4),dp(14));advancedToggle.setFocusable(true);advancedToggle.setBackground(touch(0,12));advancedToggle.setOnClickListener(v->showAdvanced(!advancedVisible));actions.addView(advancedToggle);
        advanced=column();advanced.setPadding(dp(16),dp(4),dp(16),dp(16));advanced.setBackground(round(Color.WHITE));
        add(advanced,text("仅在自动发现不可用时填写端口。手动配对时请分屏显示系统设置和本页，并保持配对弹窗打开。",13,MUTED,false),8);
        pairingPort=field(advanced,"配对端口（通常自动发现）",false);code=field(advanced,"6 位配对码",true);code.setSaveEnabled(false);code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        pair=button("配对并连接",true);pair.setOnClickListener(v->{
            try{int port=PairingInput.port(pairingPort.getText().toString());String input=code.getText().toString();PairingInput.parse(input,port);code.setText("");service(WirelessActivationService.PAIR,input,port);}
            catch(IllegalArgumentException error){Toast.makeText(this,error.getMessage(),Toast.LENGTH_LONG).show();}
        });add(advanced,pair,10);
        connectPort=field(advanced,"连接端口（不是配对端口）",false);
        connect=button("使用连接端口连接",false);connect.setOnClickListener(v->{try{service(WirelessActivationService.CONNECT,null,PairingInput.port(connectPort.getText().toString()));}
            catch(IllegalArgumentException error){Toast.makeText(this,error.getMessage(),Toast.LENGTH_LONG).show();}});add(advanced,connect,10);
        Button licenses=button("开源组件许可",false);licenses.setOnClickListener(v->showLicenses());add(advanced,licenses,8);actions.addView(advanced);showAdvanced(advancedVisible);
    }
    private void requestPreparation(){
        if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            launchSettingsAfterPermission=true;requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},92);
        }else prepare();
    }
    private void showAdvanced(boolean show){advancedVisible=show;if(advanced!=null)advanced.setVisibility(show?View.VISIBLE:View.GONE);if(advancedToggle!=null)advancedToggle.setText(show?"收起高级选项  ⌃":"高级选项  ›");}
    private void home(){startActivity(new Intent(this,MainActivity.class).putExtra(MainActivity.EXTRA_SHOW_HOME,true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();}
    private void prepare(){service(WirelessActivationService.PREPARE,null,0);openSettings();}
    private void openSettings(){
        Intent direct=new Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try{startActivity(direct);}catch(Exception error){try{startActivity(new Intent().setClassName("com.android.settings","com.android.settings.Settings$WirelessDebuggingActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
        catch(Exception unavailable){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).putExtra(":settings:fragment_args_key","toggle_adb_wireless").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
            catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}}}
    }
    private void service(String action,String code,int port){
        returnAfterActivation=!WirelessActivationService.CANCEL.equals(action);getIntent().putExtra(RETURN_AFTER_ACTIVATION,returnAfterActivation);
        Intent intent=new Intent(this,WirelessActivationService.class).setAction(action).putExtra("port",port);if(code!=null)intent.putExtra("code",code);
        try{startForegroundService(intent);}catch(RuntimeException error){Toast.makeText(this,"无法启动连接，请保持 App 在前台后重试",Toast.LENGTH_LONG).show();}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);if(request==92&&launchSettingsAfterPermission){launchSettingsAfterPermission=false;
            if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)prepare();else{showAdvanced(true);Toast.makeText(this,"通知未开启，可在高级选项中手动配对",Toast.LENGTH_LONG).show();}}
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean(RETURN_AFTER_ACTIVATION,returnAfterActivation);out.putBoolean(SHOW_ADVANCED,advancedVisible);}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);returnAfterActivation|=intent.getBooleanExtra(RETURN_AFTER_ACTIVATION,false);returnHomeIfReady(activation.snapshot());}
    @Override protected void onResume(){super.onResume();resumed=true;returnHomeIfReady(activation.snapshot());}
    @Override protected void onPause(){resumed=false;super.onPause();}
    private void returnHomeIfReady(WirelessActivation.Snapshot state){
        if(!resumed||!returnAfterActivation||!state.ready||state.busy||navigatingHome)return;
        navigatingHome=true;startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();
    }
    @Override protected void onStart(){super.onStart();activation.discover(this,true);activation.observe(this);}
    @Override protected void onStop(){activation.unobserve(this);activation.discover(this,false);super.onStop();}
    @Override public void changed(WirelessActivation.Snapshot state){
        statusHeadline.setText(state.ready?"连接已就绪":state.busy?"正在连接":"还需要一次连接");
        status.setText(state.message);status.setTextColor(state.ready?0xff168a56:MUTED);((GradientDrawable)statusDot.getBackground()).setColor(state.ready?0xff168a56:state.busy?0xffd99438:0xff8b96a6);
        if(step1Bar!=null){
            ((GradientDrawable)step1Bar.getBackground()).setColor(state.ready?0xff168a56:STEEL);
            ((GradientDrawable)step2Bar.getBackground()).setColor(state.ready?0xff168a56:state.busy?STEEL:0x2822252b);
            ((GradientDrawable)step3Bar.getBackground()).setColor(state.ready?0xff168a56:0x2822252b);
        }
        automaticConnect.setText(state.ready?"进入工作台":state.busy?"正在连接…":state.message.contains("未接受")||state.message.contains("失败")?"重试连接":"连接并继续");
        for(Button button:new Button[]{prepare,pair,connect,automaticConnect}){button.setEnabled(!state.busy);button.setAlpha(state.busy?.45f:1);}
        cancel.setVisibility(state.busy?View.VISIBLE:View.GONE);returnHomeIfReady(state);
    }
    private void showLicenses(){
        try(java.io.InputStream in=getAssets().open("third_party_notices.txt")){
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[2048];int count;while((count=in.read(buffer))!=-1)bytes.write(buffer,0,count);
            TextView notice=text(bytes.toString("UTF-8"),12,INK,false);notice.setPadding(dp(16),dp(12),dp(16),dp(12));ScrollView view=new ScrollView(this);view.addView(notice);
            new android.app.AlertDialog.Builder(this).setTitle("开源组件许可").setView(view).setPositiveButton("完成",null).show();
        }catch(Exception error){Toast.makeText(this,"无法读取组件许可",Toast.LENGTH_SHORT).show();}
    }
    private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private LinearLayout card(int color){LinearLayout v=column();v.setBackground(round(color));return v;}
    private TextView text(String value,int sp,int color,boolean medium){TextView v=new TextView(this);v.setText(value);v.setTextSize(sp);v.setTextColor(color);v.setIncludeFontPadding(false);v.setLineSpacing(dp(4),1);if(medium)v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return v;}
    private Button button(String value,boolean primary){Button b=new Button(this);b.setText(value);b.setTextSize(15);b.setAllCaps(false);b.setIncludeFontPadding(false);b.setGravity(Gravity.CENTER);b.setTextColor(primary?Color.WHITE:STEEL);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setPadding(dp(16),dp(10),dp(16),dp(10));b.setMinHeight(dp(50));b.setMinimumHeight(dp(50));b.setMinWidth(0);b.setMinimumWidth(0);b.setStateListAnimator(null);b.setBackground(touch(primary?STEEL:Color.WHITE,15));return b;}
    private GradientDrawable round(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;}
    private RippleDrawable touch(int color,int radius){GradientDrawable shape=round(color);shape.setCornerRadius(dp(radius));GradientDrawable mask=round(Color.WHITE);mask.setCornerRadius(dp(radius));return new RippleDrawable(ColorStateList.valueOf(0x18425c7c),shape,mask);}
    private EditText field(LinearLayout parent,String hint,boolean password){EditText v=new EditText(this);v.setHint(hint);v.setHintTextColor(MUTED);v.setSingleLine();v.setTextColor(INK);v.setTextSize(15);v.setPadding(dp(16),dp(12),dp(16),dp(12));v.setBackground(round(0xffeef1f5));v.setInputType(InputType.TYPE_CLASS_NUMBER|(password?InputType.TYPE_NUMBER_VARIATION_PASSWORD:0));add(parent,v,10);return v;}
    private void add(LinearLayout parent,View child,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(child,lp);}
    private View stepPill(int color){View v=new View(this);v.setBackground(round(color));return v;}
    private LinearLayout.LayoutParams stepParams(boolean gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(4),1);if(gap)lp.leftMargin=dp(6);return lp;}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
