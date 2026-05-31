package com.example.bienestarfesc.util;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import com.example.bienestarfesc.model.AppUsage;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class UsageHelper {

    public static boolean hasUsagePermission(Context context) {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.getPackageName()
        );
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public static void openUsageSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        context.startActivity(intent);
    }

    /**
     * Mantiene la compatibilidad con MainActivity cargando por defecto el rango diario.
     */
    public static List<AppUsage> getTodayUsage(Context context) {
        return getUsageByRange(context, android.app.usage.UsageStatsManager.INTERVAL_DAILY);
    }

    /**
     * NUEVO: Consulta y unifica estadísticas de uso basadas en un intervalo específico (Día, Semana, Mes, Año).
     */
    public static List<AppUsage> getUsageByRange(Context context, int intervalRange) {
        List<AppUsage> result = new ArrayList<>();
        UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return result;

        Calendar cal = Calendar.getInstance();
        long endTime = System.currentTimeMillis();

        // Configuración dinámica del rango hacia atrás en el calendario
        if (intervalRange == android.app.usage.UsageStatsManager.INTERVAL_WEEKLY) {
            cal.add(Calendar.DAY_OF_YEAR, -7);
        } else if (intervalRange == android.app.usage.UsageStatsManager.INTERVAL_MONTHLY) {
            cal.add(Calendar.DAY_OF_YEAR, -30);
        } else if (intervalRange == android.app.usage.UsageStatsManager.INTERVAL_YEARLY) {
            cal.add(Calendar.DAY_OF_YEAR, -365);
        } else {
            // Por defecto: Hoy desde las 00:00 del horario local
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
        }
        long startTime = cal.getTimeInMillis();

        Map<String, UsageStats> statsMap = usm.queryAndAggregateUsageStats(startTime, endTime);
        PackageManager pm = context.getPackageManager();

        for (Map.Entry<String, UsageStats> entry : statsMap.entrySet()) {
            UsageStats stats = entry.getValue();

            // Filtros de control: omitir si tiene menos de 1 segundo o es nuestra propia app
            if (stats.getTotalTimeInForeground() < 1000) continue;
            if (stats.getPackageName().equals(context.getPackageName())) continue;

            try {
                ApplicationInfo ai = pm.getApplicationInfo(stats.getPackageName(), 0);

                // FILTRO DE LANZAMIENTO: Solo permite apps comerciales/visibles (YouTube, Instagram, etc.)
                if (pm.getLaunchIntentForPackage(stats.getPackageName()) == null) {
                    continue;
                }

                String appName = pm.getApplicationLabel(ai).toString();

                AppUsage usage = new AppUsage(
                        stats.getPackageName(),
                        appName,
                        stats.getTotalTimeInForeground(),
                        0
                );
                result.add(usage);
            } catch (PackageManager.NameNotFoundException ignored) {}
        }

        // Ordenar la lista resultante de mayor a menor tiempo en primer plano
        Collections.sort(result, (a, b) ->
                Long.compare(b.getTotalTimeInForeground(), a.getTotalTimeInForeground()));
        return result;
    }

    public static long getTotalScreenTime(List<AppUsage> list) {
        long total = 0;
        if (list == null) return total;
        for (AppUsage u : list) total += u.getTotalTimeInForeground();
        return total;
    }

    public static String formatMillis(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) return String.format("%dh %02dm", hours, minutes);
        if (minutes > 0) return String.format("%dm %02ds", minutes, seconds);
        return String.format("%ds", seconds);
    }
}