package com.example.dsulauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * DSU-only manager. Root commands are fixed and allow-listed:
 * no arbitrary shell, no writes to boot/system/vendor and no persistent DSU enable.
 */
public class MainActivity extends Activity {
    private static final int PICK_GSI = 10;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private EditText imagePath;
    private EditText systemSize;
    private EditText userdataMb;
    private TextView output;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        DynamicColors.applyToActivityIfAvailable(this);
        setContentView(buildUi());
        append("Готово. Для DSU-команд потребуется подтверждение root в Magisk.\n");
    }

    private View buildUi() {
        scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("POVA DSU Manager");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("TECNO POVA 5 • Android 14 • HiOS 14");
        subtitle.setTextSize(14);
        page.addView(subtitle);

        page.addView(deviceCard());

        LinearLayout imageCard = card("GSI-образ");
        imagePath = edit("/sdcard/Download/system.img", false);
        imagePath.setHint("Путь к .img / .img.gz / .img.xz");
        imageCard.addView(imagePath);
        imageCard.addView(actionButton("Выбрать файл", v -> pickImage(), false));

        systemSize = edit("", true);
        systemSize.setHint("Размер system в байтах (необязательно)");
        imageCard.addView(systemSize);

        userdataMb = edit("2048", true);
        userdataMb.setHint("Размер userdata, МБ (512–8192)");
        imageCard.addView(userdataMb);

        imageCard.addView(actionButton("Проверить образ и место", v -> validateImage(), false));
        imageCard.addView(actionButton("УСТАНОВИТЬ DSU", v -> installDsu(), true));
        page.addView(wrapCard(imageCard));

        LinearLayout controls = card("Управление DSU");
        controls.addView(actionButton("Статус DSU и свободное место", v ->
                runRoot("gsi_tool status; df -h /data"), false));
        controls.addView(actionButton("Включить на одну загрузку", v -> confirm(
                "Включить установленный DSU только на следующую загрузку?",
                () -> runRoot("gsi_tool enable -s")), true));
        controls.addView(actionButton("Выключить DSU", v -> confirm(
                "Отключить DSU? Основная HiOS не изменяется.",
                () -> runRoot("gsi_tool disable")), false));
        controls.addView(actionButton("Удалить данные DSU", v -> confirm(
                "Удалить установленный DSU-образ и его данные? Это действие относится только к DSU.",
                () -> runRoot("gsi_tool wipe")), false));
        controls.addView(actionButton("Лог DSU", v -> runRoot(
                "logcat -d | grep -iE 'DynamicSystem|dynsystem|gsid|snapuserd|image_manager' | tail -60"),
                false));
        page.addView(wrapCard(controls));

        LinearLayout safety = card("Безопасность");
        TextView safetyText = new TextView(this);
        safetyText.setText("Приложение не содержит произвольной root-команды, не включает DSU " +
                "постоянно и не выполняет запись в boot, system, vendor, vbmeta или слоты. " +
                "Перезагрузку выполняй вручную после системного уведомления DSU.");
        safetyText.setTextSize(13);
        safety.addView(safetyText);
        page.addView(wrapCard(safety));

        LinearLayout logCard = card("Журнал");
        output = new TextView(this);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextSize(12);
        output.setTextIsSelectable(true);
        logCard.addView(output);
        page.addView(wrapCard(logCard));

        return scroll;
    }

    private View deviceCard() {
        LinearLayout content = card("Профиль устройства");
        addLine(content, "Модель", "TECNO POVA 5 (TECNO-LH7n)");
        addLine(content, "Платформа", "MediaTek MT6789");
        addLine(content, "Android / SDK", "14 / 34");
        addLine(content, "Архитектура", "arm64-v8a");
        addLine(content, "Treble / Dynamic partitions", "Да / Да");
        addLine(content, "Активный слот", "_a");
        return wrapCard(content);
    }

    private LinearLayout card(String heading) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(14), dp(16), dp(16));
        TextView h = new TextView(this);
        h.setText(heading);
        h.setTextSize(18);
        h.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(h);
        return content;
    }

    private View wrapCard(View child) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(20));
        card.setCardElevation(dp(1));
        card.setUseCompatPadding(true);
        card.addView(child);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(10), 0, dp(4));
        card.setLayoutParams(lp);
        return card;
    }

    private void addLine(LinearLayout parent, String key, String value) {
        TextView line = new TextView(this);
        line.setText(key + ": " + value);
        line.setTextSize(14);
        line.setPadding(0, dp(3), 0, dp(3));
        parent.addView(line);
    }

    private EditText edit(String value, boolean numeric) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setText(value);
        if (numeric) field.setInputType(InputType.TYPE_CLASS_NUMBER);
        return field;
    }

    private MaterialButton actionButton(String text, View.OnClickListener listener, boolean primary) {
        MaterialButton button = new MaterialButton(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        if (!primary) button.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        button.setLayoutParams(lp);
        return button;
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_GSI);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_GSI || result != RESULT_OK || data == null || data.getData() == null) return;
        String path = documentUriToPath(data.getData());
        if (path == null) {
            append("Не удалось получить прямой путь к файлу. Скопируй GSI в /sdcard/Download и укажи путь вручную.\n");
            return;
        }
        imagePath.setText(path);
    }

    private String documentUriToPath(Uri uri) {
        try {
            String id = DocumentsContract.getDocumentId(uri);
            if (id.startsWith("raw:")) return id.substring(4);
            int separator = id.indexOf(':');
            if (separator < 0) return null;
            String volume = id.substring(0, separator);
            String relative = id.substring(separator + 1);
            if ("primary".equals(volume)) return "/storage/emulated/0/" + relative;
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void validateImage() {
        final String path = imagePath.getText().toString().trim();
        final String size = systemSize.getText().toString().trim();
        final long userdata;
        try {
            long mb = Long.parseLong(userdataMb.getText().toString().trim());
            if (mb < 512 || mb > 8192) throw new NumberFormatException();
            userdata = mb * 1024L * 1024L;
        } catch (Exception e) {
            append("Ошибка: userdata должна быть от 512 до 8192 МБ.\n");
            return;
        }
        if (!isAllowedImagePath(path)) {
            append("Ошибка: выбери локальный .img/.img.gz/.img.xz из общей памяти телефона.\n");
            return;
        }
        if (!size.isEmpty() && !size.matches("[0-9]{1,18}")) {
            append("Ошибка: размер system должен быть положительным числом в байтах.\n");
            return;
        }
        String command = "test -r " + quote(path) + " && " +
                "echo 'Файл доступен для чтения' && " +
                "stat -c 'Размер файла: %s байт' " + quote(path) + " && " +
                "df -h /data && " +
                "echo 'userdata DSU: " + userdata + " байт'";
        runRoot(command);
    }

    private void installDsu() {
        final String path = imagePath.getText().toString().trim();
        final String size = systemSize.getText().toString().trim();
        final long userdata;
        try {
            long mb = Long.parseLong(userdataMb.getText().toString().trim());
            if (mb < 512 || mb > 8192) throw new NumberFormatException();
            userdata = mb * 1024L * 1024L;
        } catch (Exception e) {
            append("Ошибка: userdata должна быть от 512 до 8192 МБ.\n");
            return;
        }
        if (!isAllowedImagePath(path)) {
            append("Ошибка: выбери локальный .img/.img.gz/.img.xz из общей памяти телефона.\n");
            return;
        }
        if (!size.isEmpty() && !size.matches("[0-9]{1,18}")) {
            append("Ошибка: размер system должен быть положительным числом в байтах.\n");
            return;
        }

        String systemBytes = size.isEmpty()
                ? "$(stat -c %s " + quote(path) + ")"
                : size;
        String command = "test -r " + quote(path) + " || exit 2; " +
                "am start-activity -n com.android.dynsystem/com.android.dynsystem.VerificationActivity " +
                "-a android.os.image.action.START_INSTALL " +
                "-d " + quote("file://" + path) + " " +
                "--el KEY_SYSTEM_SIZE " + systemBytes + " " +
                "--el KEY_USERDATA_SIZE " + userdata;
        confirm("Запустить штатный установщик DSU для выбранного GSI? " +
                "Команда передаст образ системному компоненту Android; разделы основной HiOS не прошиваются.",
                () -> runRoot(command));
    }

    private boolean isAllowedImagePath(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        boolean storagePath = path.startsWith("/sdcard/") ||
                path.startsWith("/storage/emulated/0/");
        boolean image = lower.endsWith(".img") || lower.endsWith(".img.gz") ||
                lower.endsWith(".img.xz");
        return storagePath && image && !path.contains("..");
    }

    private void confirm(String message, Runnable action) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton("Продолжить", (dialog, which) -> action.run())
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void runRoot(final String command) {
        append("$ " + command + "\n");
        executor.execute(() -> {
            String result;
            try {
                Process process = new ProcessBuilder("su", "-c", command)
                        .redirectErrorStream(true).start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder text = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) text.append(line).append('\n');
                int code = process.waitFor();
                result = text + "[exit " + code + "]\n";
            } catch (Exception error) {
                result = "Ошибка root-команды: " + error.getMessage() + "\n";
            }
            final String outputText = result;
            runOnUiThread(() -> append(outputText));
        });
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private void append(String text) {
        output.append(text);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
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
