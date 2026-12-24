package com.knox.gamespace;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class CrosshairService extends Service {
    public static final String ACTION_START="com.knox.gamespace.CROSSHAIR_START";
    public static final String ACTION_STOP="com.knox.gamespace.CROSSHAIR_STOP";
    private WindowManager windowManager;
    private CrosshairView crosshair;
    private int sizeDp=28;
    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(){super.onCreate();windowManager=(WindowManager)getSystemService(WINDOW_SERVICE);}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null && ACTION_STOP.equals(intent.getAction())){stopOverlay();stopSelf();return START_NOT_STICKY;}
        if(!android.provider.Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
        if(crosshair==null){
            crosshair=new CrosshairView();
            WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(sizeDp),dp(sizeDp),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            lp.gravity=Gravity.CENTER;
            windowManager.addView(crosshair,lp);
        }
        return START_STICKY;
    }
    private void stopOverlay(){if(crosshair!=null){try{windowManager.removeView(crosshair);}catch(Exception ignored){}crosshair=null;}}
    @Override public void onDestroy(){stopOverlay();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
    private class CrosshairView extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        CrosshairView(){super(CrosshairService.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float cx=getWidth()/2f,cy=getHeight()/2f,r=dp(10),gap=dp(4),stroke=Math.max(2f,getResources().getDisplayMetrics().density*1.7f);
            p.setColor(Color.GREEN);p.setStrokeWidth(stroke);p.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(cx,cy,dp(3),p);
            p.setStyle(Paint.Style.FILL);
            canvas.drawRect(cx-stroke/2,cy-r,cx+stroke/2,cy-gap,p);
            canvas.drawRect(cx-stroke/2,cy+gap,cx+stroke/2,cy+r,p);
            canvas.drawRect(cx-r,cy-stroke/2,cx-gap,cy+stroke/2,p);
            canvas.drawRect(cx+gap,cy-stroke/2,cx+r,cy+stroke/2,p);
        }
    }
}
