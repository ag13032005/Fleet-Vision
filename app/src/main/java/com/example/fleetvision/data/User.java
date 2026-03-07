package com.example.fleetvision.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "user_profile")
public class User {
    @PrimaryKey
    public int id = 1; 
    public String name;
    public int age;
    public String phoneNumber;
    public String emergencyNumber;
    public String profileImageUri; 
    public int yawnCount = 0; 

    public User() {
    }

    public User(String name, int age, String phoneNumber, String emergencyNumber, String profileImageUri) {
        this.name = name;
        this.age = age;
        this.phoneNumber = phoneNumber;
        this.emergencyNumber = emergencyNumber;
        this.profileImageUri = profileImageUri;
    }
}