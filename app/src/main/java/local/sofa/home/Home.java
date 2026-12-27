package local.sofa.home;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import java.util.*;

public class Home extends Activity {
    int u;
    ActivityManager am;
    TextView ram;
    boolean active, returning;
    long last;
    final String[] video = { "com.google.android.youtube.tv", "ru.kinopoisk.tv", "limehd.ru.ctv", "ru.tv1.android.tv" };
    android.os.Handler h = new android.os.Handler();
    Runnable tick = this::refresh;

    void refresh() {
        h.removeCallbacks(tick);
        if (!active)
            return;
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(m);
        ram.setText("Доступно " + m.availMem / 1048576 + " / " + m.totalMem / 1048576 + " МБ     ");
        h.postDelayed(tick, 5000);
    }

    boolean auto() {
        return getPreferences(0).getBoolean("auto", true);
    }

    void clean(String pkg) {
        for (String p : video)
            if (pkg == null || pkg.equals(p))
                try {
                    am.killBackgroundProcesses(p);
                } catch (SecurityException ignored) {
                }
        last = android.os.SystemClock.elapsedRealtime();
        h.postDelayed(tick, 1000);
    }

    void message(String s) {
        Toast.makeText(this, s, 0).show();
    }

    protected void onResume() {
        super.onResume();
        active = true;
        refresh();
        if (returning && auto())
            h.postDelayed(() -> {
                if (!active)
                    return;
                ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(m);
                if ((m.lowMemory || m.availMem < 180L * 1048576)
                        && android.os.SystemClock.elapsedRealtime() - last > 30000)
                    clean(null);
            }, 1500);
    }

    protected void onPause() {
        active = false;
        returning = true;
        h.removeCallbacksAndMessages(null);
        super.onPause();
    }

    boolean menu(String p, CharSequence title) {
        boolean media = Arrays.asList(video).contains(p);
        String info = media ? "Остановить через настройки" : "О приложении";
        new AlertDialog.Builder(this).setTitle(title)
                .setItems(media ? new String[] { "Выгрузить из фона", info } : new String[] { info }, (d, j) -> {
                    if (media && j == 0) {
                        clean(p);
                        message("Запрошена выгрузка из фона");
                    } else
                        try {
                            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:" + p)));
                        } catch (Exception e) {
                            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS));
                        }
                }).show();
        return true;
    }

    ScrollView scroll;

    public void onBackPressed() {
        scroll.fullScroll(View.FOCUS_UP);
    }

    public void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        u = getResources().getDisplayMetrics().widthPixels / 100;
        scroll = new ScrollView(this);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] { 0xff24435a, 0xff121628, 0xff301e38 }));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(1);
        body.setPadding(5 * u, 3 * u, 5 * u, 4 * u);
        scroll.addView(body);
        LinearLayout bar = new LinearLayout(this);
        TextView title = new TextView(this);
        title.setText("Главная");
        title.setTextSize(0, 3 * u);
        title.setTextColor(-1);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ram = new TextView(this);
        ram.setTextColor(0xffbfd8eb);
        ram.setTextSize(0, 1.55f * u);
        bar.addView(ram);
        TextClock clock = new TextClock(this);
        clock.setTextSize(0, 2 * u);
        clock.setTextColor(-1);
        bar.addView(clock);
        body.addView(bar);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);
        grid.setPadding(0, 2 * u, 0, 0);
        body.addView(grid);
        PackageManager pm = getPackageManager();
        LinkedHashSet<String> apps = new LinkedHashSet<>(Arrays.asList("com.google.android.youtube.tv",
                "ru.kinopoisk.tv", "ru.ivi.client", "tv.okko.androidtv", "com.android.tv.settings"));
        for (ResolveInfo r : pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0))
            apps.add(r.activityInfo.packageName);
        int i = 0;
        for (String p : apps)
            try {
                Intent go = pm.getLeanbackLaunchIntentForPackage(p);
                if (p.equals("com.android.tv.settings"))
                    go = new Intent(android.provider.Settings.ACTION_SETTINGS);
                if (go == null)
                    go = pm.getLaunchIntentForPackage(p);
                if (go == null)
                    continue;
                final Intent target = go;
                ApplicationInfo ai = pm.getApplicationInfo(p, 0);
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(1);
                cell.setGravity(17);
                cell.setFocusable(true);
                cell.setFocusableInTouchMode(false);
                ImageView pic = new ImageView(this);
                pic.setImageDrawable(ai.loadIcon(pm));
                cell.addView(pic, 6 * u, 6 * u);
                TextView name = new TextView(this);
                name.setSingleLine();
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                name.setGravity(17);
                name.setTextColor(-1);
                name.setTextSize(0, 1.35f * u);
                name.setText(ai.loadLabel(pm));
                cell.addView(name, 14 * u, 3 * u);
                final int color = new int[] { 0xff452638, 0xff473427, 0xff442647, 0xff302853, 0xff283749, 0xff193947,
                        0xff253455 }[i++ % 7];
                cell.setOnFocusChangeListener((v, f) -> {
                    GradientDrawable d = new GradientDrawable();
                    d.setColor(f ? 0xff455c76 : color);
                    d.setCornerRadius(u);
                    if (f)
                        d.setStroke(Math.max(3, u / 4), -1);
                    v.setBackground(d);
                    v.setScaleX(f ? 1.06f : 1);
                    v.setScaleY(f ? 1.06f : 1);
                });
                cell.getOnFocusChangeListener().onFocusChange(cell, false);
                cell.setOnLongClickListener(v -> menu(p, name.getText()));
                cell.setOnClickListener(v -> {
                    try {
                        startActivity(target);
                    } catch (Exception e) {
                        Toast.makeText(this, "Приложение недоступно", 0).show();
                    }
                });
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 16 * u;
                lp.height = 11 * u;
                lp.setMargins(u, u, u, u);
                grid.addView(cell, lp);
            } catch (Exception ignored) {
            }
        TextView btn = new TextView(this);
        btn.setGravity(17);
        btn.setTextColor(-1);
        btn.setTextSize(0, 1.48f * u);
        btn.setText("Очистить память");
        btn.setFocusable(true);
        btn.setOnFocusChangeListener((v, f) -> {
            GradientDrawable d = new GradientDrawable();
            d.setColor(f ? 0xff455c76 : 0xff223649);
            d.setCornerRadius(u);
            if (f)
                d.setStroke(3, -1);
            v.setBackground(d);
        });
        btn.getOnFocusChangeListener().onFocusChange(btn, false);
        btn.setOnClickListener(v -> {
            clean(null);
            message("Запрошена выгрузка фоновых видеоприложений");
        });
        btn.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this).setTitle("Автоочистка при нехватке памяти")
                    .setSingleChoiceItems(new String[] { "Включена", "Выключена" }, auto() ? 0 : 1, (d, j) -> {
                        getPreferences(0).edit().putBoolean("auto", j == 0).apply();
                        d.dismiss();
                    }).show();
            return true;
        });
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 16 * u;
        lp.height = 11 * u;
        lp.setMargins(u, u, u, u);
        grid.addView(btn, lp);
        TextView hint = new TextView(this);
        hint.setText("Удерживайте ОК на приложении для меню или на плитке очистки для настройки автоочистки");
        hint.setTextColor(0xffbccada);
        hint.setTextSize(0, 1.32f * u);
        hint.setPadding(u, u, 0, 0);
        body.addView(hint);
        setContentView(scroll);
        grid.getChildAt(0).requestFocus();
    }
}
