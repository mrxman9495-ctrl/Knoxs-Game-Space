package com.knox.gamespace;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private WebView web;
    public class Bridge {
        @JavascriptInterface public void launch(String name) {
            runOnUiThread(() -> launchGame(name));
        }
    }
    void launchGame(String name) {
        Map<String,String[]> pkgs = new HashMap<>();
        pkgs.put("FREE FIRE", new String[]{"com.dts.freefireth","com.dts.freefiremax"});
        pkgs.put("PUBG MOBILE", new String[]{"com.tencent.ig","com.pubg.krmobile"});
        pkgs.put("MOBILE LEGENDS", new String[]{"com.mobile.legends"});
        pkgs.put("BLOOD STRIKE", new String[]{"com.netease.newspike"});
        String[] list = pkgs.getOrDefault(name, new String[]{});
        PackageManager pm = getPackageManager();
        for (String p : list) {
            Intent i = pm.getLaunchIntentForPackage(p);
            if (i != null) { startActivity(i); return; }
        }
        Toast.makeText(this, name + " installed nai phone-e", Toast.LENGTH_SHORT).show();
    }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        web.addJavascriptInterface(new Bridge(), "Knox");
        web.setBackgroundColor(0xFF070A09);
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
