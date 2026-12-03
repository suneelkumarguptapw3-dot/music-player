package com.suneelkumar.musicplayer;

import android.os.Bundle;
import android.webkit.WebView;

import androidx.activity.EdgeToEdge;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.Manifest;
import android.content.pm.PackageManager;

import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.WebViewListener;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        if (android.os.Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        Bridge bridge = getBridge();
        bridge.addWebViewListener(new WebViewListener() {
            @Override
            public void onPageLoaded(WebView webView) {
                String bridgeScript = """
                (() => {
                  const findAudio = () => document.querySelector('audio') || document.querySelector('video[autoplay]');
                  const plugin = () => window.Capacitor?.Plugins?.MediaSession;
                  let lastSrc = '';

                  const metadata = () => {
                    const audio = findAudio();
                    if (!audio) return;
                    const title = document.querySelector('#song-title, [data-song-title], h1')?.textContent?.trim()
                      || document.title || 'Music Player';
                    const artist = document.querySelector('.artist-name, [data-artist], #song-artist')?.textContent?.trim()
                      || 'Music Player';
                    const album = document.querySelector('[data-album]')?.textContent?.trim() || 'Music';
                    const artwork = document.querySelector('#artwork, .artwork img, .album img, img')?.src
                      || location.origin + '/icon.svg';

                    if (audio.src === lastSrc && !audio.paused) return;
                    lastSrc = audio.src;
                    plugin()?.setMetadata({
                      title, artist, album,
                      artwork: [{ src: artwork, sizes: '512x512', type: 'image/webp' }]
                    }).catch(() => {});
                  };

                  const sync = () => {
                    const audio = findAudio();
                    const native = plugin();
                    if (!audio || !native) return;

                    metadata();
                    native.setPlaybackState({ playbackState: audio.paused ? 'paused' : 'playing' }).catch(() => {});
                    native.setPositionState({
                      duration: Number.isFinite(audio.duration) ? audio.duration : 0,
                      position: Number.isFinite(audio.currentTime) ? audio.currentTime : 0,
                      playbackRate: audio.playbackRate || 1
                    }).catch(() => {});
                  };

                  const install = () => {
                    const native = plugin();
                    const audio = findAudio();
                    if (!native || !audio) return;

                    native.setActionHandler({ action: 'play' }, () => audio.play());
                    native.setActionHandler({ action: 'pause' }, () => audio.pause());
                    native.setActionHandler({ action: 'seekbackward' }, details => {
                      audio.currentTime = Math.max(0, audio.currentTime - (details.seekTime || 10));
                    });
                    native.setActionHandler({ action: 'seekforward' }, details => {
                      audio.currentTime = Math.min(audio.duration || Infinity, audio.currentTime + (details.seekTime || 10));
                    });

                    ['play','pause','ended','timeupdate','durationchange','loadedmetadata','ratechange'].forEach(type => {
                      if (!audio.dataset.nativeMediaBound) {
                        audio.addEventListener(type, sync);
                      }
                    });
                    audio.dataset.nativeMediaBound = '1';
                    sync();
                  };

                  install();
                  new MutationObserver(() => install()).observe(document.documentElement, { childList: true, subtree: true });
                  setInterval(sync, 1000);
                })();
                """;
                webView.evaluateJavascript(bridgeScript, null);
            }
        });
    }
}
