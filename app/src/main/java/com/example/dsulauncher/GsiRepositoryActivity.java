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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Curated multi-project GSI catalogue with direct GitHub Releases downloads. */
public class GsiRepositoryActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private TextView status;
    private int selectedVersion = 17;
    private String selectedName = "";
    private String selectedRepo = "";

    private static class Source {
        final int version; final String name, maintainer, repo, detail, url;
        Source(int v, String n, String m, String r, String d) {
            version=v; name=n; maintainer=m; repo=r; detail=d;
            url = r.isEmpty() ? "" : "https://github.com/" + r + "/releases";
        }
    }

    private final List<Source> sources = new ArrayList<Source>() {{
        add(new Source(17,"TrebleDroid AOSP (experimental)","TrebleDroid","TrebleDroid/treble_experimentations","Android 17 • экспериментальные сборки; проверяй описание релиза"));
        add(new Source(16,"Google GSI","Google","","ARM64 • GMS и Vanilla • официальный образ"));
        add(new Source(16,"TrebleDroid AOSP","ponces / phhusson","ponces/treble_aosp","ARM64-AB • GMS и Vanilla"));
        add(new Source(16,"Voltage OS","Doze-off","Doze-off/voltage_a16_treble","ARM64-AB • GMS и Vanilla"));
        add(new Source(16,"Infinity X","Doze-off","Doze-off/ProjectInfinity-X_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(16,"DerpFest","Doze-off","Doze-off/Derpfest_treble","ARM64-AB • GMS"));
        add(new Source(16,"LineageOS 23","MisterZtr","MisterZtr/LineageOS_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(16,"PixelOS","mytja","mytja/treble_pixelos","ARM64-AB • GMS"));
        add(new Source(16,"SuperiorOS","ChonDoit","ChonDoit/treble_superior_patches","ARM64-AB • GMS и Vanilla"));
        add(new Source(15,"Google GSI","Google","","ARM64 • официальный образ"));
        add(new Source(15,"PixelOS","mytja","mytja/treble_pixelos","ARM64-AB • GMS"));
        add(new Source(15,"SuperiorOS","ChonDoit","ChonDoit/treble_superior_patches","ARM64-AB • GMS и Vanilla"));
        add(new Source(15,"AOSP","ponces","ponces/treble_aosp","ARM64-AB • GMS и Vanilla"));
        add(new Source(15,"LineageOS 22.2","MisterZtr","MisterZtr/LineageOS_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(15,"Evolution X","mytja","mytja/treble_evo","ARM64-AB • GMS"));
        add(new Source(14,"Google GSI","Google","","ARM64 • официальный образ"));
        add(new Source(14,"Everest OS","kali-lb","kali-linux/everest-os_gsi","ARM64-AB • GMS"));
        add(new Source(14,"Evolution X","realahnet","realahnet/treble_evo","ARM64-AB • GMS"));
        add(new Source(14,"DerpFest","KoysX","KoysX/treble_DerpFest_GSI","ARM64-AB • GMS"));
        add(new Source(14,"Evolution XYZ","miyukocutee","miyukocutee/treble_evolution","ARM64-BgN • GMS"));
        add(new Source(14,"Project Sakura","ChonDoit","ChonDoit/treble_sakura_patches","ARM64-B • GMS и Vanilla"));
        add(new Source(14,"AOSP","ponces","ponces/treble_aosp","ARM64-AB • GMS и Vanilla"));
        add(new Source(14,"Imbrogli OS","iambroglius","imbroglius/imbroglis_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(14,"Pixel OS","MisterZtr","MisterZtr/PixelOS_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(14,"Voltage OS","cawilliamson","cawilliamson/treble_voltage","ARM64-AB / Binder64"));
        add(new Source(13,"Google GSI","Google","","ARM64 • официальный образ"));
        add(new Source(13,"Pixel Experience","ponces","ponces/treble_build_pe","ARM64-AB • GMS"));
        add(new Source(13,"DerpFest","KoysX","KoysX/treble_DerpFest_GSI","ARM64-B • GMS"));
        add(new Source(13,"crDroid","naz664","naz664/crDroid_gsi","ARM64-AB • GMS и Vanilla"));
        add(new Source(13,"Evolution X","realahnet","realahnet/treble_evo","ARM64-AB • GMS"));
        add(new Source(13,"TrebleDroid AOSP","ponces / phhusson","ponces/treble_aosp","ARM64-AB • GMS и Vanilla"));
    }};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(buildUi());
        renderCatalogue();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18),dp(20),dp(18),dp(28));
        scroll.addView(page);
        page.addView(label("КАТАЛОГ ОБРАЗОВ",12,true));
        page.addView(label("GSI Library",29,true));
        page.addView(label("Android 13–17 • разные проекты в одном каталоге • загрузка оригинальных релизов",14,false));
        page.addView(space(12));
        LinearLayout versions = card();
        versions.addView(label("Страницы Android",17,true));
        LinearLayout first = new LinearLayout(this);
        first.setOrientation(LinearLayout.HORIZONTAL);
        for(int v=13;v<=15;v++) first.addView(versionButton(v),new LinearLayout.LayoutParams(0,-2,1));
        versions.addView(first);
        LinearLayout second = new LinearLayout(this);
        second.setOrientation(LinearLayout.HORIZONTAL);
        for(int v=16;v<=17;v++) second.addView(versionButton(v),new LinearLayout.LayoutParams(0,-2,1));
        versions.addView(second);
        page.addView(wrap(versions));
        LinearLayout note = card();
        note.addView(label("Важно для POVA 5",16,true));
        note.addView(label("TECNO POVA 5 работает на Android 14. Для первого теста выбирай GSI не ниже Android 14, ARM64 и подходящий тип разметки. Совпадение архитектуры не гарантирует совместимость. Android 17 помечен как экспериментальный.",13,false));
        page.addView(wrap(note));
        status = label("",13,false);
        status.setPadding(dp(4),dp(10),dp(4),dp(6));
        page.addView(status);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        page.addView(content);
        return scroll;
    }

    private MaterialButton versionButton(int v) {
        MaterialButton b = button("Android " + v, v==selectedVersion, view -> {
            selectedVersion=v;
            renderCatalogue();
        });
        b.setTextSize(12);
        return b;
    }

    private void renderCatalogue() {
        content.removeAllViews();
        int count=0;
        for(Source s:sources) {
            if(s.version!=selectedVersion) continue;
            LinearLayout c=card();
            c.addView(label(s.name,17,true));
            c.addView(label("Android "+s.version+" • "+s.maintainer,12,false));
            c.addView(label(s.detail,13,false));
            if(s.repo.isEmpty()) {
                c.addView(button("Официальная страница Google GSI",false,v ->
                    openUrl("https://developer.android.com/about/versions/"+s.version+"/gsi-release-notes")));
            } else {
                c.addView(button("Релизы и загрузка",true,v -> loadReleases(s)));
            }
            content.addView(wrap(c));
            count++;
        }
        if(selectedVersion==17) {
            LinearLayout experimental=card();
            experimental.addView(label("Другие экспериментальные сборки Android 17",17,true));
            experimental.addView(label("Состав сборок меняется. Сверяй автора, дату, архитектуру и контрольную сумму в исходной публикации.",13,false));
            experimental.addView(button("Открыть актуальный GSI-список",false,v ->
                openUrl("https://github.com/TrebleDroid/treble_experimentations/wiki/Generic-System-Image-%28GSI%29-list")));
            content.addView(wrap(experimental));
        }
        status.setText("Страница Android "+selectedVersion+" • проектов в каталоге: "+count);
    }

    private void loadReleases(Source source) {
        selectedName=source.name; selectedRepo=source.repo;
        status.setText("Получаю релизы "+source.name+"…");
        content.removeAllViews();
        executor.execute(() -> {
            HttpURLConnection c=null;
            try {
                URL url=new URL("https://api.github.com/repos/"+source.repo+"/releases?per_page=20");
                c=(HttpURLConnection)url.openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(25000);
                c.setRequestProperty("Accept","application/vnd.github+json");
                c.setRequestProperty("User-Agent","POVA-DSU-Manager");
                int code=c.getResponseCode();
                if(code!=200) throw new IllegalStateException("GitHub API HTTP "+code);
                StringBuilder body=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
                    String line; while((line=r.readLine())!=null) body.append(line);
                }
                JSONArray releases=new JSONArray(body.toString());
                runOnUiThread(() -> renderReleases(source,releases));
            } catch(Exception e) {
                String msg=e.getMessage()==null?"Ошибка сети":e.getMessage();
                runOnUiThread(() -> {
                    status.setText("Не удалось получить релизы: "+msg);
                    content.removeAllViews();
                    LinearLayout error=card();
                    error.addView(label(source.name,17,true));
                    error.addView(label("Можно открыть оригинальную страницу проекта.",13,false));
                    error.addView(button("Открыть GitHub Releases",false,v -> openUrl(source.url)));
                    content.addView(wrap(error));
                });
            } finally { if(c!=null)c.disconnect(); }
        });
    }

    private void renderReleases(Source source, JSONArray releases) {
        content.removeAllViews();
        LinearLayout back=card();
        back.addView(label(source.name+" • Android "+source.version,17,true));
        back.addView(button("Назад к списку GSI",false,v -> renderCatalogue()));
        content.addView(wrap(back));
        int shown=0;
        for(int i=0;i<releases.length();i++) {
            JSONObject release=releases.optJSONObject(i);
            if(release==null) continue;
            JSONArray assets=release.optJSONArray("assets");
            if(assets==null) continue;
            LinearLayout rc=card();
            String title=release.optString("name",release.optString("tag_name","Релиз"));
            rc.addView(label(title,16,true));
            String date=release.optString("published_at","");
            rc.addView(label((date.length()>=10?date.substring(0,10):"Дата не указана")+
                (release.optBoolean("prerelease")?" • предварительный релиз":""),12,false));
            int files=0;
            for(int j=0;j<assets.length();j++) {
                JSONObject asset=assets.optJSONObject(j);
                if(asset==null) continue;
                String name=asset.optString("name","");
                String low=name.toLowerCase(Locale.ROOT);
                boolean img=low.endsWith(".img")||low.endsWith(".img.xz")||low.endsWith(".img.gz");
                boolean arm=low.contains("arm64")||low.contains("a64");
                String download=asset.optString("browser_download_url","");
                if(!img||!arm||!download.startsWith("https://github.com/")) continue;
                long bytes=asset.optLong("size",0);
                String digest=asset.optString("digest","");
                rc.addView(label(name+"\n"+formatSize(bytes)+
                    (digest.isEmpty()||"null".equals(digest)?" • SHA-256 не указан":" • "+digest),12,false));
                rc.addView(button("Скачать этот образ",true,v -> confirmDownload(name,download,bytes,digest)));
                files++;
            }
            if(files>0) { content.addView(wrap(rc)); shown++; }
        }
        if(shown==0) {
            LinearLayout empty=card();
            empty.addView(label("Подходящих файлов не найдено",16,true));
            empty.addView(label("В релизах нет файлов .img/.img.xz/.img.gz с ARM64 в имени. Проверь страницу автора: формат или имя файла могут отличаться.",13,false));
            empty.addView(button("Открыть оригинальные релизы",false,v -> openUrl(source.url)));
            content.addView(wrap(empty));
        }
        status.setText("Источник: "+source.repo+" • релизов с ARM64-образами: "+shown);
    }

    private void confirmDownload(String name,String url,long bytes,String digest) {
        String msg="Файл: "+name+"\nРазмер: "+formatSize(bytes)+
            "\nИсточник: "+selectedRepo+"\n\nЗагрузка сохранит оригинальный образ в папку Download. Установка автоматически не запускается.";
        if(!digest.isEmpty()&&!"null".equals(digest)) msg+="\n\nКонтрольная сумма GitHub: "+digest;
        new AlertDialog.Builder(this).setTitle("Скачать GSI?").setMessage(msg)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Скачать",(d,w)->enqueue(name,url)).show();
    }

    private void enqueue(String name,String url) {
        try {
            DownloadManager dm=(DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request req=new DownloadManager.Request(Uri.parse(url));
            req.setTitle(name); req.setDescription("POVA DSU Manager • "+selectedName);
            req.setMimeType("application/octet-stream");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);
            req.setAllowedOverMetered(true); req.setAllowedOverRoaming(false);
            long id=dm.enqueue(req);
            Toast.makeText(this,"Загрузка добавлена • ID "+id,Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            Toast.makeText(this,"Ошибка загрузки: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
        catch(Exception e) { Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show(); }
    }
    private String formatSize(long b) {
        return b<=0?"Размер неизвестен":new DecimalFormat("#,##0.0").format(b/1048576d)+" МБ";
    }
    private LinearLayout card() {
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(15),dp(13),dp(15),dp(15)); return l;
    }
    private View wrap(View child) {
        MaterialCardView c=new MaterialCardView(this); c.setRadius(dp(19)); c.setCardElevation(dp(1));
        c.setUseCompatPadding(true); c.addView(child);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(6),0,dp(7)); c.setLayoutParams(p); return c;
    }
    private MaterialButton button(String value,boolean primary,View.OnClickListener click) {
        MaterialButton b=new MaterialButton(this); b.setText(value); b.setAllCaps(false); b.setOnClickListener(click);
        if(!primary)b.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(6); b.setLayoutParams(p); return b;
    }
    private TextView label(String value,int size,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size);
        if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD); return t;
    }
    private View space(int h) { View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h))); return v; }
    private int dp(int v) { return Math.round(v*getResources().getDisplayMetrics().density); }
    @Override protected void onDestroy() { executor.shutdown(); super.onDestroy(); }
}