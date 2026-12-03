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
                + "const native=window.Capacitor.Plugins.MediaSession;"
                + "let audio=null, timer=null, metadataTimer=null, handlersBound=false, metadataKey='';"
                + "let lastTrackKey='', lastArtworkUrl='', artworkGeneration=0;"
                + "const text=id=>(document.getElementById(id)?.textContent||'').trim();"

                + "function normalizeArtwork(src){"
                + "if(!src)return '';"
                + "try{return new URL(src,location.href).href;}catch(e){return src;}"
                + "}"

                + "function syncMetadata(force=false){"
                + "const title=text('song-title')||document.title||'Music Player';"
                + "const artist=text('album')||'';"
                + "const image=document.getElementById('artwork-img');"
                + "const raw=image?.currentSrc||image?.src||'';"
                + "const artwork=normalizeArtwork(raw);"
                + "const trackKey=[title,artist,artwork].join('|');"
                + "if(!force&&trackKey===lastTrackKey)return;"
                + "lastTrackKey=trackKey;"
                + "if(!artwork){native.setMetadata({title,artist,album:'Music Player',artwork:[]}).catch(()=>{});return;}"
                + "if(!image.complete||image.naturalWidth===0){"
                + "const gen=++artworkGeneration;"
                + "const publish=()=>{if(gen!==artworkGeneration)return;syncMetadata(true);};"
                + "image.removeEventListener('load',publish);image.addEventListener('load',publish,{once:true});"
                + "image.removeEventListener('error',publish);image.addEventListener('error',publish,{once:true});"
                + "return;"
                + "}"
                + "artworkGeneration++;"
                + "native.setMetadata({title,artist,album:'Music Player',artwork:[{src:artwork,sizes:image.naturalWidth&&image.naturalHeight?`${image.naturalWidth}x${image.naturalHeight}`:'720x720',type:image.src.toLowerCase().includes('.png')?'image/png':'image/jpeg'}]}).catch(()=>{});"
                + "lastArtworkUrl=artwork;"
                + "}"

                + "function syncPosition(){"
                + "if(!audio)return;"
                + "const rawDuration=Number.isFinite(audio.duration)?audio.duration:0;"
                + "const duration=rawDuration>0?rawDuration:0;"
                + "let position=Number.isFinite(audio.currentTime)?audio.currentTime:0;"
                + "position=Math.max(0,position);"
                + "if(duration>0)position=Math.min(position,duration);"
                + "native.setPositionState({duration,playbackRate:Number.isFinite(audio.playbackRate)&&audio.playbackRate>0?audio.playbackRate:1,position}).catch(()=>{});"
                + "native.setPlaybackState({playbackState:audio.paused?'paused':'playing'}).catch(()=>{});"
                + "}"

                + "function syncAll(force=false){"
                + "syncMetadata(force);syncPosition();"
                + "}"

                + "function bindActions(){"
                + "if(handlersBound)return;handlersBound=true;"
                + "const action=(name,fn)=>{try{native.setActionHandler({action:name},details=>fn(details||{})).catch(()=>{});}catch(e){}};"
                + "action('play',()=>{if(audio&&audio.paused)audio.play().catch(()=>{});syncAll(true);});"
                + "action('pause',()=>{if(audio&&!audio.paused)audio.pause();syncAll(true);});"
                + "action('stop',()=>{if(audio){audio.pause();audio.currentTime=0;}syncAll(true);});"
                + "action('seekbackward',d=>{if(!audio)return;const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;audio.currentTime=Math.max(0,audio.currentTime-offset);syncPosition();});"
                + "action('seekforward',d=>{if(!audio)return;const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;audio.currentTime=Math.min(audio.duration||Infinity,audio.currentTime+offset);syncPosition();});"
                + "action('seekto',d=>{if(!audio||!Number.isFinite(d?.seekTime))return;audio.currentTime=Math.max(0,Math.min(d.seekTime,audio.duration||d.seekTime));syncPosition();});"
                + "action('previoustrack',()=>{document.getElementById('prev')?.click();setTimeout(()=>syncAll(true),500);});"
                + "action('nexttrack',()=>{document.getElementById('next')?.click();setTimeout(()=>syncAll(true),500);});"
                + "}"

                + "function bindAudio(){"
                + "const next=document.querySelector('#audio');"
                + "if(!next||next===audio)return;"
                + "if(audio){audio.removeEventListener('play',syncAll);audio.removeEventListener('pause',syncAll);audio.removeEventListener('ended',syncAll);audio.removeEventListener('loadedmetadata',syncAll);audio.removeEventListener('durationchange',syncAll);audio.removeEventListener('timeupdate',syncPosition);audio.removeEventListener('seeking',syncPosition);audio.removeEventListener('seeked',syncPosition);audio.removeEventListener('ratechange',syncPosition);audio.removeEventListener('volumechange',syncAll);audio.removeEventListener('src',syncAll);}"
                + "audio=next;"
                + "audio.addEventListener('play',()=>syncAll(true));"
                + "audio.addEventListener('pause',()=>syncAll(true));"
                + "audio.addEventListener('ended',()=>syncAll(true));"
                + "audio.addEventListener('loadedmetadata',()=>syncAll(true));"
                + "audio.addEventListener('durationchange',()=>syncAll(true));"
                + "audio.addEventListener('loadstart',()=>syncAll(true));"
                + "audio.addEventListener('canplay',()=>syncAll(true));"
                + "audio.addEventListener('emptied',()=>syncAll(true));"
                + "audio.addEventListener('timeupdate',syncPosition);"
                + "audio.addEventListener('seeking',syncPosition);"
                + "audio.addEventListener('seeked',syncPosition);"
                + "audio.addEventListener('ratechange',syncPosition);"
                + "audio.addEventListener('volumechange',()=>syncAll(true));"
                + "syncAll(true);"
                + "}"

                + "bindActions();bindAudio();"

                + "const image=document.getElementById('artwork-img');"
                + "if(image){"
                + "image.addEventListener('load',()=>syncMetadata(true));"
                + "if(window.MutationObserver){"
                + "const observer=new MutationObserver(()=>syncAll(true));"
                + "observer.observe(document.body,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['src','currentSrc','class','textContent']});"
                + "}"
                + "}"

                + "if(!timer){timer=setInterval(()=>{bindAudio();syncAll(false);syncPosition();},250);}"
                + "if(!metadataTimer){metadataTimer=setInterval(()=>syncMetadata(false),1000);}"
                + "syncAll(true);"
                + "})();";
    }
}
