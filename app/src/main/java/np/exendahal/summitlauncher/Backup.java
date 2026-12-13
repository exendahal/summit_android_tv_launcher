package np.exendahal.summitlauncher;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Settings backup as a file in Download, so a reinstall (switching between the Play and GitHub builds wipes
 * Summit's data) can start from it instead of from setup. Android 9 and 10 only: later versions don't let a
 * reinstalled app read a file its earlier install wrote, and Android TVs have no file picker to choose it.
 * A picked wallpaper picture is not included; Summit falls back to a built-in wallpaper until one is picked again.
 */
final class Backup {
    private Backup() {}

    static final String NAME = "summit-backup.json";
    private static final int VERSION = 1;
    /**
     * What a backup holds: every setting, plus favourites and how far setup got. Caches kept in the same file
     * (weather, location) and this install's own state are left out.
     */
    private static final Set<String> KEEP = new HashSet<>(Prefs.settingKeys());
    static {
        KEEP.addAll(Arrays.asList(Prefs.FAVOURITES, Prefs.SETUP_COMPLETED, Prefs.USAGE_ASKED, Prefs.BANNER_DISMISSED,
                "calendar_kept_for_upgrade"));
    }

    static boolean supported() { return Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q; }

    /** "Download/summit-backup.json", for messages. */
    static String where() { return Environment.DIRECTORY_DOWNLOADS + "/" + NAME; }

    static String permission(boolean write) {
        return write ? Manifest.permission.WRITE_EXTERNAL_STORAGE : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    static boolean allowed(Context c, boolean write) {
        return c.checkSelfPermission(permission(write)) == PackageManager.PERMISSION_GRANTED;
    }

    private static File file() {
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), NAME);
    }

    /** Writes every setting, favourites included. Needs {@link #permission}(true). */
    static void save(Context c) throws IOException, JSONException {
        File f = file();
        //noinspection ResultOfMethodCallIgnored
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), encode(Prefs.get(c).raw().getAll()).getBytes(StandardCharsets.UTF_8));
    }

    /** Applies the backup over the current settings. Needs {@link #permission}(false). @return false without one. */
    static boolean restore(Context c) throws IOException, JSONException {
        File f = file();
        if (!f.isFile()) return false;
        Map<String, Object> values = decode(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
        SharedPreferences.Editor e = Prefs.get(c).raw().edit();
        for (Map.Entry<String, Object> v : values.entrySet()) {
            if (v.getValue() instanceof Boolean) e.putBoolean(v.getKey(), (Boolean) v.getValue());
            else e.putString(v.getKey(), (String) v.getValue());
        }
        e.putString(Prefs.SETUP_COMPLETED, "true"); // a backup taken mid-setup still skips it
        return e.commit(); // before the recreate that applies language and theme
    }

    static String encode(Map<String, ?> all) throws JSONException {
        JSONObject settings = new JSONObject();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            Object v = e.getValue();
            if (KEEP.contains(e.getKey()) && (v instanceof String || v instanceof Boolean)) settings.put(e.getKey(), v);
        }
        return new JSONObject().put("version", VERSION).put("settings", settings).toString(2);
    }

    /** @return the settings in a backup; keys it doesn't hold and values of other types are ignored. */
    static Map<String, Object> decode(String json) throws JSONException {
        JSONObject settings = new JSONObject(json).getJSONObject("settings");
        Map<String, Object> out = new LinkedHashMap<>();
        for (Iterator<String> it = settings.keys(); it.hasNext(); ) {
            String k = it.next();
            Object v = settings.get(k);
            if (KEEP.contains(k) && (v instanceof String || v instanceof Boolean)) out.put(k, v);
        }
        return out;
    }
}
