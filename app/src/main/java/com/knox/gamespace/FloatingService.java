
package com.knox.gamespace;
import android.app.Service;import android.content.*;import android.graphics.*;import android.media.AudioManager;
import android.os.IBinder;import android.provider.Settings;import android.view.*;import android.widget.*;
public class FloatingService extends Service {
    WindowManager wm; LinearLayout panel; Button ball; boolean open=false;
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        ball=new Button(this);ball.setText("K");ball.setTextColor(Color.rgb(3,19,10));ball.setBackgroundColor(Color.rgb(0,255,136));ball.setTypeface(Typeface.DEFAULT_BOLD);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(52),dp(52),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.START;lp.x=dp(8);lp.y=dp(160);
        ball.setOnTouchListener(new View.OnTouchListener(){int sx,sy;float tx,ty;long down;
            public boolean onTouch(View v,MotionEvent e){switch(e.getAction()){
                case MotionEvent.ACTION_DOWN:sx=lp.x;sy=lp.y;tx=e.getRawX();ty=e.getRawY();down=System.currentTimeMillis();return true;
                case MotionEvent.ACTION_MOVE:lp.x=sx+(int)(e.getRawX()-tx);lp.y=sy+(int)(e.getRawY()-ty);wm.updateViewLayout(ball,lp);return true;
                case MotionEvent.ACTION_UP:if(System.currentTimeMillis()-down<250&&Math.abs(e.getRawX()-tx)<10)toggle(lp);return true;}return false;}});
        wm.addView(ball,lp);}
    void toggle(WindowManager.LayoutParams ballLp){if(open){wm.removeView(panel);open=false;return;}
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(14),dp(12),dp(14),dp(12));
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setColor(Color.argb(235,10,20,15));g.setCornerRadius(dp(16));g.setStroke(dp(1),Color.rgb(0,255,136));panel.setBackground(g);
        TextView title=new TextView(this);title.setText("KNOX PANEL");title.setTextColor(Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);panel.addView(title);
        AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
        TextView vl=new TextView(this);vl.setText("Volume");vl.setTextColor(Color.WHITE);panel.addView(vl);
        SeekBar vol=new SeekBar(this);vol.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));vol.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){if(u)am.setStreamVolume(AudioManager.STREAM_MUSIC,p,0);}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});panel.addView(vol);
        TextView bl=new TextView(this);bl.setText("Brightness");bl.setTextColor(Color.WHITE);panel.addView(bl);
        SeekBar bri=new SeekBar(this);bri.setMax(255);
        try{bri.setProgress(Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS));}catch(Exception e){bri.setProgress(128);}
        bri.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){if(!u)return;
            if(Settings.System.canWrite(FloatingService.this)){Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.max(5,p));}
            else{Intent i=new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,android.net.Uri.parse("package:"+getPackageName()));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});panel.addView(bri);
        Button close=new Button(this);close.setText("Close Panel");close.setOnClickListener(v->stopSelf());panel.addView(close);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(240),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.START;lp.x=ballLp.x+dp(56);lp.y=ballLp.y;wm.addView(panel,lp);open=true;}
    @Override public void onDestroy(){try{if(open)wm.removeView(panel);}catch(Exception e){}try{wm.removeView(ball);}catch(Exception e){}super.onDestroy();}
}
