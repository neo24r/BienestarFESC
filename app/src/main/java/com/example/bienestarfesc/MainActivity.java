package com.example.bienestarfesc;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bienestarfesc.adapter.RankingAdapter;
import com.example.bienestarfesc.db.AppDatabase;
import com.example.bienestarfesc.db.AppLimit;
import com.example.bienestarfesc.model.AppUsage;
import com.example.bienestarfesc.util.NotificationHelper;
import com.example.bienestarfesc.util.UsageHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private List<AppUsage> usageList;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.getInstance(this);
        NotificationHelper.createChannel(this);

        setupBottomNav();

        if (!UsageHelper.hasUsagePermission(this)) {
            showPermissionDialog();
            return;
        }

        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (UsageHelper.hasUsagePermission(this)) {
            loadData();
        }

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_ranking);
        }
    }

    private void loadData() {
        usageList = UsageHelper.getTodayUsage(this);
        if (usageList != null) {
            applyLimitsFromDb();
            checkLimitAlerts();
            setupPodium();
            setupRanking();
            setupSummaryCards();
        }
    }

    private void applyLimitsFromDb() {
        List<AppLimit> limits = db.appLimitDao().getAllLimits();
        if (limits == null || usageList == null) return;

        for (AppUsage usage : usageList) {
            for (AppLimit limit : limits) {
                if (limit.packageName.equals(usage.getPackageName())) {
                    usage.setLimitMillis(limit.limitMillis);
                }
            }
        }
    }

    private void checkLimitAlerts() {
        List<AppLimit> limits = db.appLimitDao().getAllLimits();
        if (limits == null || usageList == null) return;

        for (AppUsage usage : usageList) {
            if (usage.isOverLimit()) {
                for (AppLimit limit : limits) {
                    if (limit.packageName.equals(usage.getPackageName()) && !limit.notified) {
                        NotificationHelper.sendLimitAlert(this, usage.getAppName(), usage.getFormattedTime());
                        limit.notified = true;
                        db.appLimitDao().update(limit);
                    }
                }
            }
        }
    }

    private void setupPodium() {
        if (usageList == null) return;

        if (usageList.size() > 0) bindPodiumSlot(usageList.get(0),
                R.id.iv_gold_icon, R.id.tv_gold_name, R.id.tv_gold_time, R.id.tv_gold_alert);
        if (usageList.size() > 1) bindPodiumSlot(usageList.get(1),
                R.id.iv_silver_icon, R.id.tv_silver_name, R.id.tv_silver_time, -1);
        if (usageList.size() > 2) bindPodiumSlot(usageList.get(2),
                R.id.iv_bronze_icon, R.id.tv_bronze_name, R.id.tv_bronze_time, -1);
    }

    private void bindPodiumSlot(AppUsage usage, int iconId, int nameId, int timeId, int alertId) {
        ImageView icon = findViewById(iconId);
        TextView name = findViewById(nameId);
        TextView time = findViewById(timeId);

        if (icon == null || name == null || time == null) return;

        try {
            Drawable d = getPackageManager().getApplicationIcon(usage.getPackageName());
            icon.setImageDrawable(d);
        } catch (Exception ignored) {
            icon.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        name.setText(usage.getAppName());
        time.setText(usage.getFormattedTime());

        if (alertId != -1) {
            View alertBadge = findViewById(alertId);
            if (alertBadge != null) {
                alertBadge.setVisibility(usage.isOverLimit() ? View.VISIBLE : View.GONE);
            }
        }

        icon.setOnClickListener(v -> showDetailSheet(usage));
        name.setOnClickListener(v -> showDetailSheet(usage));
    }

    private void setupRanking() {
        if (usageList == null) return;

        RecyclerView rv = findViewById(R.id.rv_ranking);
        if (rv == null) return;

        rv.setLayoutManager(new LinearLayoutManager(this));
        long maxTime = usageList.isEmpty() ? 1 : usageList.get(0).getTotalTimeInForeground();
        RankingAdapter adapter = new RankingAdapter(this, usageList, maxTime,
                (usage, pos) -> showDetailSheet(usage));
        rv.setAdapter(adapter);
    }

    private void setupSummaryCards() {
        if (usageList == null) return;

        long total = UsageHelper.getTotalScreenTime(usageList);
        int alerts = 0;
        for (AppUsage u : usageList) if (u.isOverLimit()) alerts++;

        TextView tvTotal = findViewById(R.id.tv_total_time);
        TextView tvAlerts = findViewById(R.id.tv_alert_count);

        if (tvTotal != null) tvTotal.setText(UsageHelper.formatMillis(total));
        if (tvAlerts != null) tvAlerts.setText(String.valueOf(alerts));
    }

    private void showDetailSheet(AppUsage usage) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra("package_name", usage.getPackageName());
        intent.putExtra("app_name", usage.getAppName());
        intent.putExtra("total_time", usage.getTotalTimeInForeground());
        intent.putExtra("limit_millis", usage.getLimitMillis());
        startActivity(intent);
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav == null) return;

        // CORRECCIÓN CLAVE: En MainActivity sabemos que la pantalla activa es el ranking
        nav.setSelectedItemId(R.id.nav_ranking);

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Intent intent = null;

            // Como ya estamos en MainActivity, el botón de la estrella (nav_ranking) no hace nada
            if (id == R.id.nav_stats) {
                intent = new Intent(this, StatsActivity.class);
            } else if (id == R.id.nav_alerts) {
                intent = new Intent(this, AlertsActivity.class);
            } else if (id == R.id.nav_settings) {
                intent = new Intent(this, SettingsActivity.class);
            }

            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                return true;
            }
            return true;
        });
    }

    private void showPermissionDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Permiso necesario")
                .setMessage("BienestarFESC necesita acceso a las estadísticas de uso para monitorear tus apps.\n\nToca Continuar y activa el permiso para la aplicación.")
                .setPositiveButton("Continuar", (d, w) -> UsageHelper.openUsageSettings(this))
                .setNegativeButton("Cancelar", null)
                .setCancelable(false)
                .show();
    }
}