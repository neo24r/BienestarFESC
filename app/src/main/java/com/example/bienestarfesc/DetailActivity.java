package com.example.bienestarfesc;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

// IMPORTS ESTRUCTURADOS
import com.example.bienestarfesc.db.AppDatabase;
import com.example.bienestarfesc.db.AppLimit;
import com.example.bienestarfesc.util.UsageHelper;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import java.util.ArrayList;
import java.util.List;

public class DetailActivity extends AppCompatActivity {

    private String packageName, appName;
    private long totalTime, limitMillis;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        // Hace que el fondo de la ventana sea translúcido
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        // 🔥 CORRECCIÓN DEL ANCHO: Fuerza a la ventana a ocupar el 90% real de la pantalla
        if (getWindow() != null) {
            android.view.WindowManager.LayoutParams params = getWindow().getAttributes();
            int width = getResources().getDisplayMetrics().widthPixels;
            params.width = (int) (width * 0.90); // Adiós al efecto "popote" o comprimido
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            getWindow().setAttributes(params);
        }

        db = AppDatabase.getInstance(this);
        packageName = getIntent().getStringExtra("package_name");
        appName = getIntent().getStringExtra("app_name");
        totalTime = getIntent().getLongExtra("total_time", 0);
        limitMillis = getIntent().getLongExtra("limit_millis", 0);

        setupHeader();
        setupStats();
        setupLimitSection();
        setupPieChart();
        setupButtons();
    }

    private void setupHeader() {
        ImageView ivIcon = findViewById(R.id.iv_detail_icon);
        TextView tvName = findViewById(R.id.tv_detail_name);
        try {
            Drawable icon = getPackageManager().getApplicationIcon(packageName);
            ivIcon.setImageDrawable(icon);
        } catch (Exception ignored) {
            if (ivIcon != null) ivIcon.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        if (tvName != null) tvName.setText(appName);
    }

    private void setupStats() {
        long totalSeconds = totalTime / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        TextView tvHours = findViewById(R.id.tv_hours);
        TextView tvMinutes = findViewById(R.id.tv_minutes);
        TextView tvSeconds = findViewById(R.id.tv_seconds);

        if (tvHours != null) tvHours.setText(String.valueOf(hours));
        if (tvMinutes != null) tvMinutes.setText(String.valueOf(minutes));
        if (tvSeconds != null) tvSeconds.setText(String.valueOf(seconds));
    }

    private void setupLimitSection() {
        TextView tvLimitVal = findViewById(R.id.tv_limit_value);
        ProgressBar pbLimit = findViewById(R.id.pb_limit);
        TextView tvLimitWarn = findViewById(R.id.tv_limit_warn);
        View warnRow = findViewById(R.id.row_warn);

        if (tvLimitVal == null || pbLimit == null) return;

        if (limitMillis > 0) {
            tvLimitVal.setText(UsageHelper.formatMillis(limitMillis));
            int progress = (int) Math.min(100, totalTime * 100 / limitMillis);
            pbLimit.setProgress(progress);
            if (totalTime >= limitMillis) {
                long over = totalTime - limitMillis;
                if (tvLimitWarn != null) tvLimitWarn.setText("Excediste el límite por " + UsageHelper.formatMillis(over));
                if (warnRow != null) warnRow.setVisibility(View.VISIBLE);
            } else {
                if (warnRow != null) warnRow.setVisibility(View.GONE);
            }
        } else {
            tvLimitVal.setText("Sin límite");
            pbLimit.setProgress(0);
            if (warnRow != null) warnRow.setVisibility(View.GONE);
        }
    }

    private void setupPieChart() {
        PieChart chart = findViewById(R.id.pie_chart_detail);
        if (chart == null) return;

        List<PieEntry> entries = new ArrayList<>();

        float activeRatio = 0.60f;
        float batteryRatio = 0.18f;
        float dataRatio = 0.22f;

        entries.add(new PieEntry(activeRatio * 100, "Tiempo activo"));
        entries.add(new PieEntry(batteryRatio * 100, "Batería"));
        entries.add(new PieEntry(dataRatio * 100, "Datos"));

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(
                Color.parseColor("#FAC775"),
                Color.parseColor("#F7C1C1"),
                Color.parseColor("#B5D4F4")
        );
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(Color.DKGRAY);
        dataSet.setSliceSpace(2f);

        PieData pieData = new PieData(dataSet);
        chart.setData(pieData);
        chart.setHoleRadius(40f);
        chart.setTransparentCircleRadius(45f);
        chart.getDescription().setEnabled(false);
        chart.setDrawHoleEnabled(true);
        chart.setCenterText(appName);
        chart.setCenterTextSize(11f);
        chart.setEntryLabelTextSize(10f);
        chart.getLegend().setEnabled(false);
        chart.animateY(800);
        chart.invalidate();
    }

    private void setupButtons() {
        Button btnSetLimit = findViewById(R.id.btn_set_limit);
        Button btnRemoveLimit = findViewById(R.id.btn_remove_limit);
        Button btnClose = findViewById(R.id.btn_close);

        if (btnSetLimit != null) btnSetLimit.setOnClickListener(v -> showSetLimitDialog());

        if (btnRemoveLimit != null) {
            btnRemoveLimit.setOnClickListener(v -> {
                new Thread(() -> {
                    db.appLimitDao().deleteLimit(packageName);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Límite eliminado para " + appName, Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }).start();
            });
        }

        if (btnClose != null) btnClose.setOnClickListener(v -> finish());
    }

    private void showSetLimitDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_set_limit, null);
        if (dialogView == null) return;

        EditText etHours = dialogView.findViewById(R.id.et_hours);
        EditText etMinutes = dialogView.findViewById(R.id.et_minutes);

        new AlertDialog.Builder(this)
                .setTitle("Límite diario para " + appName)
                .setView(dialogView)
                .setPositiveButton("Guardar", (d, w) -> {
                    if (etHours == null || etMinutes == null) return;

                    String hStr = etHours.getText().toString().trim();
                    String mStr = etMinutes.getText().toString().trim();
                    int h = hStr.isEmpty() ? 0 : Integer.parseInt(hStr);
                    int m = mStr.isEmpty() ? 0 : Integer.parseInt(mStr);
                    long limitMs = (h * 3600L + m * 60L) * 1000L;

                    if (limitMs > 0) {
                        new Thread(() -> {
                            AppLimit limit = new AppLimit(packageName, appName, limitMs);
                            db.appLimitDao().insertOrUpdate(limit);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Límite guardado", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        }).start();
                    } else {
                        Toast.makeText(this, "Ingresa un tiempo válido", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}