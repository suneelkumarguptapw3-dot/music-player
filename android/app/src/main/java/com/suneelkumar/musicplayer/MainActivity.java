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
                  const findAudio = () => document.querySelector('audio');
                  const native = () => window.Capacitor?.Plugins?.MediaSession;
                  let currentAudio = null;
                  let lastSrc = '';
                  let lastPlaybackState = '';
                  let lastPositionUpdate = 0;

                  const syncMetadata = () => {
                    const audio = findAudio();
                    if (!audio || !native()) return;
                    const src = audio.currentSrc || audio.src;
                    if (!src || src === lastSrc) return;
                    lastSrc = src;

                    const title = document.querySelector('#song-title, [data-song-title], h1')?.textContent?.trim()
                      || document.title || 'Music Player';
                    const artist = document.querySelector('.artist-name, [data-artist], #song-artist')?.textContent?.trim()
                      || 'Music Player';
                    const album = document.querySelector('[data-album]')?.textContent?.trim() || 'Music';
                    const artwork = document.querySelector('#artwork, .artwork img, .album img')?.currentSrc
                      || document.querySelector('#artwork, .artwork img, .album img')?.src
                      || location.origin + '/icon.svg';

                    native().setMetadata({
                      title, artist, album,
                      artwork: [{ src: artwork, sizes: '512x512', type: 'image/png' }]
                    }).catch(() => {});
                  };

                  const syncPlayback = () => {
                    const audio = findAudio();
                    if (!audio || !native()) return;
                    const state = audio.paused ? 'paused' : 'playing';
                    if (state !== lastPlaybackState) {
                      lastPlaybackState = state;
                      native().setPlaybackState({ playbackState: state }).catch(() => {});
                    }
                  };

                  const syncPosition = () => {
                    const audio = findAudio();
                    if (!audio || !native() || !Number.isFinite(audio.duration) || audio.duration <= 0) return;
                    const now = Date.now();
                    if (now - lastPositionUpdate < 1000) return;
                    lastPositionUpdate = now;
                    native().setPositionState({
                      duration: audio.duration,
                      position: audio.currentTime,
                      playbackRate: audio.playbackRate || 1
                    }).catch(() => {});
                  };

                  const bindAudio = () => {
                    const audio = findAudio();
                    if (!audio || audio === currentAudio || !native()) return;
                    currentAudio = audio;
                    lastSrc = '';
                    lastPlaybackState = '';

                    audio.preload = 'auto';
                    audio.addEventListener('play', () => {
                      syncMetadata();
                      syncPlayback();
                      syncPosition();
                    });
                    audio.addEventListener('pause', syncPlayback);
                    audio.addEventListener('ended', syncPlayback);
                    audio.addEventListener('loadedmetadata', () => {
                      syncMetadata();
                      syncPosition();
                    });
                    audio.addEventListener('timeupdate', syncPosition);

                    native().setActionHandler({ action: 'play' }, () => audio.play().catch(() => {}));
                    native().setActionHandler({ action: 'pause' }, () => audio.pause());
                    native().setActionHandler({ action: 'seekbackward' }, details => {
                      audio.currentTime = Math.max(0, audio.currentTime - (details.seekTime || 10));
                      syncPosition();
                    });
                    native().setActionHandler({ action: 'seekforward' }, details => {
                      audio.currentTime = Math.min(audio.duration || Infinity, audio.currentTime + (details.seekTime || 10));
                      syncPosition();
                    });
                    native().setActionHandler({ action: 'nexttrack' }, () => {
                      if (typeof window.play_next_song === 'function') window.play_next_song();
                    });
                    native().setActionHandler({ action: 'previoustrack' }, () => {
                      if (typeof window.play_prev_song === 'function') window.play_prev_song();
                    });

                    syncMetadata();
                    syncPlayback();
                    syncPosition();
                  };

                  bindAudio();
                  setInterval(bindAudio, 2000);
                })();
                """;
                webView.evaluateJavascript(bridgeScript, null);
            }
        });
    }
}
