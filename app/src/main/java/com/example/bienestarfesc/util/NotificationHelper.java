package com.example.bienestarfesc.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import androidx.core.app.NotificationCompat;

public class NotificationHelper {
    public static final String CHANNEL_ID = "habitguard_alerts";
    private static int notifId = 1000;

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alertas de límite",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notificaciones cuando alcanzas tu límite diario de uso");
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    public static void sendLimitAlert(Context context, String appName, String timeUsed) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        // CORREGIDO: Se cambió R.drawable.ic_notification por un icono nativo de diálogo/alerta del sistema
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("⏱ Límite diario alcanzado")
                .setContentText(appName + " · " + timeUsed + " de uso hoy")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Has alcanzado tu límite diario en " + appName +
                                ".\nUso actual: " + timeUsed + ". ¡Tómate un descanso!"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        nm.notify(notifId++, builder.build());
    }

    public static void sendDailyReminder(Context context, String totalTime, int alertCount) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        String text = alertCount > 0
                ? "Tiempo total: " + totalTime + " · " + alertCount + " apps superaron su límite"
                : "Tiempo total de pantalla hoy: " + totalTime;

        // CORREGIDO: Se cambió R.drawable.ic_notification por un icono nativo de estadísticas/gráficas del sistema
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("📊 Resumen BienestarFESC")
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        nm.notify(notifId++, builder.build());
    }
}