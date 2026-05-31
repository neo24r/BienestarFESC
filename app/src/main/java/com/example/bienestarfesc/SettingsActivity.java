package com.example.bienestarfesc;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

// IMPORTS ESTRUCTURADOS: Apuntando a tus nuevos paquetes limpios
import com.example.bienestarfesc.db.AppDatabase;
import com.example.bienestarfesc.util.UsageHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        TextView tvPermStatus = findViewById(R.id.tv_perm_status);
        TextView btnGrantPerm = findViewById(R.id.btn_grant_perm);
        Switch swDarkMode = findViewById(R.id.sw_dark_mode);
        TextView btnResetNotifs = findViewById(R.id.btn_reset_notifs);
        TextView btnClearLimits = findViewById(R.id.btn_clear_limits);

        // Estado del permiso reflejado dinámicamente
        boolean hasPerm = UsageHelper.hasUsagePermission(this);
        if (tvPermStatus != null) {
            tvPermStatus.setText(hasPerm ? "✓ Permiso concedido" : "✗ Sin permiso de uso");
            tvPermStatus.setTextColor(hasPerm ? 0xFF0F6E56 : 0xFFA32D2D);
        }

        if (btnGrantPerm != null) {
            btnGrantPerm.setOnClickListener(v -> UsageHelper.openUsageSettings(this));
        }

        // Interruptor del Modo Oscuro persistente en SharedPreferences
        android.content.SharedPreferences prefs = getSharedPreferences("habitguard_prefs", MODE_PRIVATE);
        boolean darkMode = prefs.getBoolean("dark_mode", false);
        if (swDarkMode != null) {
            swDarkMode.setChecked(darkMode);
            swDarkMode.setOnCheckedChangeListener((btn, checked) -> {
                prefs.edit().putBoolean("dark_mode", checked).apply();
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                        checked ? androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                                : androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
                );
            });
        }

        // CORREGIDO: Ejecución en segundo plano para no colapsar el hilo de la UI
        if (btnResetNotifs != null) {
            btnResetNotifs.setOnClickListener(v -> {
                new Thread(() -> {
                    AppDatabase.getInstance(this).appLimitDao().resetNotifications();
                    runOnUiThread(() -> Toast.makeText(this, "Notificaciones reiniciadas", Toast.LENGTH_SHORT).show());
                }).start();
            });
        }

        if (btnClearLimits != null) {
            btnClearLimits.setOnClickListener(v ->
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Borrar todos los límites")
                            .setMessage("¿Seguro que deseas eliminar todos los límites configurados?")
                            .setPositiveButton("Borrar", (d, w) -> {
                                // Limpieza masiva iterativa asíncrona
                                new Thread(() -> {
                                    AppDatabase.getInstance(this).appLimitDao().getAllLimits()
                                            .forEach(l -> AppDatabase.getInstance(this).appLimitDao().deleteLimit(l.packageName));
                                    runOnUiThread(() -> Toast.makeText(this, "Límites eliminados", Toast.LENGTH_SHORT).show());
                                }).start();
                            })
                            .setNegativeButton("Cancelar", null)
                            .show()
            );
        }

        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Sincroniza visualmente que la pestaña actual de la barra esté marcada
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_settings);
        }
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav == null) return;

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Intent intent = null;

            // Estructura de navegación unificada instantánea sin desvíos
            if (id == R.id.nav_ranking) {
                intent = new Intent(this, MainActivity.class);
            } else if (id == R.id.nav_stats) {
                intent = new Intent(this, StatsActivity.class);
            } else if (id == R.id.nav_alerts) {
                intent = new Intent(this, AlertsActivity.class);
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