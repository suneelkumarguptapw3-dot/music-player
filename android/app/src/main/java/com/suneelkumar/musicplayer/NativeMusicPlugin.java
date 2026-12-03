package com.suneelkumar.musicplayer;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "NativeMusic")
public class NativeMusicPlugin extends Plugin {
    private NativeMusicService musicService;
    private boolean bound;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            musicService = ((NativeMusicService.LocalBinder) service).getService();
            bound = true;
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            bound = false;
            musicService = null;
        }
    };

    @Override
    public void load() {
        Intent intent = new Intent(getContext(), NativeMusicService.class);
        getContext().bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    @PluginMethod
    public void setSource(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (musicService == null) { call.reject("Native music service is starting"); return; }
            String url = call.getString("url", "");
            String title = call.getString("title", "Music Player");
            String artist = call.getString("artist", "Music Player");
            Intent intent = new Intent(getContext(), NativeMusicService.class);
            getContext().startForegroundService(intent);
            musicService.setSource(url, title, artist);
            call.resolve();
        });
    }

    @PluginMethod
    public void play(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (musicService != null) musicService.play();
            call.resolve();
        });
    }

    @PluginMethod
    public void pause(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (musicService != null) musicService.pause();
            call.resolve();
        });
    }

    @PluginMethod
    public void seek(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (musicService != null) musicService.seek(Math.round(call.getDouble("position", 0.0) * 1000.0));
            call.resolve();
        });
    }

    @PluginMethod
    public void state(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
            result.put("playing", musicService != null && musicService.isPlaying());
            result.put("position", musicService == null ? 0 : musicService.getPosition() / 1000.0);
            result.put("duration", musicService == null ? 0 : musicService.getDuration() / 1000.0);
            call.resolve(result);
        });
    }
}
