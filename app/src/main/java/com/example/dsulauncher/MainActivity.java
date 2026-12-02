package com.example.dsulauncher;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(9, 14, 27);
    private final int panel = Color.rgb(19, 28, 48);
    private final int panel2 = Color.rgb(24, 38, 67);
    private final int blue = Color.rgb(74, 145, 255);
    private final int muted = Color.rgb(163, 179, 207);
    private LinearLayout root;
    private LinearLayout content;
    private String current = "home";
    private TextView rootStatus;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        DynamicColors.applyToActivityIfAvailable(this);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildShell();
        showPage("home");
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(20));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(bottomNav(), new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private void showPage(String page) {
        current = page;
        content.removeAllViews();
        if (root != null && root.getChildCount() > 1) {
            root.removeViewAt(1);
            root.addView(bottomNav(), new LinearLayout.LayoutParams(-1, -2));
        }
        if ("home".equals(page)) homePage();
        else if ("downloads".equals(page)) downloadsPage();
        else if ("profile".equals(page)) profilePage();
        else settingsPage();
    }

    private void homePage() {
        TextView brand = label("DSU MANAGER", 12, true, blue);
        content.addView(brand);
        TextView title = label("Управление GSI", 30, true, Color.WHITE);
        title.setPadding(0, dp(7), 0, dp(4));
        content.addView(title);
        content.addView(label("Инструменты для Android GSI", 14, false, muted));
        content.addView(actionButton("Открыть системный DSU Loader", true, v -> openSystemDsuLoader()));
        content.addView(space(18));

        LinearLayout hero = panelCard(true);
        hero.addView(label("TECNO POVA 5  /  MT6789", 12, true, Color.rgb(150, 195, 255)));
        TextView heroTitle = label("Управление GSI", 23, true, Color.WHITE);
        heroTitle.setPadding(0, dp(7), 0, dp(4));
        hero.addView(heroTitle);
        hero.addView(label("Каталог Android-образов, информация об устройстве и проверка готовности функций.", 14, false, Color.rgb(202, 216, 240)));
        hero.addView(actionButton("Открыть библиотеку", true, v -> openGsi()));
        content.addView(hero);

        section("БЫСТРЫЙ ДОСТУП");
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(tile("▦", "Библиотека GSI", "Android 13–17", () -> openGsi()), new LinearLayout.LayoutParams(0, -2, 1));
        row1.addView(spaceWidth(10));
        row1.addView(tile("⌁", "Загрузки", "Образы и файлы", () -> showPage("downloads")), new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(row1);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(tile("◇", "Linux VM", "Модуль в разработке", () -> showPage("settings")), new LinearLayout.LayoutParams(0, -2, 1));
        row2.addView(spaceWidth(10));
        row2.addView(tile("⚙", "Настройки", "Параметры приложения", () -> showPage("settings")), new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(row2);

        section("СОСТОЯНИЕ УСТРОЙСТВА");
        LinearLayout device = panelCard(false);
        infoLine(device, "Модель", "TECNO-LH7n / POVA 5");
        infoLine(device, "Платформа", "MediaTek Helio G99");
        infoLine(device, "Android", "14 • HiOS 14");
        infoLine(device, "Архитектура", "arm64-v8a");
        infoLine(device, "Treble / Dynamic partitions", "Поддерживаются");
        content.addView(device);

        section("ПРОВЕРКА ФУНКЦИЙ");
        LinearLayout checks = panelCard(false);
        statusLine(checks, "Каталог GSI и страницы проектов", "ДОСТУПНО", true);
        statusLine(checks, "Загрузка релизов GitHub", "ДОСТУПНО", true);
        statusLine(checks, "Профиль устройства", "ИНФОРМАЦИЯ", true);
        statusLine(checks, "Root в текущей системе", "ПРОВЕРКА…", false);
        statusLine(checks, "Linux VM с собственным ядром", "В РАЗРАБОТКЕ", false);
        statusLine(checks, "Встроенная установка Incy VPN", "НЕ ПОДКЛЮЧЕНО", false);
        TextView note = label("Важно: пункты «не подключено» и «в разработке» пока не являются рабочими функциями. Наличие пункта в меню не означает, что он разблокирован.", 12, false, muted);
        note.setPadding(0, dp(10), 0, 0);
        checks.addView(note);
        content.addView(checks);
        content.addView(label("DSU Manager • 1.5.0", 11, false, muted));
        checkRootAccess();
    }

    private void downloadsPage() {
        pageHeader("Загрузки", "Открывай каталог GSI, чтобы выбрать проект и перейти к доступным релизам.");
        LinearLayout c = panelCard(false);
        c.addView(label("Каталог образов", 19, true, Color.WHITE));
        c.addView(label("Сборки Android 13–17. Наличие конкретного ARM64-образа зависит от релизов проекта.", 13, false, muted));
        c.addView(actionButton("Перейти к каталогу GSI", true, v -> openGsi()));
        content.addView(c);
        LinearLayout d = panelCard(false);
        d.addView(label("Где искать файлы", 17, true, Color.WHITE));
        d.addView(label("После загрузки через Android DownloadManager файлы обычно находятся в системной папке «Загрузки». Проверяй имя и размер образа перед использованием.", 13, false, muted));
        content.addView(d);
    }

    private void profilePage() {
        pageHeader("Профиль устройства", "Сведения о конфигурации, для которой подготовлен интерфейс приложения.");
        LinearLayout c = panelCard(false);
        infoLine(c, "Устройство", "TECNO POVA 5");
        infoLine(c, "Код модели", "TECNO-LH7n");
        infoLine(c, "Чипсет", "MT6789 / Helio G99");
        infoLine(c, "Система", "Android 14 / HiOS 14");
        infoLine(c, "ABI", "arm64-v8a");
        infoLine(c, "Dynamic partitions", "Да");
        infoLine(c, "DSU", "Поддержка предусмотрена системой");
        content.addView(c);
        LinearLayout n = panelCard(false);
        n.addView(label("Совместимость GSI", 17, true, Color.WHITE));
        n.addView(label("Даже если образ доступен в каталоге, его совместимость с конкретными модемом, Wi‑Fi, камерой и датчиками не гарантируется. Начинай только с образов, рассчитанных на ARM64 и Treble.", 13, false, muted));
        content.addView(n);
    }

    private void settingsPage() {
        pageHeader("Настройки", "Здесь собраны текущие ограничения и проверки перед использованием.");
        LinearLayout c = panelCard(false);
        c.addView(label("Доступ к Root", 18, true, Color.WHITE));
        c.addView(label("Приложение пока не управляет Root в гостевой GSI. Сам переключатель не выдаёт Root: нужен совместимый root-менеджер, установленный и настроенный отдельно.", 13, false, muted));
        c.addView(label("Статус: не подключено", 12, true, Color.rgb(255, 190, 105)));
        content.addView(c);
        LinearLayout vm = panelCard(false);
        vm.addView(label("Linux Virtual Machine", 18, true, Color.WHITE));
        vm.addView(label("Полноценная VM с отдельным ядром ещё не реализована. Для аппаратного ускорения потребуется отдельно подтвердить поддержку KVM на устройстве.", 13, false, muted));
        vm.addView(label("Статус: в разработке", 12, true, Color.rgb(255, 190, 105)));
        content.addView(vm);
        LinearLayout vpn = panelCard(false);
        vpn.addView(label("Incy VPN", 18, true, Color.WHITE));
        vpn.addView(label("Приложение VPN не встроено в GSI. Его следует устанавливать отдельно из официального источника внутри запущенной системы.", 13, false, muted));
        content.addView(vpn);
        LinearLayout about = panelCard(false);
        about.addView(label("О приложении", 17, true, Color.WHITE));
        infoLine(about, "Версия", "1.5.0");
        infoLine(about, "Пакет", "com.example.dsulauncher");
        infoLine(about, "Канал", "pova-dsu-manager-redesign");
        content.addView(about);
    }

    private void pageHeader(String title, String subtitle) {
        content.addView(label("DSU MANAGER", 12, true, blue));
        TextView t = label(title, 28, true, Color.WHITE);
        t.setPadding(0, dp(7), 0, dp(5));
        content.addView(t);
        content.addView(label(subtitle, 14, false, muted));
        content.addView(space(16));
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(10), dp(8), dp(10), dp(8));
        nav.setClipToPadding(false);
        nav.setBackgroundColor(Color.rgb(14, 22, 39));
        nav.addView(navItem("⌂", "Главная", "home"), new LinearLayout.LayoutParams(0, dp(58), 1));
        nav.addView(navItem("↓", "Загрузки", "downloads"), new LinearLayout.LayoutParams(0, dp(58), 1));
        nav.addView(navItem("◉", "Профиль", "profile"), new LinearLayout.LayoutParams(0, dp(58), 1));
        nav.addView(navItem("⚙", "Настройки", "settings"), new LinearLayout.LayoutParams(0, dp(58), 1));
        return nav;
    }

    private View navItem(String glyph, String name, String page) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        TextView g = label(glyph, 21, true, current.equals(page) ? blue : muted);
        TextView t = label(name, 10, current.equals(page), current.equals(page) ? Color.WHITE : muted);
        item.addView(g); item.addView(t);
        item.setClickable(true);
        item.setFocusable(true);
        item.setMinimumWidth(0);
        item.setOnClickListener(v -> showPage(page));
        return item;
    }

    private View tile(String glyph, String title, String desc, Runnable click) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(15), dp(12), dp(14));
        body.addView(label(glyph, 25, true, blue));
        TextView t = label(title, 15, true, Color.WHITE);
        t.setPadding(0, dp(7), 0, dp(3));
        body.addView(t);
        body.addView(label(desc, 11, false, muted));
        MaterialCardView card = cardView(false);
        card.addView(body);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        card.setLayoutParams(p);
        card.setOnClickListener(v -> click.run());
        return card;
    }

    private LinearLayout panelCard(boolean gradient) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(17), dp(16), dp(17), dp(17));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(gradient ? panel2 : panel);
        shape.setCornerRadius(dp(21));
        shape.setStroke(dp(1), Color.rgb(43, 62, 96));
        body.setBackground(shape);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(7));
        body.setLayoutParams(p);
        return body;
    }

    private MaterialCardView cardView(boolean gradient) {
        MaterialCardView c = new MaterialCardView(this);
        c.setRadius(dp(21));
        c.setCardElevation(0);
        c.setStrokeWidth(dp(1));
        c.setStrokeColor(Color.rgb(43, 62, 96));
        c.setCardBackgroundColor(gradient ? panel2 : panel);
        return c;
    }

    private MaterialButton actionButton(String title, boolean primary, View.OnClickListener click) {
        MaterialButton b = new MaterialButton(this);
        b.setText(title); b.setAllCaps(false); b.setCornerRadius(dp(14));
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? Color.rgb(42, 111, 230) : Color.rgb(39, 57, 88)));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(13); b.setLayoutParams(p);
        return b;
    }

    private TextView label(String value, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void section(String value) {
        TextView t = label(value, 11, true, muted);
        t.setPadding(dp(3), dp(18), 0, dp(7));
        content.addView(t);
    }

    private void infoLine(LinearLayout parent, String key, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView k = label(key, 12, false, muted);
        TextView v = label(value, 12, true, Color.WHITE);
        v.setGravity(Gravity.RIGHT);
        row.addView(k, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        row.setPadding(0, dp(8), 0, dp(8));
        parent.addView(row);
    }

    private void statusLine(LinearLayout parent, String title, String status, boolean ready) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));
        row.addView(label(title, 13, true, Color.WHITE));
        TextView value = label(status, 10, true, ready ? Color.rgb(105, 213, 160) : Color.rgb(255, 190, 105));
        if ("Root в текущей системе".equals(title)) rootStatus = value;
        row.addView(value);
        parent.addView(row);
    }

    private View space(int height) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(height)));
        return v;
    }
    private View spaceWidth(int width) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(width), 1));
        return v;
    }
    private void checkRootAccess() {
        if (rootStatus == null) return;
        rootStatus.setText("ПРОВЕРКА…");
        new Thread(() -> {
            boolean granted = false;
            try {
                Process process = Runtime.getRuntime().exec(new String[]{"su", "-c", "id"});
                int result = process.waitFor();
                granted = result == 0;
            } catch (Exception ignored) {
                granted = false;
            }
            final boolean hasRoot = granted;
            runOnUiThread(() -> {
                if (rootStatus != null) {
                    rootStatus.setText(hasRoot ? "ROOT ДОСТУПЕН" : "ROOT НЕ ПРЕДОСТАВЛЕН");
                }
            });
        }).start();
    }

    private void openSystemDsuLoader() {
        Intent dsu = new Intent();
        dsu.setClassName("com.android.settings", "com.android.settings.development.DSULoader");
        try {
            startActivity(dsu);
        } catch (Exception first) {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
            } catch (Exception second) {
                android.widget.Toast.makeText(this, "Системный DSU Loader не найден. Проверь его наличие в настройках разработчика.", android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openGsi() {
        startActivity(new Intent(this, GsiRepositoryActivity.class));
    }
}