package app.lunarium;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URL;

import javax.net.ssl.HttpsURLConnection;

public final class UpdateChecker {
    public static final String REPO_URL = "https://github.com/VKunomas/Lunarium";
    public static final String RELEASES_URL = REPO_URL + "/releases/latest";
    public static final long WEEK_MS = 7L * 24L * 60L * 60L * 1000L;
    private static final String PREFS_NAME = "moon_updates";
    private static final String KEY_AUTO = "auto_check";
    private static final String KEY_LAST_MS = "last_check_ms";
    private static final String KEY_LATEST = "latest_version";

    public interface Callback {
        void onResult(String stateJson);
    }

    private final SharedPreferences prefs;
    private final String installedVersion;

    public UpdateChecker(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.installedVersion = readInstalledVersion(context);
    }

    private static String readInstalledVersion(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (info != null && info.versionName != null && !info.versionName.trim().isEmpty()) {
                return info.versionName.trim();
            }
        } catch (Exception ignored) {}
        return "1.0.0";
    }

    public boolean isAutoCheckEnabled() {
        return prefs.getBoolean(KEY_AUTO, false);
    }

    public void setAutoCheckEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply();
    }

    public String getInstalledVersion() {
        return installedVersion;
    }

    public String getConfigJson() {
        String latest = prefs.getString(KEY_LATEST, "");
        boolean available = !latest.isEmpty() && compareVersions(latest, installedVersion) > 0;
        String status = available ? "available" : (prefs.getLong(KEY_LAST_MS, 0L) > 0L ? "up_to_date" : "");
        return buildStateJson(status, latest, available);
    }

    public void checkAsync(boolean manual, Callback callback) {
        if (!manual && !isAutoCheckEnabled()) {
            if (callback != null) callback.onResult(getConfigJson());
            return;
        }
        long lastCheck = prefs.getLong(KEY_LAST_MS, 0L);
        String cachedLatest = prefs.getString(KEY_LATEST, "");
        if (!manual && System.currentTimeMillis() - lastCheck < WEEK_MS) {
            boolean cachedAvail = !cachedLatest.isEmpty() && compareVersions(cachedLatest, installedVersion) > 0;
            String cachedStatus = cachedAvail ? "available" : (lastCheck > 0L ? "up_to_date" : "");
            if (callback != null) callback.onResult(buildStateJson(cachedStatus, cachedLatest, cachedAvail));
            return;
        }

        Thread worker = new Thread(() -> {
            String status;
            String latest = cachedLatest;
            boolean available = false;
            HttpsURLConnection conn = null;
            try {
                URL url = new URL(RELEASES_URL);
                conn = (HttpsURLConnection) url.openConnection();
                conn.setRequestMethod("HEAD");
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "Lunarium/" + installedVersion);

                int code = conn.getResponseCode();
                String location = conn.getHeaderField("Location");
                String parsed = extractTagVersion(location);
                if (!parsed.isEmpty()) {
                    latest = parsed;
                    available = compareVersions(latest, installedVersion) > 0;
                    status = available ? "available" : "up_to_date";
                } else if (code >= 200 && code < 500) {
                    status = "up_to_date";
                } else {
                    status = "offline";
                }
                if (!"offline".equals(status)) {
                    prefs.edit()
                            .putLong(KEY_LAST_MS, System.currentTimeMillis())
                            .putString(KEY_LATEST, latest)
                            .apply();
                }
            } catch (IOException e) {
                status = "offline";
            } finally {
                if (conn != null) conn.disconnect();
            }
            if (callback != null) callback.onResult(buildStateJson(status, latest, available));
        }, "moon-update-check");
        worker.setDaemon(true);
        worker.start();
    }

    private String buildStateJson(String status, String latestVersion, boolean available) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("version", installedVersion);
            obj.put("autoCheck", isAutoCheckEnabled());
            obj.put("status", status == null ? "" : status);
            obj.put("latestVersion", latestVersion == null ? "" : latestVersion);
            obj.put("available", available);
        } catch (JSONException ignored) {}
        return obj.toString();
    }

    static String extractTagVersion(String location) {
        if (location == null || location.isEmpty()) return "";
        int idx = location.indexOf("/releases/tag/");
        if (idx < 0) return "";
        String tag = location.substring(idx + "/releases/tag/".length());
        int q = tag.indexOf('?');
        if (q >= 0) tag = tag.substring(0, q);
        int hash = tag.indexOf('#');
        if (hash >= 0) tag = tag.substring(0, hash);
        int slash = tag.indexOf('/');
        if (slash >= 0) tag = tag.substring(0, slash);
        tag = tag.trim();
        if (tag.startsWith("v") || tag.startsWith("V")) tag = tag.substring(1);
        return tag;
    }

    static int compareVersions(String a, String b) {
        String[] pa = (a == null ? "" : a).split("[^0-9]+");
        String[] pb = (b == null ? "" : b).split("[^0-9]+");
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int va = i < pa.length && !pa[i].isEmpty() ? parseIntSafe(pa[i]) : 0;
            int vb = i < pb.length && !pb[i].isEmpty() ? parseIntSafe(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    public static void openReleases(Activity activity) {
        openUrl(activity, RELEASES_URL);
    }

    public static void openRepo(Activity activity) {
        openUrl(activity, REPO_URL);
    }

    public static void openUrl(Activity activity, String url) {
        if (activity == null || url == null || url.isEmpty()) return;
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException ignored) {}
    }
}
