package com.suneelkumar.musicplayer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.webkit.WebView;

import androidx.activity.EdgeToEdge;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.WebViewListener;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(NativeMusicPlugin.class);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        if (android.os.Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        handleMediaControl(getIntent());

        Bridge bridge = getBridge();
        bridge.addWebViewListener(new WebViewListener() {
            @Override
            public void onPageLoaded(WebView webView) {
                String bridgeScript = """
                (() => {
                  const native = window.Capacitor?.Plugins?.NativeMusic;
                  if (!native) return;

                  let boundAudio = null;
                  let lastNativeUrl = '';

                  const bindNativePlayer = () => {
                    const audio = document.querySelector('audio');
                    if (!audio || audio === boundAudio) return;
                    boundAudio = audio;

                    const syncNativeTrack = () => {
                      const url = audio.currentSrc || audio.src;
                      if (!url || url === lastNativeUrl) return;
                      lastNativeUrl = url;
                      const title = document.querySelector('#song-title')?.textContent?.trim()
                        || document.title || 'Music Player';
                      const artist = document.querySelector('#album')?.textContent?.trim()
                        || 'Music Player';

                      native.setSource({ url, title, artist }).catch(() => {});
                      if (!audio.paused) {
                        audio.pause();
                        native.play().catch(() => {});
                      }
                    };

                    audio.preload = 'metadata';
                    audio.addEventListener('loadstart', syncNativeTrack);
                    audio.addEventListener('loadedmetadata', syncNativeTrack);
                    audio.addEventListener('play', () => {
                      syncNativeTrack();
                      audio.pause();
                      native.play().catch(() => {});
                    });
                    audio.addEventListener('pause', () => native.pause().catch(() => {}));
                    audio.addEventListener('seeked', () => {
                      native.seek({ position: audio.currentTime }).catch(() => {});
                    });

                    syncNativeTrack();
                  };

                  bindNativePlayer();
                  setInterval(bindNativePlayer, 1500);

                  window.NativeMusicBridge = {
                    play: () => native.play(),
                    pause: () => native.pause(),
                    seek: position => native.seek({ position }),
                    next: () => window.play_next_song?.(),
                    previous: () => window.play_prev_song?.()
                  };
                })();
                """;
                webView.evaluateJavascript(bridgeScript, null);
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleMediaControl(intent);
    }

    private void handleMediaControl(Intent intent) {
        if (intent == null || !"com.suneelkumar.musicplayer.MEDIA_CONTROL".equals(intent.getAction())) return;
        String control = intent.getStringExtra("control");
        if (control == null) return;

        Bridge bridge = getBridge();
        if (bridge == null) return;
        WebView webView = bridge.getWebView();
        if (webView == null) return;

        String code;
        if ("next".equals(control)) code = "window.play_next_song?.()";
        else if ("previous".equals(control)) code = "window.play_prev_song?.()";
        else if ("play".equals(control)) code = "window.NativeMusicBridge?.play?.()";
        else code = "window.NativeMusicBridge?.pause?.()";
        webView.evaluateJavascript(code, null);
    }
}
