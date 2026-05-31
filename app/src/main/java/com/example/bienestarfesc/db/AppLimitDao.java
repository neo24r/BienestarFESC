package com.example.bienestarfesc.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AppLimitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(AppLimit limit);

    @Query("SELECT * FROM app_limits")
    List<AppLimit> getAllLimits();

    @Query("SELECT * FROM app_limits WHERE packageName = :pkg LIMIT 1")
    AppLimit getLimitForPackage(String pkg);

    @Query("DELETE FROM app_limits WHERE packageName = :pkg")
    void deleteLimit(String pkg);

    @Update
    void update(AppLimit limit);

    @Query("UPDATE app_limits SET notified = 0")
    void resetNotifications();
}
