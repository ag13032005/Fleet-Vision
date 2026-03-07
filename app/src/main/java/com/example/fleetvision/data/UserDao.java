package com.example.fleetvision.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(User user);

    @Update
    void update(User user);

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    LiveData<User> getUser();

    @Query("SELECT COUNT(*) FROM user_profile")
    int getUserCount();
}