package com.suneelkumar.musicplayer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NativeMediaButtonReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Intent control = new Intent(context, MainActivity.class);
        control.setAction("com.suneelkumar.musicplayer.MEDIA_CONTROL");
        control.putExtra("control", intent.getAction());
        control.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        context.startActivity(control);
    }
}
