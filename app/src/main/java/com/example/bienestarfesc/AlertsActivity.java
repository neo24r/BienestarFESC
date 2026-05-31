package com.example.bienestarfesc;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.bienestarfesc.db.AppDatabase;
import com.example.bienestarfesc.db.AppLimit;
import com.example.bienestarfesc.model.AppUsage;
import com.example.bienestarfesc.util.UsageHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.List;

public class AlertsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alerts);

        List<AppUsage> all = UsageHelper.getTodayUsage(this);
        AppDatabase db = AppDatabase.getInstance(this);
        List<AppLimit> limits = db.appLimitDao().getAllLimits();

        // apply limits
        for (AppUsage u : all) {
            for (AppLimit l : limits) {
                if (l.packageName.equals(u.getPackageName())) u.setLimitMillis(l.limitMillis);
            }
        }

        // only over-limit or with limit set
        List<AppUsage> alertList = new ArrayList<>();
        for (AppUsage u : all) {
            if (u.getLimitMillis() > 0) alertList.add(u);
        }

        TextView tvEmpty = findViewById(R.id.tv_alerts_empty);
        RecyclerView rv = findViewById(R.id.rv_alerts);

        if (alertList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setAdapter(new AlertAdapter(alertList));
        }

        setupBottomNav();
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_alerts);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_ranking) { finish(); return true; }
            if (id == R.id.nav_stats) {
                startActivity(new android.content.Intent(this, StatsActivity.class));
                return true;
            }
            if (id == R.id.nav_settings) {
                startActivity(new android.content.Intent(this, SettingsActivity.class));
                return true;
            }
            return true;
        });
    }

    class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.VH> {
        List<AppUsage> list;
        AlertAdapter(List<AppUsage> list) { this.list = list; }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_alert, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            AppUsage u = list.get(position);
            try {
                holder.ivIcon.setImageDrawable(getPackageManager().getApplicationIcon(u.getPackageName()));
            } catch (Exception ignored) {}
            holder.tvName.setText(u.getAppName());
            holder.tvUsed.setText("Usado: " + u.getFormattedTime());
            holder.tvLimit.setText("Límite: " + UsageHelper.formatMillis(u.getLimitMillis()));

            if (u.isOverLimit()) {
                long over = u.getTotalTimeInForeground() - u.getLimitMillis();
                holder.tvStatus.setText("⚠ Excedido por " + UsageHelper.formatMillis(over));
                holder.tvStatus.setTextColor(0xFFA32D2D);
            } else {
                long remaining = u.getLimitMillis() - u.getTotalTimeInForeground();
                holder.tvStatus.setText("✓ Restante: " + UsageHelper.formatMillis(remaining));
                holder.tvStatus.setTextColor(0xFF0F6E56);
            }
        }

        @Override public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvName, tvUsed, tvLimit, tvStatus;
            VH(View v) {
                super(v);
                ivIcon = v.findViewById(R.id.iv_alert_icon);
                tvName = v.findViewById(R.id.tv_alert_name);
                tvUsed = v.findViewById(R.id.tv_alert_used);
                tvLimit = v.findViewById(R.id.tv_alert_limit);
                tvStatus = v.findViewById(R.id.tv_alert_status);
            }
        }
    }
}