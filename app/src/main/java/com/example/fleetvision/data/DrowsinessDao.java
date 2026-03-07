package com.example.fleetvision.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DrowsinessDao {
    @Insert
    void insert(DrowsinessRecord record);

    @Query("SELECT * FROM drowsiness_history ORDER BY timestamp DESC")
    LiveData<List<DrowsinessRecord>> getAllRecords();

    @Query("SELECT * FROM drowsiness_history ORDER BY timestamp DESC LIMIT 50")
    List<DrowsinessRecord> getRecentHistory();
}