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
                + "if(!window.Capacitor?.Plugins?.MediaSession)return;"
                + "if(window.__nativeMediaBridge)return window.__nativeMediaBridge.refresh();"
                + "const native=window.Capacitor.Plugins.MediaSession;"
                + "let audio=null, observer=null, handlersBound=false, lastKey='';"

                + "function absolute(src){"
                + "if(!src)return '';"
                + "try{const u=new URL(src,location.href);return /^https?:$/i.test(u.protocol)?u.href:'';}catch(e){return '';}"
                + "}"

                + "function text(id){const el=document.getElementById(id);return el?.textContent?.trim()||'';}"

                + "function syncPosition(){"
                + "if(!audio)return;"
                + "const duration=Number.isFinite(audio.duration)?audio.duration:0;"
                + "const position=Number.isFinite(audio.currentTime)?audio.currentTime:0;"
                + "const playbackRate=Number.isFinite(audio.playbackRate)&&audio.playbackRate>0?audio.playbackRate:1;"
                + "if(duration>0){"
                + "native.setPositionState({duration,position:Math.max(0,Math.min(position,duration)),playbackRate}).catch(()=>{});"
                + "}"
                + "native.setPlaybackState({playbackState:audio.paused?'paused':'playing'}).catch(()=>{});"
                + "}"

                + "function syncMetadata(force=false){"
                + "const title=text('song-title')||document.title||'Music Player';"
                + "const artist=text('album')||'';"
                + "const image=document.getElementById('artwork-img');"
                + "const src=absolute(image?.currentSrc||image?.getAttribute('src')||image?.src||'');"
                + "const key=`${title}|${artist}|${src}|${audio?.currentSrc||audio?.src||''}`;"
                + "if(!force&&key===lastKey)return;"
                + "lastKey=key;"

                + "const base={title,artist,album:'Music Player'};"
                + "if(src&&(!image||image.complete&&image.naturalWidth>0)){"
                + "native.setMetadata({...base,artwork:[{src,sizes:'720x720',type:'image/jpeg'}]}).catch(()=>{"
                + "native.setMetadata(base).catch(()=>{});"
                + "});"
                + "}else{"
                + "native.setMetadata(base).catch(()=>{});"
                + "if(image){"
                + "const retry=()=>syncMetadata(true);"
                + "image.addEventListener('load',retry,{once:true});"
                + "image.addEventListener('error',retry,{once:true});"
                + "}"
                + "}"
                + "}"

                + "function bindActions(){"
                + "if(handlersBound)return;handlersBound=true;"
                + "const action=(name,fn)=>{try{native.setActionHandler({action:name},details=>fn(details||{})).catch(()=>{});}catch(e){}};"
                + "action('play',()=>{if(audio&&audio.paused)audio.play().catch(()=>{});});"
                + "action('pause',()=>{if(audio&&!audio.paused)audio.pause();});"
                + "action('seekbackward',d=>{if(audio&&Number.isFinite(audio.currentTime)){const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;audio.currentTime=Math.max(0,audio.currentTime-offset);}});"
                + "action('seekforward',d=>{if(audio&&Number.isFinite(audio.currentTime)){const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;const max=Number.isFinite(audio.duration)?audio.duration:Infinity;audio.currentTime=Math.min(max,audio.currentTime+offset);}});"
                + "action('seekto',d=>{if(audio&&Number.isFinite(d?.seekTime)){const max=Number.isFinite(audio.duration)?audio.duration:d.seekTime;audio.currentTime=Math.max(0,Math.min(d.seekTime,max));}});"
                + "action('previoustrack',()=>document.getElementById('prev')?.click());"
                + "action('nexttrack',()=>document.getElementById('next')?.click());"
                + "action('stop',()=>{if(audio){audio.pause();if(Number.isFinite(audio.currentTime))audio.currentTime=0;}native.setPlaybackState({playbackState:'none'}).catch(()=>{});});"
                + "}"

                + "function bindAudio(){"
                + "const next=document.querySelector('#audio');"
                + "if(!next||next===audio)return;"
                + "audio=next;"
                + "audio.addEventListener('play',syncPosition);"
                + "audio.addEventListener('playing',syncPosition);"
                + "audio.addEventListener('pause',syncPosition);"
                + "audio.addEventListener('ended',syncPosition);"
                + "audio.addEventListener('loadedmetadata',()=>{lastKey='';syncMetadata(true);syncPosition();});"
                + "audio.addEventListener('durationchange',syncPosition);"
                + "audio.addEventListener('loadeddata',()=>syncPosition());"
                + "audio.addEventListener('canplay',syncPosition);"
                + "audio.addEventListener('timeupdate',syncPosition);"
                + "audio.addEventListener('seeking',syncPosition);"
                + "audio.addEventListener('seeked',syncPosition);"
                + "audio.addEventListener('ratechange',syncPosition);"
                + "syncMetadata(true);syncPosition();"
                + "}"

                + "bindActions();bindAudio();"

                + "if(window.MutationObserver){"
                + "observer=new MutationObserver(()=>{syncMetadata(false);if(document.querySelector('#audio')!==audio)bindAudio();});"
                + "for(const sel of ['#song-title','#album','#artwork-img']){"
                + "const el=document.querySelector(sel);"
                + "if(el){observer.observe(el,{subtree:true,childList:true,characterData:true,attributes:sel === '#artwork-img',attributeFilter:sel === '#artwork-img'?['src','currentSrc']:undefined});}"
                + "}"
                + "}"

                + "const bridge={refresh(){bindAudio();syncMetadata(true);syncPosition();},destroy(){observer?.disconnect();},};"
                + "window.__nativeMediaBridge=bridge;"
                + "})();";
    }
}
