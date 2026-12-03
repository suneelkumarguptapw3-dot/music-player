package com.suneelkumar.musicplayer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;

import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

public class NativeMusicService extends Service {
    private static final int NOTIFICATION_ID = 2118;
    private static final String CHANNEL_ID = "music_playback";

    private ExoPlayer player;
    private MediaSessionCompat mediaSession;
    private final IBinder binder = new LocalBinder();
    private String title = "Music Player";
    private String artist = "Music Player";
    private Bitmap artwork;

    public class LocalBinder extends Binder {
        NativeMusicService getService() { return NativeMusicService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();

        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(15000)
                .setReadTimeoutMs(15000)
                .setAllowCrossProtocolRedirects(true);

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(30000, 120000, 2500, 5000)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build();

        player = new ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .setMediaSourceFactory(new ProgressiveMediaSource.Factory(http))
                .setHandleAudioBecomingNoisy(true)
                .setSeekBackIncrementMs(10000)
                .setSeekForwardIncrementMs(10000)
                .build();

        mediaSession = new MediaSessionCompat(this, "NativeMusicSession");
        mediaSession.setCallback(new MediaSessionCompat.Callback() {
            @Override public void onPlay() { play(); }
            @Override public void onPause() { pause(); }
            @Override public void onSeekTo(long pos) { seek(pos); }
            @Override public void onSkipToNext() { sendControl("next"); }
            @Override public void onSkipToPrevious() { sendControl("previous"); }
        });

        player.addListener(new Player.Listener() {
            @Override public void onIsPlayingChanged(boolean isPlaying) {
                updatePlaybackState(isPlaying);
                if (isPlaying) startForeground(NOTIFICATION_ID, buildNotification());
                else updateNotification();
            }
        });

        mediaSession.setActive(true);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Music Playback", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Music playback controls");
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    public void setSource(String url, String title, String artist) {
        this.title = title == null ? "Music Player" : title;
        this.artist = artist == null ? "Music Player" : artist;
        updateMetadata();
        player.setMediaItem(MediaItem.fromUri(url));
        player.prepare();
    }

    public void play() {
        if (player.getMediaItemCount() == 0) return;
        player.play();
    }

    public void pause() { player.pause(); }

    public void seek(long milliseconds) { player.seekTo(milliseconds); }

    public long getPosition() { return player.getCurrentPosition(); }

    public long getDuration() { return player.getDuration(); }

    public boolean isPlaying() { return player.isPlaying(); }

    private void updateMetadata() {
        MediaMetadataCompat.Builder metadata = new MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDuration() < 0 ? 0 : getDuration());
        if (artwork != null) metadata.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artwork);
        mediaSession.setMetadata(metadata.build());
    }

    private void updatePlaybackState(boolean playing) {
        long actions = PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE
                | PlaybackStateCompat.ACTION_SEEK_TO | PlaybackStateCompat.ACTION_SKIP_TO_NEXT
                | PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS;
        PlaybackStateCompat state = new PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(playing ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED,
                        player.getCurrentPosition(), playing ? 1f : 0f)
                .build();
        mediaSession.setPlaybackState(state);
        updateMetadata();
        updateNotification();
    }

    private Notification buildNotification() {
        Intent openApp = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(artist)
                .setContentIntent(content)
                .setOnlyAlertOnce(true)
                .setOngoing(player.isPlaying())
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setStyle(new MediaStyle().setMediaSession(mediaSession.getSessionToken()).setShowActionsInCompactView(0, 1, 2));

        if (artwork != null) builder.setLargeIcon(artwork);

        PendingIntent prev = mediaButtonIntent("previous");
        PendingIntent playPause = mediaButtonIntent(player.isPlaying() ? "pause" : "play");
        PendingIntent next = mediaButtonIntent("next");

        builder.addAction(android.R.drawable.ic_media_previous, "Previous", prev)
               .addAction(player.isPlaying() ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                       player.isPlaying() ? "Pause" : "Play", playPause)
               .addAction(android.R.drawable.ic_media_next, "Next", next);
        return builder.build();
    }

    private PendingIntent mediaButtonIntent(String action) {
        Intent intent = new Intent(this, NativeMediaButtonReceiver.class);
        intent.setAction(action);
        return PendingIntent.getBroadcast(this, action.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
    }

    private void updateNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        manager.notify(NOTIFICATION_ID, buildNotification());
    }

    private void sendControl(String action) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction("com.suneelkumar.musicplayer.MEDIA_CONTROL");
        intent.putExtra("control", action);
        sendBroadcast(intent);
    }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        mediaSession.release();
        player.release();
        super.onDestroy();
    }
}
