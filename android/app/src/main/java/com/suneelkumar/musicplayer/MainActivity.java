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
                + "let audio=null, metadataObserver=null, sourceWatcher=null, bound=false, disposed=false;"
                + "let trackKey='', sourceUrl='', artworkUrl='', artworkGeneration=0, sourceGeneration=0;"
                + "const text=id=>(document.getElementById(id)?.textContent||'').trim();"

                + "function absolute(src){if(!src)return '';try{return new URL(src,location.href).href;}catch(e){return src;}}"

                + "function validPosition(){"
                + "if(!audio)return null;"
                + "const duration=Number.isFinite(audio.duration)&&audio.duration>0&&Number.isFinite(audio.duration)?audio.duration:0;"
                + "const position=Number.isFinite(audio.currentTime)?Math.max(0,audio.currentTime):0;"
                + "if(!duration)return null;"
                + "const playbackRate=Number.isFinite(audio.playbackRate)&&audio.playbackRate>0?audio.playbackRate:1;"
                + "return {duration,playbackRate,position:Math.min(position,duration)};"
                + "}"

                + "function syncPosition(){"
                + "if(!audio)return;"
                + "const state=validPosition();"
                + "if(state)native.setPositionState(state).catch(()=>{});"
                + "native.setPlaybackState({playbackState:audio.paused?(audio.ended?'none':'paused'):'playing'}).catch(()=>{});"
                + "}"

                + "function syncMetadata(force=false){"
                + "const title=text('song-title')||document.title||'Music Player';"
                + "const artist=text('album')||'';"
                + "const image=document.getElementById('artwork-img');"
                + "const nextArtwork=absolute(image?.currentSrc||image?.src||'');"
                + "const nextTrackKey=[title,artist,sourceUrl,nextArtwork].join('|');"
                + "if(!force&&nextTrackKey===trackKey)return;"
                + "trackKey=nextTrackKey;"
                + "const generation=++sourceGeneration;"

                + "if(!nextArtwork){native.setMetadata({title,artist,album:'Music Player',artwork:[]}).catch(()=>{});return;}"
                + "if(!image.complete||image.naturalWidth===0){"
                + "const publish=()=>{if(generation!==sourceGeneration)return;syncMetadata(true);};"
                + "image.addEventListener('load',publish,{once:true});"
                + "image.addEventListener('error',publish,{once:true});"
                + "return;"
                + "}"

                + "artworkUrl=nextArtwork;"
                + "native.setMetadata({title,artist,album:'Music Player',artwork:[{src:artworkUrl,sizes:image.naturalWidth&&image.naturalHeight?`${image.naturalWidth}x${image.naturalHeight}`:'720x720',type:image.src.toLowerCase().includes('.png')?'image/png':'image/jpeg'}]}).catch(()=>{});"
                + "}"

                + "function onSourceStart(){"
                + "sourceGeneration++;"
                + "sourceUrl=audio?.currentSrc||audio?.src||'';"
                + "trackKey='';"
                + "native.setPlaybackState({playbackState:'none'}).catch(()=>{});"
                + "syncMetadata(true);"
                + "}"

                + "function bindActions(){"
                + "if(bound)return;bound=true;"
                + "const action=(name,fn)=>{try{native.setActionHandler({action:name},details=>fn(details||{})).catch(()=>{});}catch(e){}};"
                + "action('play',()=>{if(audio&&audio.paused)audio.play().catch(()=>{});});"
                + "action('pause',()=>{if(audio&&!audio.paused)audio.pause();});"
                + "action('stop',()=>{if(audio){audio.pause();audio.currentTime=0;}native.setPlaybackState({playbackState:'none'}).catch(()=>{});});"
                + "action('seekbackward',d=>{if(!audio)return;const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;audio.currentTime=Math.max(0,audio.currentTime-offset);});"
                + "action('seekforward',d=>{if(!audio)return;const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;const max=Number.isFinite(audio.duration)?audio.duration:Infinity;audio.currentTime=Math.min(max,audio.currentTime+offset);});"
                + "action('seekto',d=>{if(!audio||!Number.isFinite(d?.seekTime))return;const max=Number.isFinite(audio.duration)?audio.duration:d.seekTime;audio.currentTime=Math.max(0,Math.min(d.seekTime,max));});"
                + "action('previoustrack',()=>document.getElementById('prev')?.click());"
                + "action('nexttrack',()=>document.getElementById('next')?.click());"
                + "}"

                + "function bindAudio(){"
                + "const next=document.querySelector('#audio');"
                + "if(!next||next===audio)return true;"
                + "audio=next;"
                + "audio.addEventListener('loadstart',()=>onSourceStart());"
                + "audio.addEventListener('emptied',()=>onSourceStart());"
                + "audio.addEventListener('loadedmetadata',()=>{trackKey='';syncMetadata(true);syncPosition();});"
                + "audio.addEventListener('durationchange',syncPosition);"
                + "audio.addEventListener('loadeddata',()=>{trackKey='';syncMetadata(true);syncPosition();});"
                + "audio.addEventListener('canplay',()=>syncPosition());"
                + "audio.addEventListener('play',syncPosition);"
                + "audio.addEventListener('pause',syncPosition);"
                + "audio.addEventListener('ended',()=>native.setPlaybackState({playbackState:'none'}).catch(()=>{}));"
                + "audio.addEventListener('timeupdate',syncPosition);"
                + "audio.addEventListener('seeking',syncPosition);"
                + "audio.addEventListener('seeked',syncPosition);"
                + "audio.addEventListener('ratechange',syncPosition);"
                + "onSourceStart();syncPosition();"
                + "return true;"
                + "}"

                + "bindActions();bindAudio();"

                + "const titleEl=document.getElementById('song-title');"
                + "const albumEl=document.getElementById('album');"
                + "const image=document.getElementById('artwork-img');"
                + "if(window.MutationObserver){"
                + "metadataObserver=new MutationObserver(()=>{clearTimeout(metadataObserver._timer);metadataObserver._timer=setTimeout(()=>syncMetadata(true),80);});"
                + "for(const el of [titleEl,albumEl,image])if(el)metadataObserver.observe(el,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['src','currentSrc']});"
                + "}"

                + "if(image)image.addEventListener('load',()=>syncMetadata(true));"

                + "const bridge={"
                + "refresh(){bindAudio();syncMetadata(true);syncPosition();},"
                + "destroy(){disposed=true;metadataObserver?.disconnect();clearTimeout(metadataObserver?._timer);},"
                + "};"
                + "window.__nativeMediaBridge=bridge;"
                + "bridge.refresh();"
                + "})();";
    }
}
