package com.example.dsulauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Оболочка над DSU (Dynamic System Updates). Нужен root.
 * Запускает установку образа GSI через com.android.dynsystem и управляет им через gsi_tool.
 */
public class MainActivity extends Activity {

    private static final int PICK = 1;

    private EditText path, sysSize, dataMb, custom;
    private CheckBox enableAfter;
    private TextView out;
    private ScrollView outScroll;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        root.addView(label("Образ GSI (.img / .img.gz / .img.xz):"));
        path = edit("/sdcard/Download/system.img", false);
        root.addView(path);
        root.addView(button("Выбрать файл…", new View.OnClickListener() {
            public void onClick(View v) { pick(); }
        }));

        root.addView(label("Размер system в байтах (пусто = размер файла; для .gz/.xz укажи размер распакованного):"));
        sysSize = edit("", true);
        root.addView(sysSize);

        root.addView(label("Размер userdata для DSU, МБ:"));
        dataMb = edit("2048", true);
        root.addView(dataMb);

        enableAfter = new CheckBox(this);
        enableAfter.setText("Включить DSU сразу после установки");
        root.addView(enableAfter);

        root.addView(button("УСТАНОВИТЬ DSU", new View.OnClickListener() {
            public void onClick(View v) { install(); }
        }));
        root.addView(button("Статус + свободное место", new View.OnClickListener() {
            public void onClick(View v) { sh("gsi_tool status; df -h /data"); }
        }));
        root.addView(button("Включить на ОДНУ загрузку (gsi_tool enable -s)", new View.OnClickListener() {
            public void onClick(View v) { sh("gsi_tool enable -s"); }
        }));
        root.addView(button("Включить постоянно (gsi_tool enable)", new View.OnClickListener() {
            public void onClick(View v) { sh("gsi_tool enable"); }
        }));
        root.addView(button("Выключить DSU (gsi_tool disable)", new View.OnClickListener() {
            public void onClick(View v) { sh("gsi_tool disable"); }
        }));
        root.addView(button("Удалить образ DSU (gsi_tool wipe)", new View.OnClickListener() {
            public void onClick(View v) { sh("gsi_tool wipe"); }
        }));
        root.addView(button("Лог DSU", new View.OnClickListener() {
            public void onClick(View v) {
                sh("logcat -d | grep -iE 'DynamicSystem|dynsystem|DynSystem|gsid|snapuserd|fiemap|image_manager' | tail -60");
            }
        }));
        root.addView(button("Перезагрузить телефон", new View.OnClickListener() {
            public void onClick(View v) { confirmReboot(); }
        }));

        root.addView(label("Своя команда (выполняется от root):"));
        custom = edit("", false);
        root.addView(custom);
        root.addView(button("Выполнить", new View.OnClickListener() {
            public void onClick(View v) {
                String c = custom.getText().toString().trim();
                if (!c.isEmpty()) sh(c);
            }
        }));

        out = new TextView(this);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextSize(12);
        out.setTextIsSelectable(true);
        out.setText("Готово. Нужен root (su).\n");
        root.addView(out);

        outScroll = new ScrollView(this);
        outScroll.addView(root);
        setContentView(outScroll);
    }

    // ---------- UI helpers ----------

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setPadding(0, 20, 0, 4);
        return t;
    }

    private EditText edit(String text, boolean number) {
        EditText e = new EditText(this);
        e.setText(text);
        e.setSingleLine(true);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        return e;
    }

    private Button button(String text, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setAllCaps(false);
        bt.setOnClickListener(l);
        return bt;
    }

    private void append(final String s) {
        out.append(s);
        outScroll.post(new Runnable() {
            public void run() { outScroll.fullScroll(View.FOCUS_DOWN); }
        });
    }

    // ---------- file picker ----------

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, PICK);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        String p = uriToPath(data.getData());
        if (p == null) {
            append("Не удалось определить путь. Впиши путь вручную.\n");
        } else {
            path.setText(p);
        }
    }

    /** Преобразует document-URI хранилища в обычный путь (внутренняя память и флешки). */
    private String uriToPath(Uri u) {
        try {
            String id = DocumentsContract.getDocumentId(u);
            if (id.startsWith("raw:")) return id.substring(4);
            int c = id.indexOf(':');
            if (c < 0) return null;
            String vol = id.substring(0, c);
            String rel = id.substring(c + 1);
            if (vol.equals("primary")) return "/storage/emulated/0/" + rel;
            if (vol.equals("msf") || vol.equals("document")) return null;
            return "/storage/" + vol + "/" + rel;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- DSU ----------

    private void install() {
        String p = path.getText().toString().trim();
        if (p.isEmpty()) {
            append("Укажи путь к образу.\n");
            return;
        }
        String size = sysSize.getText().toString().trim();
        String sizeExpr = size.isEmpty() ? "$(stat -c %s " + quote(p) + ")" : size;

        long mb = 2048;
        try { mb = Long.parseLong(dataMb.getText().toString().trim()); } catch (Exception ignored) { }
        long dataBytes = mb * 1024L * 1024L;

        String cmd = "am start-activity"
                + " -n com.android.dynsystem/com.android.dynsystem.VerificationActivity"
                + " -a android.os.image.action.START_INSTALL"
                + " -d " + quote("file://" + p)
                + " --el KEY_SYSTEM_SIZE " + sizeExpr
                + " --el KEY_USERDATA_SIZE " + dataBytes
                + (enableAfter.isChecked() ? " --ez KEY_ENABLE_WHEN_COMPLETED true" : "");
        sh(cmd);
        append("Дальше следи за уведомлением Dynamic System. Ошибки смотри кнопкой «Лог DSU».\n");
    }

    private void confirmReboot() {
        new AlertDialog.Builder(this)
                .setMessage("Перезагрузить телефон? Если включён DSU на одну загрузку, запустится он.")
                .setPositiveButton("Перезагрузить", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { sh("reboot"); }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ---------- shell ----------

    private static String quote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private void sh(final String cmd) {
        append("$ " + cmd + "\n");
        new Thread(new Runnable() {
            public void run() {
                String res;
                try {
                    Process p = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start();
                    BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String l;
                    while ((l = r.readLine()) != null) sb.append(l).append('\n');
                    int code = p.waitFor();
                    res = sb.toString() + "[exit " + code + "]\n";
                } catch (Exception e) {
                    res = "ОШИБКА: " + e + " (есть ли root?)\n";
                }
                final String f = res;
                runOnUiThread(new Runnable() {
                    public void run() { append(f); }
                });
            }
        }).start();
    }
}
