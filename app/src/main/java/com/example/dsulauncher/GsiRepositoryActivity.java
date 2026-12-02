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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Public GitHub Releases browser and safe DownloadManager integration. */
public class GsiRepositoryActivity extends Activity {
    private static final String FOUR_PDA_TOPIC =
            "https://4pda.to/forum/index.php?showtopic=1071413";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout releasesContainer;
    private TextView status;
    private EditText repositoryInput;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(buildUi());
        loadReleases("TrebleDroid/treble_experimentations");
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(22), dp(18), dp(24));
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("GSI Repository");
        title.setTextSize(27);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Загрузка образов из публичных GitHub Releases");
        subtitle.setTextSize(14);
        page.addView(subtitle);

        LinearLayout sourceCard = card("Источник GitHub");
        repositoryInput = new EditText(this);
        repositoryInput.setSingleLine(true);
        repositoryInput.setText("TrebleDroid/treble_experimentations");
        repositoryInput.setHint("owner/repository");
        sourceCard.addView(repositoryInput);

        sourceCard.addView(button("Загрузить релизы", v ->
                loadReleases(repositoryInput.getText().toString().trim()), true));
        sourceCard.addView(button("TrebleDroid GSI", v -> {
            repositoryInput.setText("TrebleDroid/treble_experimentations");
            loadReleases("TrebleDroid/treble_experimentations");
        }, false));
        sourceCard.addView(button("Infinity X GSI", v -> {
            repositoryInput.setText("0xra0/ProjectInfinity-X-GSI");
            loadReleases("0xra0/ProjectInfinity-X-GSI");
        }, false));
        sourceCard.addView(button("Открыть тему DSU на 4PDA", v -> openFourPda(), false));
        page.addView(wrap(sourceCard));

        LinearLayout infoCard = card("Перед загрузкой");
        TextView info = new TextView(this);
        info.setText("Показываются только ARM64-образы .img, .img.xz и .img.gz из раздела Releases. " +
                "Наличие ARM64 и A/B в имени файла само по себе не подтверждает совместимость с TECNO POVA 5. " +
                "Проверь Android-версию, тип разметки, требования автора и свободное место. " +
                "Файл сохраняется в папку Download. Установка автоматически не запускается.");
        info.setTextSize(13);
        infoCard.addView(info);
        page.addView(wrap(infoCard));

        status = new TextView(this);
        status.setText("Загружаю список релизов…");
        status.setTextSize(14);
        status.setPadding(dp(4), dp(12), dp(4), dp(8));
        page.addView(status);

        releasesContainer = new LinearLayout(this);
        releasesContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(releasesContainer);
        return scroll;
    }

    private void loadReleases(String repository) {
        if (repository == null || !repository.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) {
            status.setText("Неверный формат. Укажи GitHub owner/repository.");
            return;
        }
        repositoryInput.setText(repository);
        status.setText("Получаю релизы " + repository + "…");
        releasesContainer.removeAllViews();

        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.github.com/repos/" + repository + "/releases?per_page=10");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(25000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "POVA-DSU-Manager");
                int response = connection.getResponseCode();
                if (response != 200) {
                    throw new IllegalStateException("GitHub API ответил HTTP " + response);
                }
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                JSONArray releases = new JSONArray(body.toString());
                runOnUiThread(() -> renderReleases(repository, releases));
            } catch (Exception error) {
                String message = error.getMessage() == null ? "Не удалось получить релизы" : error.getMessage();
                runOnUiThread(() -> status.setText("Ошибка: " + message));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void renderReleases(String repository, JSONArray releases) {
        releasesContainer.removeAllViews();
        int shown = 0;
        for (int i = 0; i < releases.length(); i++) {
            JSONObject release = releases.optJSONObject(i);
            if (release == null) continue;
            JSONArray assets = release.optJSONArray("assets");
            if (assets == null) continue;

            LinearLayout releaseCard = card(
                    release.optString("name", release.optString("tag_name", "GSI release")));
            String published = release.optString("published_at", "");
            TextView meta = new TextView(this);
            meta.setText((release.optBoolean("prerelease") ? "Предварительный релиз • " : "Релиз • ") +
                    (published.length() >= 10 ? published.substring(0, 10) : published));
            meta.setTextSize(12);
            releaseCard.addView(meta);

            int assetCount = 0;
            for (int j = 0; j < assets.length(); j++) {
                JSONObject asset = assets.optJSONObject(j);
                if (asset == null) continue;
                String name = asset.optString("name", "");
                String lower = name.toLowerCase(Locale.ROOT);
                boolean image = lower.endsWith(".img") || lower.endsWith(".img.xz") ||
                        lower.endsWith(".img.gz");
                boolean arm64 = lower.contains("arm64");
                if (!image || !arm64) continue;

                long size = asset.optLong("size", 0);
                String digest = asset.optString("digest", "");
                String downloadUrl = asset.optString("browser_download_url", "");
                if (!downloadUrl.startsWith("https://github.com/")) continue;

                String description = formatSize(size);
                if (!digest.isEmpty() && !"null".equals(digest)) {
                    description += "\n" + digest;
                } else {
                    description += "\nSHA-256 не опубликован";
                }
                TextView assetInfo = new TextView(this);
                assetInfo.setText(name + "\n" + description);
                assetInfo.setTextSize(12);
                assetInfo.setPadding(0, dp(8), 0, dp(2));
                releaseCard.addView(assetInfo);

                final String assetName = name;
                final String assetDigest = digest;
                final String assetUrl = downloadUrl;
                final long assetSize = size;
                releaseCard.addView(button("Скачать " + name, v ->
                        confirmDownload(repository, assetName, assetUrl, assetSize, assetDigest), true));
                assetCount++;
            }

            if (assetCount > 0) {
                releasesContainer.addView(wrap(releaseCard));
                shown++;
            }
        }

        if (shown == 0) {
            status.setText("В релизах " + repository +
                    " не найдено ARM64 .img/.img.xz/.img.gz. Можно открыть репозиторий в браузере.");
            releasesContainer.addView(button("Открыть репозиторий GitHub", v ->
                    openUrl("https://github.com/" + repository + "/releases"), false));
        } else {
            status.setText("Найдено релизов с ARM64-образами: " + shown +
                    ". Список получен из GitHub API.");
        }
    }

    private void confirmDownload(String repository, String name, String url, long size, String digest) {
        String message = "Файл: " + name + "\nРазмер: " + formatSize(size) +
                "\nИсточник: " + repository +
                "\n\nСкачивание сохранит файл в Download. Это не означает, что GSI совместим с телефоном.";
        if (digest != null && !digest.isEmpty() && !"null".equals(digest)) {
            message += "\n\nКонтрольная сумма от GitHub:\n" + digest;
        }
        new AlertDialog.Builder(this)
                .setTitle("Скачать GSI?")
                .setMessage(message)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Скачать", (dialog, which) -> enqueueDownload(repository, name, url))
                .show();
    }

    private void enqueueDownload(String repository, String name, String url) {
        try {
            if (!url.startsWith("https://github.com/")) {
                Toast.makeText(this, "Разрешены только прямые ссылки GitHub Releases", Toast.LENGTH_LONG).show();
                return;
            }
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle(name);
            request.setDescription("GitHub GSI • " + repository);
            request.setMimeType("application/octet-stream");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            request.setAllowedOverMetered(false);
            request.setAllowedOverRoaming(false);
            long id = manager.enqueue(request);
            Toast.makeText(this, "Загрузка добавлена. ID: " + id, Toast.LENGTH_LONG).show();
        } catch (Exception error) {
            Toast.makeText(this, "Не удалось начать загрузку: " + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openFourPda() {
        openUrl(FOUR_PDA_TOPIC);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception error) {
            Toast.makeText(this, "Не найдено приложение для открытия ссылки", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "Размер неизвестен";
        return new DecimalFormat("#,##0.0").format(bytes / (1024d * 1024d)) + " МБ";
    }

    private LinearLayout card(String heading) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(15), dp(13), dp(15), dp(15));
        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextSize(17);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        content.addView(title);
        return content;
    }

    private View wrap(View child) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(18));
        card.setCardElevation(dp(1));
        card.setUseCompatPadding(true);
        card.addView(child);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(7), 0, dp(7));
        card.setLayoutParams(lp);
        return card;
    }

    private MaterialButton button(String text, View.OnClickListener listener, boolean primary) {
        MaterialButton button = new MaterialButton(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        if (!primary) button.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(5);
        button.setLayoutParams(lp);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
