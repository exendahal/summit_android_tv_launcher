package np.exendahal.summitlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What another app is playing (Spotify, YouTube Music...). With notification access for {@link MediaListener} it
 * reads the app's media session: artwork, title, artist, progress. Without it (never granted on low-RAM TVs such as
 * the Mi TV) it can only tell that music is playing and guesses the app from usage access. Start it while the screen
 * is visible and stop it after.
 */
final class NowPlaying implements MediaSessionManager.OnActiveSessionsChangedListener {
    /** A paused session keeps showing this long, then leaves. */
    static final long LINGER_MS = 10 * 60_000;

    private final Context c;
    private final Runnable onChange;
    private final ComponentName listener;
    private final AudioManager audio;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<MediaController> sessions = new ArrayList<>();
    private boolean sessionAccess;
    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(@Nullable PlaybackState state) { onChange.run(); }
        @Override public void onMetadataChanged(@Nullable MediaMetadata metadata) { onChange.run(); }
        @Override public void onSessionDestroyed() { onChange.run(); }
    };
    /**
     * Fallback only: any app starting or stopping audio. Music still counts as active for a moment after a pause,
     * so it looks again once the output has gone quiet.
     */
    private final AudioManager.AudioPlaybackCallback audioCallback = new AudioManager.AudioPlaybackCallback() {
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
            onChange.run();
            handler.removeCallbacks(onChange);
            handler.postDelayed(onChange, 3000);
        }
    };

    NowPlaying(Context c, Runnable onChange) {
        this.c = c;
        this.onChange = onChange;
        listener = new ComponentName(c, MediaListener.class);
        audio = c.getSystemService(AudioManager.class);
    }

    void start() {
        MediaSessionManager msm = c.getSystemService(MediaSessionManager.class);
        try {
            msm.addOnActiveSessionsChangedListener(this, listener, handler);
            sessionAccess = true;
            onActiveSessionsChanged(msm.getActiveSessions(listener));
        } catch (SecurityException noAccess) {
            sessionAccess = false;
            audio.registerAudioPlaybackCallback(audioCallback, handler);
            onChange.run();
        }
    }

    /** False on TVs that never grant notification access (low-RAM): only {@link #guessPackage} is known. */
    boolean hasSessionAccess() { return sessionAccess; }

    void stop() {
        if (sessionAccess) c.getSystemService(MediaSessionManager.class).removeOnActiveSessionsChangedListener(this);
        else audio.unregisterAudioPlaybackCallback(audioCallback);
        handler.removeCallbacks(onChange);
        for (MediaController m : sessions) m.unregisterCallback(callback);
        sessions.clear();
    }

    @Override
    public void onActiveSessionsChanged(@Nullable List<MediaController> list) {
        for (MediaController m : sessions) m.unregisterCallback(callback);
        sessions.clear();
        if (list != null) for (MediaController m : list) { m.registerCallback(callback, handler); sessions.add(m); }
        onChange.run();
    }

    /** The playing session, else one paused in the last {@link #LINGER_MS}; null when there is neither. */
    @Nullable
    MediaController current() {
        MediaController paused = null;
        long now = SystemClock.elapsedRealtime();
        for (MediaController m : sessions) {
            PlaybackState s = m.getPlaybackState();
            if (s == null || title(m.getMetadata()) == null) continue;
            if (s.getState() == PlaybackState.STATE_PLAYING) return m;
            if (paused == null && s.getState() == PlaybackState.STATE_PAUSED
                    && now - s.getLastPositionUpdateTime() < LINGER_MS) paused = m;
        }
        return paused;
    }

    /**
     * Without session access: the app that is probably playing, or null when no music plays.
     * ponytail: picks the most recently used media app, so music started in Spotify and left playing while YouTube
     * was opened later shows as YouTube; only notification access can say for sure.
     */
    @Nullable
    String guessPackage() {
        if (sessionAccess || !audio.isMusicActive()) return null;
        PackageManager pm = c.getPackageManager();
        for (AppsRepo.Recent r : AppsRepo.recents(c, 10)) {
            String pkg = r.app.pkg;
            if (!pm.queryIntentServices(new Intent("android.media.browse.MediaBrowserService").setPackage(pkg), 0).isEmpty()
                    || !pm.queryBroadcastReceivers(new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg), 0).isEmpty()) {
                return pkg;
            }
        }
        return null;
    }

    /** The app playing music right now (not paused): exact with session access, else {@link #guessPackage}. */
    @Nullable
    String playingPackage() {
        if (!sessionAccess) return guessPackage();
        MediaController m = current();
        PlaybackState s = m == null ? null : m.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING ? m.getPackageName() : null;
    }

    /** Sends a media key to the playing app, as the system would; true when it was one. */
    boolean sendMediaKey(KeyEvent e) {
        if (!isMediaKey(e.getKeyCode())) return false;
        audio.dispatchMediaKeyEvent(e);
        return true;
    }

    static boolean isMediaKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_MEDIA_PLAY: case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_NEXT: case KeyEvent.KEYCODE_MEDIA_PREVIOUS: case KeyEvent.KEYCODE_MEDIA_STOP:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: case KeyEvent.KEYCODE_MEDIA_REWIND:
                return true;
            default:
                return false;
        }
    }

    /**
     * Shows what is playing in {@code box}: artwork (else the app's icon), title, "artist · app" and, when given,
     * progress. Without session access: the app's icon and name. Hides the box when nothing plays.
     */
    void bind(View box, ImageView art, TextView title, TextView sub, @Nullable ProgressBar progress) {
        art.setClipToOutline(true); // rounds artwork to bg_art's corners
        MediaController m = current();
        String pkg = m != null ? m.getPackageName() : guessPackage();
        if (pkg == null) { box.setVisibility(View.GONE); return; }
        PackageManager pm = c.getPackageManager();
        CharSequence app = pkg;
        try { app = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)); }
        catch (PackageManager.NameNotFoundException ignored) { }

        MediaMetadata md = m == null ? null : m.getMetadata();
        Bitmap bmp = md == null ? null : md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (bmp == null && md != null) bmp = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (bmp == null && md != null) bmp = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (bmp != null) { // artwork on a rounded tile
            art.setBackgroundResource(R.drawable.bg_art);
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            art.setImageBitmap(bmp);
        } else { // the app's own icon, as it is: no tile behind its transparent corners
            art.setBackground(null);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            try { art.setImageDrawable(pm.getApplicationIcon(pkg)); }
            catch (PackageManager.NameNotFoundException e) { art.setImageDrawable(null); }
        }

        if (md == null) { // only the app is known: its name, no title to show
            title.setText(app);
            sub.setVisibility(View.GONE);
            if (progress != null) progress.setVisibility(View.GONE);
            box.setVisibility(View.VISIBLE);
            return;
        }
        title.setText(title(md));
        String artist = first(md, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
                MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        sub.setText(artist == null ? app : artist + " · " + app);
        sub.setVisibility(View.VISIBLE);
        if (progress != null) {
            PlaybackState s = m.getPlaybackState();
            int pm1000 = s == null ? -1 : permille(s.getPosition(), s.getLastPositionUpdateTime(), s.getPlaybackSpeed(),
                    s.getState() == PlaybackState.STATE_PLAYING, SystemClock.elapsedRealtime(),
                    md.getLong(MediaMetadata.METADATA_KEY_DURATION));
            progress.setVisibility(pm1000 < 0 ? View.GONE : View.VISIBLE);
            progress.setProgress(Math.max(pm1000, 0));
        }
        box.setVisibility(View.VISIBLE);
    }

    /** Progress in thousandths, or -1 with no known duration (live streams). */
    static int permille(long position, long updatedAt, float speed, boolean playing, long now, long duration) {
        if (duration <= 0 || position < 0) return -1;
        long pos = playing ? position + (long) ((now - updatedAt) * speed) : position;
        return (int) Math.max(0, Math.min(1000, pos * 1000 / duration));
    }

    @Nullable
    private static String title(@Nullable MediaMetadata md) {
        return md == null ? null : first(md, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
    }

    @Nullable
    private static String first(MediaMetadata md, String... keys) {
        for (String k : keys) {
            String v = md.getString(k);
            if (v != null && !v.trim().isEmpty()) return v;
        }
        return null;
    }
}
