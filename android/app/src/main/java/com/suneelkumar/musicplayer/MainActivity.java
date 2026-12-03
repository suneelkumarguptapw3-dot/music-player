package com.suneelkumar.musicplayer;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.WebViewListener;

public class MainActivity extends BridgeActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST = 4102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, true);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#171616"));
        window.setNavigationBarColor(Color.parseColor("#171616"));

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(true);
        }

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                getWindow().getDecorView().findViewById(android.R.id.content),
                (view, insets) -> {
                    int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                    int bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
                    view.setPadding(0, top, 0, bottom);
                    return androidx.core.view.WindowInsetsCompat.CONSUMED;
                }
        );

        requestMediaNotificationPermission();

        if (getBridge() != null) {
            getBridge().addWebViewListener(new WebViewListener() {
                @Override
                public void onPageLoaded(WebView webView) {
                    webView.post(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null));
                    webView.postDelayed(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null), 750);
                    webView.postDelayed(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null), 2500);
                }
            });

            getBridge().getWebView().postDelayed(
                    () -> getBridge().eval(mediaSessionBridgeScript(), null),
                    1000
            );
        }
    }

    private void requestMediaNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST
            );
        }
    }

    private String mediaSessionBridgeScript() {
        return "(function(){"
                + "if(!window.Capacitor||!window.Capacitor.Plugins||!window.Capacitor.Plugins.MediaSession)return;"
                + "const native=window.Capacitor.Plugins.MediaSession;"
                + "let lastUrl=''; let timer=null;"
                + "function text(id){const el=document.getElementById(id);return el&&el.textContent?el.textContent.trim():'';}"
                + "function action(name,fn){try{native.setActionHandler({action:name},function(details){fn(details||{});});}catch(e){}}"
                + "function sync(){"
                + "const a=document.getElementById('audio'); if(!a)return;"
                + "const title=text('song-title')||document.title||'Music Player';"
                + "const album=text('album')||'';"
                + "const image=document.getElementById('artwork-img');"
                + "const artwork=image&&image.currentSrc?image.currentSrc:(image&&image.src?image.src:'');"
                + "const url=a.currentSrc||a.src||'';"
                + "const duration=Number.isFinite(a.duration)?a.duration:0;"
                + "native.setMetadata({title:title,artist:album,album:'Music Player',artwork:artwork?[{src:artwork,sizes:'720x720',type:'image/jpeg'}]:[]}).catch(function(){});"
                + "native.setPlaybackState({playbackState:a.paused?'paused':'playing'}).catch(function(){});"
                + "native.setPositionState({duration:duration,playbackRate:a.playbackRate||1,position:a.currentTime||0}).catch(function(){});"
                + "}"
                + "action('play',function(){const a=document.getElementById('audio');if(a)a.play();sync();});"
                + "action('pause',function(){const a=document.getElementById('audio');if(a)a.pause();sync();});"
                + "action('seekbackward',function(d){const a=document.getElementById('audio');if(a)a.currentTime=Math.max(0,(a.currentTime||0)-(d.seekOffset||10));sync();});"
                + "action('seekforward',function(d){const a=document.getElementById('audio');if(a)a.currentTime=Math.min(a.duration||Infinity,(a.currentTime||0)+(d.seekOffset||10));sync();});"
                + "action('seekto',function(d){const a=document.getElementById('audio');if(a&&Number.isFinite(d.seekTime))a.currentTime=d.seekTime;sync();});"
                + "action('previoustrack',function(){document.getElementById('prev')&&document.getElementById('prev').click();setTimeout(sync,500);});"
                + "action('nexttrack',function(){document.getElementById('next')&&document.getElementById('next').click();setTimeout(sync,500);});"
                + "action('stop',function(){const a=document.getElementById('audio');if(a){a.pause();a.currentTime=0;}sync();});"
                + "document.addEventListener('play',sync,true);"
                + "document.addEventListener('pause',sync,true);"
                + "document.addEventListener('ended',sync,true);"
                + "document.addEventListener('durationchange',sync,true);"
                + "document.addEventListener('timeupdate',function(){if(!timer){timer=setTimeout(function(){sync();timer=null;},1000);}},true);"
                + "setInterval(sync,1000);sync();"
                + "})();";
    }
}
