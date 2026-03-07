package com.example.fleetvision.ui.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.example.fleetvision.data.AppDatabase;
import com.example.fleetvision.databinding.FragmentSettingsBinding;

import java.util.Locale;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SharedPreferences sharedPreferences;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        sharedPreferences = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
        
        // Dark Mode
        boolean isDarkMode = sharedPreferences.getBoolean("dark_mode", false);
        binding.switchDarkMode.setChecked(isDarkMode);
        binding.switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("dark_mode", isChecked).apply();
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        // Drowsiness Threshold
        float drowsyThresh = sharedPreferences.getFloat("drowsy_threshold", 0.25f);
        binding.sbDrowsyThreshold.setProgress((int) (drowsyThresh * 100));
        binding.tvDrowsyLabel.setText(String.format(Locale.getDefault(), "Drowsiness Threshold: %.2f", drowsyThresh));
        binding.sbDrowsyThreshold.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float val = progress / 100f;
                binding.tvDrowsyLabel.setText(String.format(Locale.getDefault(), "Drowsiness Threshold: %.2f", val));
                sharedPreferences.edit().putFloat("drowsy_threshold", val).apply();
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Yawning Threshold
        float yawnThresh = sharedPreferences.getFloat("yawn_threshold", 0.50f);
        binding.sbYawnThreshold.setProgress((int) (yawnThresh * 100));
        binding.tvYawnLabel.setText(String.format(Locale.getDefault(), "Yawning Threshold: %.2f", yawnThresh));
        binding.sbYawnThreshold.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float val = progress / 100f;
                binding.tvYawnLabel.setText(String.format(Locale.getDefault(), "Yawning Threshold: %.2f", val));
                sharedPreferences.edit().putFloat("yawn_threshold", val).apply();
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // User Info
        AppDatabase.getDatabase(requireContext()).userDao().getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.tvUserDetails.setText("Name: " + user.name + "\nPhone: " + user.phoneNumber + "\nEmergency: " + user.emergencyNumber);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}