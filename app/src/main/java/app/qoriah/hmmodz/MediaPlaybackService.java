package app.qoriah.hmmodz;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;

public class MediaPlaybackService extends Service {
    public static final String ACTION_PLAYING = "app.qoriah.hmmodz.PLAYING";
    public static final String ACTION_PAUSED = "app.qoriah.hmmodz.PAUSED";
    public static final String ACTION_METADATA = "app.qoriah.hmmodz.METADATA";
    public static final String ACTION_POSITION = "app.qoriah.hmmodz.POSITION";
    public static final String ACTION_STOP = "app.qoriah.hmmodz.STOP";
    private static final String CHANNEL = "qoriah_media";
    private static final int NOTIFICATION_ID = 741;
    private MediaSession mediaSession;
    private String title = "Qoriah Online";
    private String artist = "Pemutar Murotal";
    private boolean playing;
    private boolean foregroundStarted;
    private long position;
    private long duration;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        mediaSession = new MediaSession(this, "QoriahOnlineSession");
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { MainActivity.dispatchMediaAction("play"); setPlaying(true); }
            @Override public void onPause() { MainActivity.dispatchMediaAction("pause"); setPlaying(false); }
            @Override public void onSkipToNext() { MainActivity.dispatchMediaAction("next"); }
            @Override public void onSkipToPrevious() { MainActivity.dispatchMediaAction("previous"); }
            @Override public void onSeekTo(long p) { MainActivity.dispatchMediaAction("seek:" + p); }
        });
        mediaSession.setActive(true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        String action = intent.getAction();
        if ("PLAY".equals(action)) { MainActivity.dispatchMediaAction("play"); playing = true; }
        else if ("PAUSE".equals(action)) { MainActivity.dispatchMediaAction("pause"); playing = false; }
        else if ("NEXT".equals(action)) { MainActivity.dispatchMediaAction("next"); }
        else if ("PREVIOUS".equals(action)) { MainActivity.dispatchMediaAction("previous"); }
        if (ACTION_STOP.equals(action)) {
            stopForeground(true);
            foregroundStarted = false;
            if (mediaSession != null) mediaSession.setActive(false);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent.hasExtra("title")) title = intent.getStringExtra("title");
        if (intent.hasExtra("artist")) artist = intent.getStringExtra("artist");
        if (intent.hasExtra("position")) position = (long)(intent.getDoubleExtra("position", 0) * 1000);
        if (intent.hasExtra("duration")) duration = (long)(intent.getDoubleExtra("duration", 0) * 1000);
        if (ACTION_PLAYING.equals(action) || ACTION_POSITION.equals(action)) playing = true;
        if (ACTION_PAUSED.equals(action)) playing = false;
        updateSession();
        if (ACTION_POSITION.equals(action)) {
            if (!foregroundStarted) {
                startForeground(NOTIFICATION_ID, notification());
                foregroundStarted = true;
            }
            return START_STICKY;
        }
        startForeground(NOTIFICATION_ID, notification());
        foregroundStarted = true;
        return START_STICKY;
    }

    private void setPlaying(boolean value) {
        playing = value;
        updateSession();
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID, notification());
    }

    private void updateSession() {
        if (mediaSession == null) return;
        mediaSession.setMetadata(new MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Qoriah Online")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration).build());
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE |
            PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT |
            PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO;
        mediaSession.setPlaybackState(new PlaybackState.Builder()
            .setActions(actions)
            .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, position, 1f)
            .build());
    }

    private Notification notification() {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, pendingFlags());
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(content)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(playing)
            .addAction(action(android.R.drawable.ic_media_previous, "Sebelumnya", "PREVIOUS", 2))
            .addAction(action(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                playing ? "Jeda" : "Putar", playing ? "PAUSE" : "PLAY", 3))
            .addAction(action(android.R.drawable.ic_media_next, "Berikutnya", "NEXT", 4))
            .addAction(action(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", "STOP", 5));
        if (Build.VERSION.SDK_INT >= 21) {
            builder.setStyle(new Notification.MediaStyle()
                .setMediaSession(mediaSession.getSessionToken())
                .setShowActionsInCompactView(0, 1, 2));
        }
        return builder.build();
    }

    private Notification.Action action(int icon, String label, String command, int request) {
        Intent intent = new Intent(this, MediaPlaybackService.class);
        intent.setAction("STOP".equals(command) ? ACTION_STOP : command);
        PendingIntent pending = PendingIntent.getService(this, request, intent, pendingFlags());
        return new Notification.Action.Builder(icon, label, pending).build();
    }

    private int pendingFlags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Pemutar Qoriah Online", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Kontrol pemutaran murotal di latar belakang");
            channel.setShowBadge(false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) { super.onTaskRemoved(rootIntent); }

    @Override
    public void onDestroy() {
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}