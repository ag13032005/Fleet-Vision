package com.example.fleetvision.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "drowsiness_history")
public class DrowsinessRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public long timestamp;
    public float earValue;
    public String status;

    public DrowsinessRecord(long timestamp, float earValue, String status) {
        this.timestamp = timestamp;
        this.earValue = earValue;
        this.status = status;
    }
}