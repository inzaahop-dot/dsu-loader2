package com.example.dsulauncher;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;

public class MainActivity extends Activity {
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        DynamicColors.applyToActivityIfAvailable(this);
        setContentView(buildPage());
    }

    private View buildPage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(page);

        TextView eyebrow = text("TECNO POVA 5 • MT6789", 12, false);
        page.addView(eyebrow);
        TextView title = text("POVA DSU Manager", 29, true);
        title.setPadding(0, dp(5), 0, dp(3));
        page.addView(title);
        TextView sub = text("GSI library, DSU tools and Linux VM workspace", 14, false);
        page.addView(sub);

        page.addView(space(18));
        LinearLayout hero = card();
        TextView heroTitle = text("Вторичная Android-система", 19, true);
        hero.addView(heroTitle);
        TextView heroBody = text("Подбирай GSI по версии Android, смотри сведения о сборке и загружай оригинальный образ. Основная HiOS остаётся отдельной системой.", 14, false);
        heroBody.setPadding(0, dp(7), 0, dp(12));
        hero.addView(heroBody);
        hero.addView(button("Открыть библиотеку GSI", true, v ->
                startActivity(new Intent(this, GsiRepositoryActivity.class))));
        page.addView(wrap(hero));

        page.addView(sectionLabel("РАЗДЕЛЫ"));
        LinearLayout gsi = card();
        gsi.addView(text("GSI Library", 18, true));
        gsi.addView(text("Единый каталог Android 13–17, страницы версий, релизы и загрузки из GitHub.", 13, false));
        gsi.addView(button("Каталог образов", false, v ->
                startActivity(new Intent(this, GsiRepositoryActivity.class))));
        page.addView(wrap(gsi));

        LinearLayout vm = card();
        vm.addView(text("Linux Virtual Machine", 18, true));
        vm.addView(text("Планируемый модуль отдельной Linux VM с собственным ядром и виртуальным диском. Аппаратное ускорение KVM на MT6789 ещё нужно проверить.", 13, false));
        MaterialButton vmButton = button("Проверка совместимости — скоро", false, v -> {});
        vmButton.setEnabled(false);
        vm.addView(vmButton);
        page.addView(wrap(vm));

        LinearLayout device = card();
        device.addView(text("Устройство", 18, true));
        addInfo(device, "Модель", "TECNO POVA 5 (TECNO-LH7n)");
        addInfo(device, "Платформа", "MediaTek Helio G99 / MT6789");
        addInfo(device, "Текущая система", "Android 14 • HiOS 14");
        addInfo(device, "Архитектура", "arm64-v8a • Treble • Dynamic partitions");
        page.addView(wrap(device));

        LinearLayout safety = card();
        safety.addView(text("Перед установкой", 17, true));
        safety.addView(text("Загрузка не устанавливает GSI автоматически. Проверяй архитектуру, разметку, VNDK и требования автора. Не используй образ только потому, что он отображается в каталоге.", 13, false));
        page.addView(wrap(safety));

        TextView footer = text("POVA DSU Manager • версия 1.3.0", 12, false);
        footer.setPadding(dp(4), dp(14), dp(4), 0);
        page.addView(footer);
        return scroll;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(15), dp(16), dp(16));
        return l;
    }
    private View wrap(View child) {
        MaterialCardView c = new MaterialCardView(this);
        c.setRadius(dp(20));
        c.setCardElevation(dp(1));
        c.setUseCompatPadding(true);
        c.addView(child);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(8));
        c.setLayoutParams(p);
        return c;
    }
    private MaterialButton button(String label, boolean primary, View.OnClickListener click) {
        MaterialButton b = new MaterialButton(this);
        b.setText(label); b.setAllCaps(false); b.setOnClickListener(click);
        if (!primary) b.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10); b.setLayoutParams(p);
        return b;
    }
    private TextView sectionLabel(String s) {
        TextView t = text(s, 12, true);
        t.setPadding(dp(3), dp(16), 0, dp(5));
        return t;
    }
    private void addInfo(LinearLayout l, String k, String v) {
        TextView t = text(k + "   " + v, 13, false);
        t.setPadding(0, dp(5), 0, dp(2)); l.addView(t);
    }
    private View space(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h))); return v; }
}