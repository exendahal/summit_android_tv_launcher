package np.exendahal.summitlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.ImageView;

import java.time.LocalTime;

/**
 * Resolves theme mode, seed colour and wallpaper from settings and applies them (PRD 5.2, 6.7).
 * A base theme (dark/light neutrals) is set first, then the seed overlay and optional high-contrast overlay.
 */
public final class ThemeController {
    private ThemeController() {}

    /** Theme › Colour › Custom choices, in grid order; {@link #CUSTOM_SWATCH} holds each one's swatch. */
    public static final String[] CUSTOM = {"red", "orange", "yellow", "green", "teal", "blue", "indigo", "purple", "pink"};
    public static final int[] CUSTOM_SWATCH = {R.color.c_red, R.color.c_orange, R.color.c_yellow, R.color.c_green,
            R.color.c_teal, R.color.c_blue, R.color.c_indigo, R.color.c_purple, R.color.c_pink};

    private static final String[] SEEDS = {"mountain", "phewa", "night", "terai", "flags",
            "red", "orange", "yellow", "green", "teal", "blue", "indigo", "purple", "pink"};
    private static final int[][] OVERLAYS = {
            {R.style.ThemeOverlay_Himal_Mountain_Dark, R.style.ThemeOverlay_Himal_Mountain_Light},
            {R.style.ThemeOverlay_Himal_Phewa_Dark, R.style.ThemeOverlay_Himal_Phewa_Light},
            {R.style.ThemeOverlay_Himal_Night_Dark, R.style.ThemeOverlay_Himal_Night_Light},
            {R.style.ThemeOverlay_Himal_Terai_Dark, R.style.ThemeOverlay_Himal_Terai_Light},
            {R.style.ThemeOverlay_Himal_Flags_Dark, R.style.ThemeOverlay_Himal_Flags_Light},
            {R.style.ThemeOverlay_Himal_CRed_Dark, R.style.ThemeOverlay_Himal_CRed_Light},
            {R.style.ThemeOverlay_Himal_COrange_Dark, R.style.ThemeOverlay_Himal_COrange_Light},
            {R.style.ThemeOverlay_Himal_CYellow_Dark, R.style.ThemeOverlay_Himal_CYellow_Light},
            {R.style.ThemeOverlay_Himal_CGreen_Dark, R.style.ThemeOverlay_Himal_CGreen_Light},
            {R.style.ThemeOverlay_Himal_CTeal_Dark, R.style.ThemeOverlay_Himal_CTeal_Light},
            {R.style.ThemeOverlay_Himal_CBlue_Dark, R.style.ThemeOverlay_Himal_CBlue_Light},
            {R.style.ThemeOverlay_Himal_CIndigo_Dark, R.style.ThemeOverlay_Himal_CIndigo_Light},
            {R.style.ThemeOverlay_Himal_CPurple_Dark, R.style.ThemeOverlay_Himal_CPurple_Light},
            {R.style.ThemeOverlay_Himal_CPink_Dark, R.style.ThemeOverlay_Himal_CPink_Light},
    };

    /**
     * Picks the custom colour that best matches a picture: each vivid pixel votes for the swatch nearest in hue,
     * weighted by saturation × brightness, so greys and shadows don't count.
     *
     * @param pixels   ARGB pixels of a small copy of the picture
     * @param swatches ARGB swatch colours to choose from
     * @return index into {@code swatches}, or -1 if the picture is too grey to have a colour
     */
    static int closestSwatch(int[] pixels, int[] swatches) {
        float[] hues = new float[swatches.length];
        for (int i = 0; i < swatches.length; i++) hues[i] = hsv(swatches[i])[0];
        float[] votes = new float[swatches.length];
        for (int px : pixels) {
            float[] h = hsv(px);
            if (h[1] < 0.25f || h[2] < 0.2f) continue; // grey or near-black
            int best = 0;
            for (int i = 1; i < hues.length; i++) if (hueGap(h[0], hues[i]) < hueGap(h[0], hues[best])) best = i;
            votes[best] += h[1] * h[2];
        }
        int win = -1;
        float most = pixels.length * 0.02f; // need some real colour, not a few stray pixels
        for (int i = 0; i < votes.length; i++) if (votes[i] > most) { most = votes[i]; win = i; }
        return win;
    }

    private static float hueGap(float a, float b) {
        float d = Math.abs(a - b);
        return Math.min(d, 360 - d);
    }

    /** @return {hue 0..360, saturation 0..1, value 0..1} (android.graphics.Color is not available in unit tests). */
    private static float[] hsv(int argb) {
        float r = (argb >> 16 & 0xFF) / 255f, g = (argb >> 8 & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = d == 0 ? 0 : max == r ? 60 * (((g - b) / d) % 6) : max == g ? 60 * ((b - r) / d + 2) : 60 * ((r - g) / d + 4);
        return new float[]{h < 0 ? h + 360 : h, max == 0 ? 0 : d / max, max};
    }

    /** @return the custom colour id matching {@code picture}, or "" if it is too grey to have one. */
    static String seedFor(Context c, Bitmap picture) {
        int w = 32, h = 18;
        Bitmap small = Bitmap.createScaledBitmap(picture, w, h, true);
        int[] px = new int[w * h];
        small.getPixels(px, 0, w, 0, 0, w, h);
        if (small != picture) small.recycle();
        int[] swatches = new int[CUSTOM_SWATCH.length];
        for (int i = 0; i < swatches.length; i++) swatches[i] = c.getColor(CUSTOM_SWATCH[i]);
        int i = closestSwatch(px, swatches);
        return i < 0 ? "" : CUSTOM[i];
    }

    /** "Auto by time" = dark from 18:00 to 06:00 local time (PRD 9). */
    public static boolean isDark(Context c) {
        Prefs p = Prefs.get(c);
        if (p.is(Prefs.THEME_MODE, "dark")) return true;
        if (p.is(Prefs.THEME_MODE, "light")) return false;
        int h = LocalTime.now().getHour();
        return h >= c.getResources().getInteger(R.integer.dark_from_hour)
                || h < c.getResources().getInteger(R.integer.dark_until_hour);
    }

    /** @return the seed id for the current colour setting and wallpaper. */
    public static String seed(Prefs p) {
        if (p.is(Prefs.THEME_COLOUR, "coral")) return "phewa";
        if (p.is(Prefs.THEME_COLOUR, "green")) return "terai";
        if (p.is(Prefs.THEME_COLOUR, "custom")) return p.str(Prefs.THEME_CUSTOM);
        String wallpaper = p.str(Prefs.WALLPAPER);
        if (wallpaper.equals("custom") || wallpaper.startsWith(OnlineWallpapers.PREFIX) || DailyWallpapers.is(wallpaper)) { // colour taken from the picture
            return p.str(Prefs.WALLPAPER_SEED).isEmpty() ? "mountain" : p.str(Prefs.WALLPAPER_SEED);
        }
        switch (wallpaper) {
            case "phewa": case "night": case "terai": case "flags": return wallpaper;
            default: return "mountain";
        }
    }

    /** Applies base theme + seed + contrast overlays to an Activity or other themed context. */
    public static void apply(ContextThemeWrapper w) {
        Prefs p = Prefs.get(w);
        boolean dark = isDark(w);
        w.setTheme(dark ? R.style.Theme_Himal_Dark : R.style.Theme_Himal_Light);
        int seed = java.util.Arrays.asList(SEEDS).indexOf(seed(p));
        w.getTheme().applyStyle(OVERLAYS[Math.max(seed, 0)][dark ? 0 : 1], true);
        if (p.is(Prefs.CONTRAST, "high")) {
            w.getTheme().applyStyle(dark ? R.style.ThemeOverlay_Himal_Contrast_Dark : R.style.ThemeOverlay_Himal_Contrast_Light, true);
        }
    }

    /** Built-in wallpaper ids, in the order of {@code R.array.e_wallpaper}. */
    public static final String[] WALLPAPERS = {"mountains", "ridge", "plain", "phewa", "night", "terai", "flags"};

    /**
     * @return the 1920x1080 picture for a wallpaper id, or 0 for Plain. Terai and Flags are daytime scenes used in both
     * modes; the others have a dark and a light version.
     */
    public static int wallpaperRes(Context c, String id) {
        boolean dark = isDark(c);
        switch (id) {
            case "ridge": return dark ? R.drawable.wp_ridge : R.drawable.wp_ridge_light;
            case "phewa": return dark ? R.drawable.wp_phewa : R.drawable.wp_phewa_light;
            case "night": return dark ? R.drawable.wp_night : R.drawable.wp_night_light;
            case "terai": return R.drawable.wp_terai;
            case "flags": return R.drawable.wp_flags;
            case "plain": return 0;
            default: return dark ? R.drawable.wp_mountains : R.drawable.wp_mountains_light;
        }
    }

    /** @return a quarter-size copy of a built-in picture for grids; full-size ones would take 8 MB each. Call off the main thread. */
    static Bitmap wallpaperThumb(Context c, int res) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inSampleSize = 4;
        return android.graphics.BitmapFactory.decodeResource(c.getResources(), res, o);
    }

    /**
     * How much of the legibility wash (hTint: 46% dark, 58% light) a built-in picture gets. Other pictures get all of
     * it; these are known, so they get only what the text needs: the dark versions and the snowy light Mountains none.
     */
    static float builtInWash(String id, boolean dark) {
        switch (id) {
            case "plain": case "mountains": return 0f;
            case "terai": case "flags": return dark ? 1f : 0.75f;
            case "night": return dark ? 0f : 0.9f; // dark ground behind the Favourites label
            default: return dark ? 0f : 0.75f;
        }
    }

    /** Binds Home's wallpaper, tint and dim views. Any argument may be null. */
    public static void bindWallpaper(Context c, ImageView wallpaper, View tint, View dim) {
        bindWallpaper(c, Prefs.WALLPAPER, wallpaper, tint, dim);
    }

    /** Binds the screensaver's wallpaper and its credit (for daily pictures): its own choice, or Home's when set to "same". */
    public static void bindScreensaverWallpaper(Context c, ImageView wallpaper, android.widget.TextView credit) {
        String key = Prefs.get(c).is(Prefs.AMBIENT_WALLPAPER, "same") ? Prefs.WALLPAPER : Prefs.AMBIENT_WALLPAPER;
        bindWallpaper(c, key, wallpaper, null, null);
        DailyWallpapers.bindCredit(credit, Prefs.get(c).str(key));
    }

    private static void bindWallpaper(Context c, String key, ImageView wallpaper, View tint, View dim) {
        Prefs p = Prefs.get(c);
        String id = p.str(key);
        Bitmap picture = "custom".equals(id) ? CustomWallpaper.bitmap(c, key)
                : id.startsWith(OnlineWallpapers.PREFIX) ? OnlineWallpapers.bitmap(c, id.substring(OnlineWallpapers.PREFIX.length()))
                : DailyWallpapers.is(id) ? DailyWallpapers.bitmap(c, id.substring(DailyWallpapers.PREFIX.length()))
                : null;
        if (wallpaper != null) {
            if (picture != null) wallpaper.setImageBitmap(picture); else wallpaper.setImageResource(wallpaperRes(c, id));
        }
        if (tint != null) {
            float wash = picture != null ? 1f : builtInWash(id, isDark(c));
            tint.setVisibility(wash > 0 ? View.VISIBLE : View.GONE);
            tint.setAlpha(wash);
        }
        if (dim != null) {
            int d = p.integer(Prefs.WALLPAPER_DIM);
            dim.setAlpha(d == 60 ? Ui.fraction(c, R.dimen.dim_60) : d == 30 ? Ui.fraction(c, R.dimen.dim_30) : 0f);
        }
    }
}
