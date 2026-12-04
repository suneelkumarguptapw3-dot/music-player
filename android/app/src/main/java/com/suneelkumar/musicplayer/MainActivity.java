package com.suneelkumar.musicplayer;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import androidx.activity.OnBackPressedCallback;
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
                    if (view.getPaddingTop() != top || view.getPaddingBottom() != bottom) {
                        view.setPadding(0, top, 0, bottom);
                    }
                    return androidx.core.view.WindowInsetsCompat.CONSUMED;
                }
        );

        requestMediaNotificationPermission();

        if (getBridge() != null) {
            WebView webView = getBridge().getWebView();
            webView.setLayerType(WebView.LAYER_TYPE_HARDWARE, null);
            webView.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
            webView.setScrollBarStyle(WebView.SCROLLBARS_INSIDE_OVERLAY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
            }

            webView.addJavascriptInterface(
                    new AndroidThemeBridge(),
                    "AndroidTheme"
            );
            getBridge().addWebViewListener(new WebViewListener() {
                @Override
                public void onPageLoaded(WebView webView) {
                    webView.post(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null));
                    webView.post(() -> webView.evaluateJavascript(iframeNavigationBridgeScript(), null));
                    webView.post(() -> webView.evaluateJavascript(themeColorBridgeScript(), null));
                    webView.post(() -> webView.evaluateJavascript(performanceBridgeScript(), null));
                    webView.postDelayed(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null), 750);
                    webView.postDelayed(() -> webView.evaluateJavascript(iframeNavigationBridgeScript(), null), 750);
                    webView.postDelayed(() -> webView.evaluateJavascript(themeColorBridgeScript(), null), 750);
                    webView.postDelayed(() -> webView.evaluateJavascript(performanceBridgeScript(), null), 750);
                    webView.postDelayed(() -> webView.evaluateJavascript(mediaSessionBridgeScript(), null), 2500);
                }
            });

            getBridge().getWebView().postDelayed(
                    () -> getBridge().eval(mediaSessionBridgeScript(), null),
                    1000
            );
            getBridge().getWebView().postDelayed(
                    () -> getBridge().eval(iframeNavigationBridgeScript(), null),
                    1000
            );
            getBridge().getWebView().postDelayed(
                    () -> getBridge().eval(themeColorBridgeScript(), null),
                    1000
            );
            getBridge().getWebView().postDelayed(
                    () -> getBridge().eval(performanceBridgeScript(), null),
                    1000
            );
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleAndroidBack();
            }
        });
    }

    private void handleAndroidBack() {
        if (getBridge() == null) {
            finish();
            return;
        }

        WebView webView = getBridge().getWebView();
        if (webView == null) {
            finish();
            return;
        }

        webView.evaluateJavascript(
                "(function(){"
                + "const frame=document.querySelector('#emm');"
                + "if(!frame)return false;"

                + "function normalize(value){"
                + "try{"
                + "const u=new URL(value,location.href);"
                + "if(u.origin!==location.origin)return '';"
                + "return u.pathname+u.search+u.hash;"
                + "}catch(e){return '';}"
                + "}"

                + "let current='';"
                + "try{current=normalize(frame.contentWindow.location.href);}catch(e){"
                + "try{current=normalize(frame.src||frame.getAttribute('src')||'');}catch(ignore){current='';}"
                + "}"

                + "const topKey=location.origin+location.pathname+location.search;"
                + "let state=window.__emmNavigationState;"
                + "if(!state||state.topKey!==topKey){"
                + "state={topKey,stack:current?[current]:['/'],index:0,suppress:'',suppressCount:0};"
                + "if(current&&current!=='/'&&state.stack.length===1)state.stack=['/',current];"
                + "state.index=Math.max(0,state.stack.length-1);"
                + "window.__emmNavigationState=state;"
                + "}"

                + "let stack=state.stack||[];"
                + "let index=Number.isInteger(state.index)?state.index:stack.length-1;"
                + "if(state.suppress&&state.suppressCount>0&&current!==state.suppress){"
                + "frame.src=state.suppress;"
                + "return true;"
                + "}"
                + "if(current){"
                + "if(state.suppress&&state.suppress===current){"
                + "state.suppress='';state.suppressCount=0;"
                + "index=stack.indexOf(current);if(index<0){index=stack.length-1;}"
                + "}else if(stack[index]!==current){"
                + "if(index<stack.length-1&&stack[index+1]===current){"
                + "index++;"
                + "}else{"
                + "stack=stack.slice(0,index+1);"
                + "if(stack[stack.length-1]!==current)stack.push(current);"
                + "index=stack.length-1;"
                + "}"
                + "}"
                + "state.stack=stack;state.index=index;"
                + "window.__emmNavigationState=state;"
                + "}"

                + "if(index>0){"
                + "index--;"
                + "const previous=stack[index]||'/';"
                + "state.index=index;state.stack=stack;state.suppress=previous;state.suppressCount=2;"
                + "window.__emmNavigationState=state;"
                + "frame.src=previous;"
                + "return true;"
                + "}"

                + "if(current&&normalize(current)!=='/'&&normalize(current)!==''){"
                + "state.stack=['/'];state.index=0;state.suppress='/';state.suppressCount=2;"
                + "window.__emmNavigationState=state;"
                + "frame.src='/';"
                + "return true;"
                + "}"

                + "return false;"
                + "})()",
                value -> {
                    if (!"true".equals(value)) {
                        if (webView.canGoBack()) {
                            webView.goBack();
                        } else {
                            finish();
                        }
                    }
                }
        );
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
                + "let audio=null, observer=null, handlersBound=false, lastKey='', lastPlaybackState='';"

                + "function absolute(src){"
                + "if(!src)return '';"
                + "try{const u=new URL(src,location.href);return /^https?:$/i.test(u.protocol)?u.href:'';}catch(e){return '';}"
                + "}"

                + "function text(id){const el=document.getElementById(id);return el?.textContent?.trim()||'';}"

                + "function syncPosition(force=false){"
                + "if(!audio)return;"
                + "const duration=Number.isFinite(audio.duration)?audio.duration:0;"
                + "const position=Number.isFinite(audio.currentTime)?audio.currentTime:0;"
                + "const playbackRate=Number.isFinite(audio.playbackRate)&&audio.playbackRate>0?audio.playbackRate:1;"
                + "if(duration>0)native.setPositionState({duration,position:Math.max(0,Math.min(position,duration)),playbackRate}).catch(()=>{});"
                + "const playbackState=audio.paused?'paused':'playing';"
                + "if(force||playbackState!==lastPlaybackState){lastPlaybackState=playbackState;native.setPlaybackState({playbackState}).catch(()=>{});}"
                + "}"

                + "function syncMetadata(force=false){"
                + "const title=text('song-title')||document.title||'Music Player';"
                + "const album=text('album')||'Music Player';"
                + "const artistEls=[...document.querySelectorAll('.artists_ .artist_ label, .artists_ label, .artists_')];"
                + "const artist=artistEls.map(el=>el.textContent?.trim()).filter(Boolean).filter((v,i,a)=>a.indexOf(v)===i).join(', ')||album;"
                + "const src=absolute(document.getElementById('artwork-img')?.currentSrc||document.getElementById('artwork-img')?.src||'');"
                + "const key=`${title}|${artist}|${album}|${src}|${audio?.currentSrc||audio?.src||''}`;"
                + "if(!force&&key===lastKey)return;"
                + "lastKey=key;"
                + "const artwork=src?[{src,sizes:'720x720',type:'image/jpeg'}]:[];"
                + "native.setMetadata({title,artist,album,artwork}).catch(()=>{});"
                + "}"

                + "function bindActions(){"
                + "if(handlersBound)return;handlersBound=true;"
                + "const action=(name,fn)=>{try{native.setActionHandler({action:name},details=>fn(details||{})).catch(()=>{});}catch(e){}};"
                + "action('play',()=>{if(audio&&audio.paused)audio.play().catch(()=>{});});"
                + "action('pause',()=>{if(audio&&!audio.paused)audio.pause();});"
                + "action('seekbackward',d=>{if(audio&&Number.isFinite(audio.currentTime)){const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;audio.currentTime=Math.max(0,audio.currentTime-offset);syncPosition(true);}});"
                + "action('seekforward',d=>{if(audio&&Number.isFinite(audio.currentTime)){const offset=Number.isFinite(d?.seekOffset)?d.seekOffset:10;const max=Number.isFinite(audio.duration)?audio.duration:Infinity;audio.currentTime=Math.min(max,audio.currentTime+offset);syncPosition(true);}});"
                + "action('seekto',d=>{if(audio&&Number.isFinite(d?.seekTime)){const max=Number.isFinite(audio.duration)?audio.duration:d.seekTime;audio.currentTime=Math.max(0,Math.min(d.seekTime,max));syncPosition(true);}});"
                + "action('previoustrack',()=>document.getElementById('prev')?.click());"
                + "action('nexttrack',()=>document.getElementById('next')?.click());"
                + "action('stop',()=>{if(audio){audio.pause();if(Number.isFinite(audio.currentTime))audio.currentTime=0;}native.setPlaybackState({playbackState:'none'}).catch(()=>{});});"
                + "}"

                + "function bindAudio(){"
                + "const next=document.querySelector('#audio');"
                + "if(!next||next===audio)return;"
                + "audio=next;"
                + "audio.addEventListener('play',()=>syncPosition(true));"
                + "audio.addEventListener('pause',()=>syncPosition(true));"
                + "audio.addEventListener('ended',()=>syncPosition(true));"
                + "audio.addEventListener('loadedmetadata',()=>{lastKey='';syncMetadata(true);syncPosition(true);});"
                + "audio.addEventListener('seeked',()=>syncPosition(true));"
                + "audio.addEventListener('ratechange',()=>syncPosition(true));"
                + "document.querySelector('#progress')?.addEventListener('input',()=>syncPosition(true));"
                + "syncMetadata(true);syncPosition(true);"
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

    private String iframeNavigationBridgeScript() {
        return "(function(){"
                + "if(window.__emmNavigationBridge)return window.__emmNavigationBridge.refresh();"
                + "let observer=null;"

                + "function normalize(value){"
                + "try{"
                + "const u=new URL(value,location.href);"
                + "if(u.origin!==location.origin)return '';"
                + "return u.pathname+u.search+u.hash;"
                + "}catch(e){return '';}"
                + "}"

                + "function sync(){"
                + "const frame=document.querySelector('#emm');"
                + "if(!frame)return;"

                + "let src='';"
                + "try{src=normalize(frame.contentWindow.location.href);}catch(e){"
                + "src=normalize(frame.src||frame.getAttribute('src')||'');"
                + "}"
                + "if(!src)return;"

                + "const topKey=location.origin+location.pathname+location.search;"
                + "let state=window.__emmNavigationState;"
                + "if(!state||state.topKey!==topKey){"
                + "state={topKey,stack:[src],index:0,suppress:'',suppressCount:0};"
                + "window.__emmNavigationState=state;"
                + "}else{"
                + "let stack=state.stack||[];"
                + "let index=Number.isInteger(state.index)?state.index:stack.length-1;"

                + "if(state.suppress===src&&state.suppressCount>0){"
                + "state.suppressCount--;"
                + "if(state.suppressCount===0)state.suppress='';"
                + "const existing=stack.indexOf(src);"
                + "if(existing>=0)index=existing;"
                + "}else if(stack[index]!==src){"
                + "if(index<stack.length-1&&stack[index+1]===src){"
                + "index++;"
                + "}else{"
                + "stack=stack.slice(0,index+1);"
                + "if(stack[stack.length-1]!==src)stack.push(src);"
                + "index=stack.length-1;"
                + "}"
                + "}"

                + "state.stack=stack;state.index=index;"
                + "window.__emmNavigationState=state;"
                + "}"
                + "}"

                + "sync();"

                + "const frame=document.querySelector('#emm');"
                + "if(frame){"
                + "frame.removeEventListener('load',sync);"
                + "frame.addEventListener('load',sync);"
                + "}"

                + "if(window.MutationObserver){"
                + "observer=new MutationObserver(sync);"
                + "observer.observe(document,{subtree:true,childList:true,attributes:true,attributeFilter:['src']});"
                + "}"

                + "const bridge={refresh(){sync();},destroy(){observer?.disconnect();},};"
                + "window.__emmNavigationBridge=bridge;"
                + "})();";
    }

    private String performanceBridgeScript() {
        return "(function(){"
                + "if(window.__emmPerformanceBridge)return window.__emmPerformanceBridge.refresh();"
                + "const frame=document.querySelector('#emm');"
                + "if(frame){"
                + "frame.style.transform='translateZ(0)';"
                + "frame.style.willChange='transform';"
                + "frame.style.contain='layout paint style';"
                + "frame.style.backfaceVisibility='hidden';"
                + "frame.style.WebkitBackfaceVisibility='hidden';"
                + "}"
                + "const player=document.querySelector('#player');"
                + "if(player){"
                + "player.style.transform='translateZ(0)';"
                + "player.style.backfaceVisibility='hidden';"
                + "player.style.WebkitBackfaceVisibility='hidden';"
                + "player.style.willChange='transform, opacity';"
                + "}"
                + "window.__emmPerformanceBridge={refresh(){const f=document.querySelector('#emm');if(f){f.style.transform='translateZ(0)';f.style.willChange='transform';}}};"
                + "})();";
    }

    private String themeColorBridgeScript() {
        return "(function(){"
                + "window.setPWAThemeColor=function(color){"
                + "if(typeof color==='string'&&/^#[0-9A-Fa-f]{6}$/.test(color)){"
                + "let meta=document.querySelector('meta[name=\"theme-color\"]');"
                + "if(!meta){meta=document.createElement('meta');meta.name='theme-color';document.head.appendChild(meta);}"
                + "meta.setAttribute('content',color);"
                + "try{AndroidTheme?.setThemeColor(color);}catch(e){}"
                + "}};"
                + "if(window.__emmThemeBridge){window.__emmThemeBridge.sync();return;}"
                + "let observers=[],last='';"
                + "function sync(){"
                + "let meta=document.querySelector('meta[name=\"theme-color\"]');"
                + "let frame=document.querySelector('#emm');"
                + "try{if(!meta&&frame?.contentDocument){meta=frame.contentDocument.querySelector('meta[name=\"theme-color\"]');}}catch(e){}"
                + "if(!meta&&frame){try{meta=frame.contentDocument?.querySelector('meta[name=\"theme-color\"]');}catch(e){}}"
                + "const color=(meta?.getAttribute('content')||'#171616').trim();"
                + "if(color===last)return;last=color;"
                + "try{AndroidTheme?.setThemeColor(color);}catch(e){}"
                + "}"
                + "function observeDocument(doc){"
                + "if(!doc||typeof MutationObserver==='undefined')return;"
                + "const observer=new MutationObserver(sync);"
                + "observer.observe(doc.documentElement,{subtree:true,childList:true,attributes:true,attributeFilter:['content','name']});"
                + "observers.push(observer);"
                + "}"
                + "sync();observeDocument(document);"
                + "const frame=document.querySelector('#emm');"
                + "if(frame){"
                + "const attach=()=>{try{observeDocument(frame.contentDocument);}catch(e){}sync();};"
                + "frame.removeEventListener('load',attach);frame.addEventListener('load',attach);"
                + "try{attach();}catch(e){}"
                + "}"
                + "window.__emmThemeBridge={sync,destroy(){observers.forEach(o=>o.disconnect());observers=[];}};"
                + "})();";
    }

    @JavascriptInterface
    public void setThemeColor(String color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor(color));
        }
    }

    private class AndroidThemeBridge {
        @JavascriptInterface
        public void setStatusBarColor(String color) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                getWindow().setStatusBarColor(Color.parseColor(color));
            }
        }

        @JavascriptInterface
        public void setNavigationBarColor(String color) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                getWindow().setNavigationBarColor(Color.parseColor(color));
            }
        }

        @JavascriptInterface
        public void setThemeColor(String color) {
            runOnUiThread(() -> {
                if (color == null || !color.matches("#[0-9A-Fa-f]{6}")) return;

                Window window = getWindow();
                int parsed = Color.parseColor(color);
                window.setStatusBarColor(parsed);
                window.setNavigationBarColor(parsed);

                double luminance = (
                        0.2126 * Color.red(parsed)
                        + 0.7152 * Color.green(parsed)
                        + 0.0722 * Color.blue(parsed)
                ) / 255.0;

                WindowInsetsControllerCompat controller =
                        WindowCompat.getInsetsController(window, window.getDecorView());
                boolean useLightIcons = luminance < 0.55;
                controller.setAppearanceLightStatusBars(!useLightIcons);
                controller.setAppearanceLightNavigationBars(!useLightIcons);
            });
        }
    }
}
