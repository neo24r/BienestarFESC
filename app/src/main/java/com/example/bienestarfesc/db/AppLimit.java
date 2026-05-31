package com.example.bienestarfesc.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "app_limits")
public class AppLimit {
    @PrimaryKey
    @NonNull
    public String packageName;
    public String appName;
    public long limitMillis;
    public boolean notified;

    public AppLimit(@NonNull String packageName, String appName, long limitMillis) {
        this.packageName = packageName;
        this.appName = appName;
        this.limitMillis = limitMillis;
        this.notified = false;
    }
}