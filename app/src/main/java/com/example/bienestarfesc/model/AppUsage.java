package com.example.bienestarfesc.model;

public class AppUsage {
    private String packageName;
    private String appName;
    private long totalTimeInForeground; // milliseconds
    private int launchCount;
    private long limitMillis; // 0 = no limit
    private String iconBase64;

    public AppUsage(String packageName, String appName, long totalTimeInForeground, int launchCount) {
        this.packageName = packageName;
        this.appName = appName;
        this.totalTimeInForeground = totalTimeInForeground;
        this.launchCount = launchCount;
        this.limitMillis = 0;
    }

    public String getPackageName() { return packageName; }
    public String getAppName() { return appName; }
    public long getTotalTimeInForeground() { return totalTimeInForeground; }
    public int getLaunchCount() { return launchCount; }
    public long getLimitMillis() { return limitMillis; }
    public void setLimitMillis(long limitMillis) { this.limitMillis = limitMillis; }
    public String getIconBase64() { return iconBase64; }
    public void setIconBase64(String iconBase64) { this.iconBase64 = iconBase64; }

    public boolean isOverLimit() {
        return limitMillis > 0 && totalTimeInForeground >= limitMillis;
    }

    public String getFormattedTime() {
        long totalSeconds = totalTimeInForeground / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) return String.format("%dh %02dm %02ds", hours, minutes, seconds);
        if (minutes > 0) return String.format("%dm %02ds", minutes, seconds);
        return String.format("%ds", seconds);
    }
}