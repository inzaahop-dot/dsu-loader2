package com.example.dsulauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Versioned GSI pages backed by one curated GitHub release source. */
public class GsiRepositoryActivity extends Activity {
    private static final String REPOSITORY = "TrebleDroid/treble_experimentations";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private TextView status;
    private int selectedVersion = 17;
    private JSONArray cachedReleases = new JSONArray();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(buildUi());
        loadReleases();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(26));
        scroll.addView(page);

        page.addView(label("БИБЛИОТЕКА ОБРАЗОВ", 12, true));
        page.addView(label("GSI Library", 29, true));
        page.addView(label("Выбери страницу Android, затем открой доступные сборки и скачай оригинальный файл.", 14, false));
        page.addView(space(12));

        LinearLayout versions = card();
        versions.addView(label("Версия Android", 17, true));
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        for (int v=13; v<=15; v++) row1.addView(versionButton(v), new LinearLayout.LayoutParams(0, -2, 1));
        versions.addView(row1);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        for (int v=16; v<=17; v++) row2.addView(versionButton(v), new LinearLayout.LayoutParams(0, -2, 1));
        versions.addView(row2);
        page.addView(wrap(versions));

        LinearLayout about = card();
        about.addView(label("Единый источник релизов", 17, true));
        about.addView(label("TrebleDroid AOSP GSI • ARM64 • Android 13–17. Список релизов загружается из одного GitHub-репозитория. Доступность конкретной версии зависит от опубликованных релизов и файлов.", 13, false));
        about.addView(button("Открыть источник GitHub", false, v -> openUrl("https://github.com/" + REPOSITORY + "/releases")));
        page.addView(wrap(about));

        status = label("Подключение к GitHub…", 13, false);
        status.setPadding(dp(4), dp(12), dp(4), dp(6));
        page.addView(status);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        page.addView(content);
        return scroll;
    }

    private MaterialButton versionButton(int version) {
        MaterialButton b = button("Android " + version, version == selectedVersion, v -> {
            selectedVersion = version;
            loadReleases();
        });
        b.setTextSize(12);
        return b;
    }

    private void loadReleases() {
        status.setText("Загружаю страницу Android " + selectedVersion + "…");
        content.removeAllViews();
        executor.execute(() -> {
            HttpURLConnection c = null;
            try {
                URL url = new URL("https://api.github.com/repos/" + REPOSITORY + "/releases?per_page=30");
                c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(25000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "POVA-DSU-Manager");
                int code = c.getResponseCode();
                if (code != 200) throw new IllegalStateException("GitHub API HTTP " + code);
                StringBuilder body = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                    String line; while ((line = r.readLine()) != null) body.append(line);
                }
                JSONArray result = new JSONArray(body.toString());
                runOnUiThread(() -> { cachedReleases = result; renderPage(); });
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Ошибка соединения" : e.getMessage();
                runOnUiThread(() -> status.setText("Не удалось загрузить каталог: " + message));
            } finally { if (c != null) c.disconnect(); }
        });
    }

    private void renderPage() {
        content.removeAllViews();
        int count = 0;
        for (int i=0; i<cachedReleases.length(); i++) {
            JSONObject release = cachedReleases.optJSONObject(i);
            if (release == null) continue;
            String title = release.optString("name", release.optString("tag_name", ""));
            String haystack = (title + " " + release.optString("tag_name", "")).toLowerCase(Locale.ROOT);
            if (!containsAndroidVersion(haystack, selectedVersion)) continue;
            JSONArray assets = release.optJSONArray("assets");
            if (assets == null) continue;
            LinearLayout c = card();
            c.addView(label(title.isEmpty() ? "TrebleDroid AOSP" : title, 17, true));
            String date = release.optString("published_at", "");
            c.addView(label("Android " + selectedVersion + " • " +
                    (date.length() >= 10 ? date.substring(0,10) : "дата не указана") +
                    (release.optBoolean("prerelease") ? " • предварительная сборка" : ""), 12, false));
            int files = 0;
            for (int j=0; j<assets.length(); j++) {
                JSONObject asset = assets.optJSONObject(j);
                if (asset == null) continue;
                String name = asset.optString("name", "");
                String low = name.toLowerCase(Locale.ROOT);
                boolean image = low.endsWith(".img") || low.endsWith(".img.xz") || low.endsWith(".img.gz");
                boolean arm = low.contains("arm64") || low.contains("a64");
                if (!image || !arm) continue;
                String url = asset.optString("browser_download_url", "");
                if (!url.startsWith("https://github.com/")) continue;
                long bytes = asset.optLong("size", 0);
                String digest = asset.optString("digest", "");
                TextView meta = label(name + "\n" + formatSize(bytes) +
                        (digest.isEmpty() || "null".equals(digest) ? " • SHA-256 не опубликован" : " • " + digest), 12, false);
                meta.setPadding(0, dp(8), 0, dp(3));
                c.addView(meta);
                c.addView(button("Скачать образ", true, v -> confirmDownload(name, url, bytes, digest)));
                files++;
            }
            if (files > 0) { content.addView(wrap(c)); count++; }
        }
        if (count == 0) {
            status.setText("На странице Android " + selectedVersion + " не найден релиз с ARM64-образом в доступных 30 релизах.");
            LinearLayout empty = card();
            empty.addView(label("Пока нет подходящего файла", 17, true));
            empty.addView(label("Это не означает, что GSI этой версии не существует. Проверь каталог автора в браузере.", 13, false));
            empty.addView(button("Открыть релизы TrebleDroid", false, v -> openUrl("https://github.com/" + REPOSITORY + "/releases")));
            content.addView(wrap(empty));
        } else status.setText("Найдено релизов: " + count + " • Android " + selectedVersion);
    }

    private boolean containsAndroidVersion(String s, int v) {
        String[] patterns = {"android-" + v, "android " + v, "a" + v, "v" + v + ".", "r" + v};
        for (String p : patterns) if (s.contains(p)) return true;
        return s.matches(".*(^|[^0-9])" + v + "([^0-9]|$).*");
    }

    private void confirmDownload(String name, String url, long bytes, String digest) {
        String message = "Файл: " + name + "\nРазмер: " + formatSize(bytes) +
                "\nИсточник: " + REPOSITORY +
                "\n\nФайл будет сохранён в Download. Каталог не подтверждает совместимость с TECNO POVA 5.";
        if (!digest.isEmpty() && !"null".equals(digest)) message += "\n\nSHA-256 от GitHub: " + digest;
        new AlertDialog.Builder(this).setTitle("Загрузка GSI").setMessage(message)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Скачать", (d,w) -> enqueue(name,url)).show();
    }

    private void enqueue(String name, String url) {
        try {
            DownloadManager dm = (DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle(name); req.setDescription("POVA DSU Manager • GitHub GSI");
            req.setMimeType("application/octet-stream");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            req.setAllowedOverMetered(true); req.setAllowedOverRoaming(false);
            long id = dm.enqueue(req);
            Toast.makeText(this, "Загрузка добавлена • ID " + id, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка загрузки: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show(); }
    }
    private String formatSize(long b) {
        return b <= 0 ? "Размер неизвестен" : new DecimalFormat("#,##0.0").format(b / 1048576d) + " МБ";
    }
    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(15), dp(13), dp(15), dp(15)); return l;
    }
    private View wrap(View child) {
        MaterialCardView c = new MaterialCardView(this); c.setRadius(dp(19));
        c.setCardElevation(dp(1)); c.setUseCompatPadding(true); c.addView(child);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(6),0,dp(7)); c.setLayoutParams(p); return c;
    }
    private MaterialButton button(String value, boolean primary, View.OnClickListener listener) {
        MaterialButton b = new MaterialButton(this); b.setText(value); b.setAllCaps(false); b.setOnClickListener(listener);
        if (!primary) b.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin = dp(6); b.setLayoutParams(p); return b;
    }
    private TextView label(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD); return t;
    }
    private View space(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h))); return v; }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    @Override protected void onDestroy() { executor.shutdown(); super.onDestroy(); }
}