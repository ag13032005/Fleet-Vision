package com.example.fleetvision;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.fleetvision.data.AppDatabase;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        new Thread(() -> {
            AppDatabase db = AppDatabase.getDatabase(this);
            int count = db.userDao().getUserCount();
            runOnUiThread(() -> {
                if (count > 0) {
                    startActivity(new Intent(this, MainActivity.class));
                } else {
                    startActivity(new Intent(this, ProfileActivity.class));
                }
                finish();
            });
        }).start();
    }
}