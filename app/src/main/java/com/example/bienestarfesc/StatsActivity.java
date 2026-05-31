package com.example.bienestarfesc;

import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bienestarfesc.db.AppDatabase;
import com.example.bienestarfesc.db.AppLimit;
import com.example.bienestarfesc.model.AppUsage;
import com.example.bienestarfesc.util.UsageHelper;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class StatsActivity extends AppCompatActivity {

    private List<AppUsage> currentList;
    private int selectedInterval = UsageStatsManager.INTERVAL_DAILY;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        db = AppDatabase.getInstance(this);
        setupFilterSpinner();
        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recargar información al volver a la pantalla usando el intervalo guardado
        processStatsLoad(selectedInterval);

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_stats);
        }
    }

    private void setupFilterSpinner() {
        Spinner spinner = findViewById(R.id.spinner_time_range);
        if (spinner == null) return;

        String[] options = {"Hoy", "Esta Semana", "Este Mes", "Este Año"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                switch (position) {
                    case 1: selectedInterval = UsageStatsManager.INTERVAL_WEEKLY; break;
                    case 2: selectedInterval = UsageStatsManager.INTERVAL_MONTHLY; break;
                    case 3: selectedInterval = UsageStatsManager.INTERVAL_YEARLY; break;
                    default: selectedInterval = UsageStatsManager.INTERVAL_DAILY; break;
                }
                processStatsLoad(selectedInterval);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void processStatsLoad(int range) {
        currentList = UsageHelper.getUsageByRange(this, range);
        long total = UsageHelper.getTotalScreenTime(currentList);

        TextView tvTotal = findViewById(R.id.tv_stats_total);
        TextView tvAppsCount = findViewById(R.id.tv_stats_apps);
        TextView tvTitlePie = findViewById(R.id.tv_title_pie);

        if (tvTotal != null) tvTotal.setText(UsageHelper.formatMillis(total));
        if (tvAppsCount != null) tvAppsCount.setText(currentList.size() + " apps usadas");

        if (tvTitlePie != null) {
            if (range == UsageStatsManager.INTERVAL_WEEKLY) tvTitlePie.setText("Distribución general (Últimos 7 días)");
            else if (range == UsageStatsManager.INTERVAL_MONTHLY) tvTitlePie.setText("Distribución general (Últimos 30 días)");
            else if (range == UsageStatsManager.INTERVAL_YEARLY) tvTitlePie.setText("Distribución general (Último Año)");
            else tvTitlePie.setText("Distribución general (Hoy)");
        }

        setupPieChart(currentList, total);
        setupBarChart(currentList);
    }

    private void setupPieChart(List<AppUsage> usageList, long total) {
        PieChart chart = findViewById(R.id.pie_chart_general);
        if (chart == null) return;

        List<PieEntry> entries = new ArrayList<>();
        int[] colors = {Color.parseColor("#FAC775"), Color.parseColor("#D3D1C7"), Color.parseColor("#F0997B"),
                Color.parseColor("#5DCAA5"), Color.parseColor("#B5D4F4"), Color.parseColor("#AFA9EC"), Color.parseColor("#ED93B1")};

        int max = Math.min(usageList.size(), 6);
        long othersTime = 0;

        for (int i = 0; i < usageList.size(); i++) {
            AppUsage u = usageList.get(i);
            if (i < max) {
                float pct = total > 0 ? (float) u.getTotalTimeInForeground() * 100f / total : 0;
                entries.add(new PieEntry(pct, u.getAppName()));
            } else {
                othersTime += u.getTotalTimeInForeground();
            }
        }
        if (othersTime > 0) {
            float pct = (float) othersTime * 100f / total;
            entries.add(new PieEntry(pct, "Otras"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        List<Integer> colorList = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) colorList.add(colors[i % colors.length]);
        dataSet.setColors(colorList);
        dataSet.setValueTextSize(10f);
        dataSet.setSliceSpace(2f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) { return Math.round(value) + "%"; }
        });

        PieData pieData = new PieData(dataSet);
        chart.setData(pieData);
        chart.setHoleRadius(35f);
        chart.setTransparentCircleRadius(40f);
        chart.setCenterText("Uso");
        chart.setCenterTextSize(14f);
        chart.getDescription().setEnabled(false);
        chart.setEntryLabelTextSize(10f);
        chart.getLegend().setEnabled(false);
        chart.animateY(600);
        chart.invalidate();
    }

    private void setupBarChart(List<AppUsage> usageList) {
        BarChart chart = findViewById(R.id.bar_chart);
        if (chart == null) return;

        List<BarEntry> entries = new ArrayList<>();
        final List<String> labels = new ArrayList<>();

        int max = Math.min(usageList.size(), 7);
        for (int i = 0; i < max; i++) {
            AppUsage u = usageList.get(i);
            // Mostrar en minutos si es consulta corta o en horas si es periodo largo
            float displayTime = selectedInterval == UsageStatsManager.INTERVAL_DAILY
                    ? u.getTotalTimeInForeground() / 60000f
                    : u.getTotalTimeInForeground() / 3600000f;

            entries.add(new BarEntry(i, displayTime));
            labels.add(u.getAppName().length() > 8 ? u.getAppName().substring(0, 8) : u.getAppName());
        }

        String labelUnit = selectedInterval == UsageStatsManager.INTERVAL_DAILY ? "Minutos de uso" : "Horas de uso";
        BarDataSet dataSet = new BarDataSet(entries, labelUnit);
        dataSet.setColors(Color.parseColor("#FAC775"), Color.parseColor("#D3D1C7"), Color.parseColor("#F0997B"),
                Color.parseColor("#5DCAA5"), Color.parseColor("#B5D4F4"), Color.parseColor("#AFA9EC"), Color.parseColor("#ED93B1"));
        dataSet.setValueTextSize(9f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                String unit = selectedInterval == UsageStatsManager.INTERVAL_DAILY ? "m" : "h";
                return Math.round(value) + unit;
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.7f);
        chart.setData(barData);

        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) {
                int idx = (int) value;
                return idx >= 0 && idx < labels.size() ? labels.get(idx) : "";
            }
        });
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setTextSize(9f);
        xAxis.setLabelRotationAngle(-30f);

        chart.getAxisRight().setEnabled(false);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(true);
        chart.animateY(600);

        // 🔥 NUEVA FUNCIONALIDAD: Al tocar una barra abre los detalles de la app
        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                int index = (int) e.getX();
                if (index >= 0 && index < max && index < usageList.size()) {
                    AppUsage selectedApp = usageList.get(index);

                    // Consultar los límites en la BD antes de lanzar el intent
                    new Thread(() -> {
                        AppLimit limit = db.appLimitDao().getAllLimits().stream()
                                .filter(l -> l.packageName.equals(selectedApp.getPackageName()))
                                .findFirst().orElse(null);

                        long limitMs = limit != null ? limit.limitMillis : 0;

                        runOnUiThread(() -> {
                            Intent intent = new Intent(StatsActivity.this, DetailActivity.class);
                            intent.putExtra("package_name", selectedApp.getPackageName());
                            intent.putExtra("app_name", selectedApp.getAppName());
                            intent.putExtra("total_time", selectedApp.getTotalTimeInForeground());
                            intent.putExtra("limit_millis", limitMs);
                            startActivity(intent);
                        });
                    }).start();
                }
            }
            @Override public void onNothingSelected() {}
        });

        chart.invalidate();
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav == null) return;

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Intent intent = null;

            if (id == R.id.nav_ranking) {
                intent = new Intent(this, MainActivity.class);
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
}