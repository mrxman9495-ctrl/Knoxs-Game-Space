
package com.knox.gamespace;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    SharedPreferences prefs; LinearLayout root; TextView monitor, timerText, pingText;
    Handler handler=new Handler(Looper.getMainLooper()); long timerStart=0, timerBase=0; boolean timerRun=false;
    EditText search; LinearLayout gamesBox;
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
    Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.rgb(3,19,10));b.setBackgroundColor(Color.rgb(0,255,136));b.setAllCaps(false);return b;}
    LinearLayout card(String title,String sub){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(16),dp(14),dp(16),dp(14));
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setColor(Color.rgb(12,23,17));g.setCornerRadius(dp(16));g.setStroke(dp(1),Color.rgb(28,61,42));c.setBackground(g);
        c.addView(tv(title,17,Color.WHITE,true)); if(sub!=null)c.addView(tv(sub,13,Color.rgb(159,216,184),false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,dp(12));c.setLayoutParams(lp);root.addView(c);return c;}
    @Override protected void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("knox",MODE_PRIVATE);
        ScrollView sv=new ScrollView(this);sv.setBackgroundColor(Color.rgb(5,8,7));
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(22),dp(18),dp(22));sv.addView(root);setContentView(sv);
        root.addView(tv("KNOX'S GAME SPACE",26,Color.WHITE,true));
        root.addView(tv("By XENO Technology · All features free · No VIP",13,Color.rgb(159,216,184),false));
        Space sp=new Space(this);sp.setMinimumHeight(dp(16));root.addView(sp);

        LinearLayout mon=card("Device Monitor","Real battery, temperature, RAM and storage");
        monitor=tv("",15,Color.WHITE,false);mon.addView(monitor);
        Button ping=btn("Ping Test (1.1.1.1)");pingText=tv("",14,Color.rgb(159,216,184),false);
        ping.setOnClickListener(v->pingTest());mon.addView(ping);mon.addView(pingText);refreshMonitor();

        LinearLayout lib=card("Game Library","Tap a game to launch · long-press to favourite");
        search=new EditText(this);search.setHint("Search apps");search.setTextColor(Color.WHITE);search.setHintTextColor(Color.GRAY);lib.addView(search);
        Button show=btn("Show / Refresh Games");show.setOnClickListener(v->loadGames());lib.addView(show);
        gamesBox=new LinearLayout(this);gamesBox.setOrientation(LinearLayout.VERTICAL);lib.addView(gamesBox);loadGames();

        LinearLayout fl=card("Floating Panel","Volume + brightness over your game, tap-only");
        Button fb=btn("Start Floating Panel");fb.setOnClickListener(v->startFloating());fl.addView(fb);
        Button fs=btn("Stop Floating Panel");fs.setOnClickListener(v->{stopService(new Intent(this,FloatingService.class));toast("Panel stopped");});fl.addView(fs);

        LinearLayout sens=card("Sensitivity Profile","Saved on this phone. Set these values inside your game.");
        String[] names={"General","Red Dot","2x Scope","4x Scope","Sniper","Free Look"};
        for(String n:names){TextView lab=tv(n+": "+prefs.getInt("sens_"+n,100),14,Color.WHITE,false);sens.addView(lab);
            SeekBar sb=new SeekBar(this);sb.setMax(200);sb.setProgress(prefs.getInt("sens_"+n,100));
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){lab.setText(n+": "+p);prefs.edit().putInt("sens_"+n,p).apply();}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}});sens.addView(sb);}

        LinearLayout tim=card("Game Timer","Session stopwatch + total playtime launches");
        timerText=tv("00:00:00",30,Color.rgb(0,255,136),true);tim.addView(timerText);
        Button ts=btn("Start / Pause");ts.setOnClickListener(v->{if(timerRun){timerBase+=SystemClock.elapsedRealtime()-timerStart;timerRun=false;}else{timerStart=SystemClock.elapsedRealtime();timerRun=true;tick();}});tim.addView(ts);
        Button tr=btn("Reset");tr.setOnClickListener(v->{timerRun=false;timerBase=0;timerText.setText("00:00:00");});tim.addView(tr);
        tim.addView(tv("Games launched from Knox: "+prefs.getInt("launches",0),13,Color.rgb(159,216,184),false));

        LinearLayout tools=card("Tools","Do Not Disturb, keep screen on, backup");
        Button dnd=btn("Do Not Disturb On/Off");dnd.setOnClickListener(v->toggleDnd());tools.addView(dnd);
        CheckBox keep=new CheckBox(this);keep.setText("Keep screen on while Knox is open");keep.setTextColor(Color.WHITE);
        keep.setOnCheckedChangeListener((c,on)->{if(on)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});tools.addView(keep);
        Button exp=btn("Export Profile Backup");exp.setOnClickListener(v->exportBackup());tools.addView(exp);
        Button imp=btn("Import Profile Backup");imp.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");startActivityForResult(i,42);});tools.addView(imp);
        Button lock=btn("Screen Off / Lock Now");lock.setOnClickListener(v->lockScreenNow());tools.addView(lock);



        LinearLayout permissions=card("Permission Center","Only grant permissions for tools you choose to use. Android will show its own system screens.");
        Button overlayPerm=btn("Display over other apps");overlayPerm.setOnClickListener(v->openSetting(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));permissions.addView(overlayPerm);
        Button writePerm=btn("Modify system settings");writePerm.setOnClickListener(v->openSetting(Settings.ACTION_MANAGE_WRITE_SETTINGS));permissions.addView(writePerm);
        Button dndPerm=btn("Do Not Disturb access");dndPerm.setOnClickListener(v->openSetting(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));permissions.addView(dndPerm);
        Button usagePerm=btn("Usage access");usagePerm.setOnClickListener(v->openSetting(Settings.ACTION_USAGE_ACCESS_SETTINGS));permissions.addView(usagePerm);
        Button accessPerm=btn("Accessibility services");accessPerm.setOnClickListener(v->openSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS));permissions.addView(accessPerm);
        Button batteryPerm=btn("Battery optimization settings");batteryPerm.setOnClickListener(v->openSetting("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"));permissions.addView(batteryPerm);
        Button capturePerm=btn("Screen capture permission");capturePerm.setOnClickListener(v->{try{android.media.projection.MediaProjectionManager pm=(android.media.projection.MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(pm.createScreenCaptureIntent(),77);}catch(Exception e){toast("Screen capture unavailable: "+e.getMessage());}});permissions.addView(capturePerm);
        Button notifPerm=btn("Notification permission");notifPerm.setOnClickListener(v->{if(android.os.Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},78);else toast("Notification runtime permission is not required on this Android version");});permissions.addView(notifPerm);
        LinearLayout cross=card("Crosshair Overlay","A simple screen overlay. Requires permission; does not interact with game controls.");
        Button crossOn=btn("Enable Crosshair");
        crossOn.setOnClickListener(v->{if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));toast("Allow Display over other apps, then enable it again");}
            else{Intent ci=new Intent(this,CrosshairService.class);ci.setAction(CrosshairService.ACTION_START);startService(ci);toast("Crosshair overlay enabled");}});
        cross.addView(crossOn);
        Button crossOff=btn("Disable Crosshair");crossOff.setOnClickListener(v->{Intent ci=new Intent(this,CrosshairService.class);ci.setAction(CrosshairService.ACTION_STOP);startService(ci);toast("Crosshair disabled");});cross.addView(crossOff);
        root.addView(tv("Crosshair is visual only. No recoil, aim assist, auto-tap or game-memory modification.",12,Color.rgb(159,216,184),false));
        root.addView(tv("No macro · No auto-tap · No recoil\nBan-safe design by XENO Technology",12,Color.rgb(159,216,184),false));
    }

    void lockScreenNow(){
        android.app.admin.DevicePolicyManager dpm=(android.app.admin.DevicePolicyManager)getSystemService(DEVICE_POLICY_SERVICE);
        ComponentName admin=new ComponentName(this,KnoxAdminReceiver.class);
        if(dpm.isAdminActive(admin)){try{dpm.lockNow();}catch(SecurityException e){toast("Device Admin permission required");}}
        else{Intent i=new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin);
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Allow Knox's Game Space to lock the screen when you tap Screen Off.");
            startActivity(i);}
    }
    void openSetting(String action){try{Intent i=new Intent(action);i.setData(Uri.parse("package:"+getPackageName()));startActivity(i);}catch(Exception e){try{startActivity(new Intent(action));}catch(Exception ex){toast("This setting is unavailable on this device");}}}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void tick(){if(!timerRun)return;long e=timerBase+SystemClock.elapsedRealtime()-timerStart;long s=e/1000;
        timerText.setText(String.format(Locale.US,"%02d:%02d:%02d",s/3600,(s/60)%60,s%60));handler.postDelayed(this::tick,500);}
    void refreshMonitor(){Intent bi=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level=bi!=null?bi.getIntExtra(BatteryManager.EXTRA_LEVEL,-1):-1;int scale=bi!=null?bi.getIntExtra(BatteryManager.EXTRA_SCALE,100):100;
        int temp=bi!=null?bi.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0):0;
        ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();am.getMemoryInfo(mi);
        StatFs st=new StatFs(Environment.getDataDirectory().getPath());
        monitor.setText("Battery: "+(level*100/Math.max(1,scale))+"%   Temp: "+(temp/10f)+"°C\nRAM free: "+(mi.availMem/1048576)+" MB / "+(mi.totalMem/1048576)+" MB\nStorage free: "+(st.getAvailableBytes()/1073741824)+" GB");
        handler.postDelayed(this::refreshMonitor,5000);}
    void pingTest(){pingText.setText("Pinging...");new Thread(()->{long t0=System.currentTimeMillis();String out;
        try{java.lang.Process p=Runtime.getRuntime().exec(new String[]{"ping","-c","3","1.1.1.1"});BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()));String line,last="";
            while((line=r.readLine())!=null)last=line;p.waitFor();out=last.contains("rtt")||last.contains("round-trip")?last:("Done in "+(System.currentTimeMillis()-t0)+" ms");}
        catch(Exception e){out="Ping failed: "+e.getMessage();}
        String f=out;runOnUiThread(()->pingText.setText(f));}).start();}
    void loadGames(){gamesBox.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT);
        Intent main=new Intent(Intent.ACTION_MAIN);main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(main,0);
        Collections.sort(apps,(a,b2)->{boolean fa=prefs.getBoolean("fav_"+a.activityInfo.packageName,false),fb=prefs.getBoolean("fav_"+b2.activityInfo.packageName,false);
            if(fa!=fb)return fa?-1:1;return a.loadLabel(getPackageManager()).toString().compareToIgnoreCase(b2.loadLabel(getPackageManager()).toString());});
        int shown=0;for(ResolveInfo ri:apps){String label=ri.loadLabel(getPackageManager()).toString();String pkg=ri.activityInfo.packageName;
            if(pkg.equals(getPackageName()))continue;if(!q.isEmpty()&&!label.toLowerCase(Locale.ROOT).contains(q))continue;if(++shown>60)break;
            Button b=btn((prefs.getBoolean("fav_"+pkg,false)?"★ ":"")+label);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            b.setOnClickListener(v->{Intent li=getPackageManager().getLaunchIntentForPackage(pkg);if(li!=null){prefs.edit().putInt("launches",prefs.getInt("launches",0)+1).apply();startActivity(li);}else toast("Cannot launch");});
            b.setOnLongClickListener(v->{boolean f=!prefs.getBoolean("fav_"+pkg,false);prefs.edit().putBoolean("fav_"+pkg,f).apply();toast(f?"Favourite added":"Favourite removed");loadGames();return true;});
            gamesBox.addView(b);}}
    void startFloating(){if(!Settings.canDrawOverlays(this)){toast("Allow overlay permission first");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}
        startService(new Intent(this,FloatingService.class));toast("Floating panel started");}
    void toggleDnd(){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(!nm.isNotificationPolicyAccessGranted()){toast("Allow Do Not Disturb access first");startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));return;}
        boolean on=nm.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL;
        nm.setInterruptionFilter(on?NotificationManager.INTERRUPTION_FILTER_PRIORITY:NotificationManager.INTERRUPTION_FILTER_ALL);
        toast(on?"Do Not Disturb ON":"Do Not Disturb OFF");}
    String backupText(){StringBuilder sb=new StringBuilder();for(Map.Entry<String,?> e:prefs.getAll().entrySet())sb.append(e.getKey()).append("=").append(e.getValue()).append("\n");return sb.toString();}
    void exportBackup(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("text/plain");i.putExtra(Intent.EXTRA_TITLE,"knoxs-game-space-backup.txt");startActivityForResult(i,41);}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null||data.getData()==null)return;
        try{if(req==41){OutputStream o=getContentResolver().openOutputStream(data.getData());o.write(backupText().getBytes());o.close();toast("Backup exported");}
        else if(req==42){BufferedReader r=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(data.getData())));String line;SharedPreferences.Editor ed=prefs.edit();
            while((line=r.readLine())!=null){int i=line.indexOf('=');if(i<1)continue;String k=line.substring(0,i),v=line.substring(i+1);
                try{ed.putInt(k,Integer.parseInt(v));}catch(Exception e){ed.putBoolean(k,Boolean.parseBoolean(v));}}
            ed.apply();toast("Backup imported. Reopen app to see values.");}}
        catch(Exception e){toast("Failed: "+e.getMessage());}}
}
