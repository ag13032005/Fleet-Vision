package com.example.fleetvision.ui.transform;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.fleetvision.DrowsinessHistoryActivity;
import com.example.fleetvision.R;
import com.example.fleetvision.data.AppDatabase;
import com.example.fleetvision.data.DrowsinessRecord;
import com.example.fleetvision.data.User;
import com.example.fleetvision.databinding.FragmentTransformBinding;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransformFragment extends Fragment {

    private FragmentTransformBinding binding;
    private TransformViewModel viewModel;
    private final List<Entry> earEntries = new ArrayList<>();
    private int frameCount = 0;
    private User currentUser;
    private boolean isYawnAlertShowing = false;
    private long lastYawnPopupTime = 0;
    private boolean mouthWasOpen = false;
    private FusedLocationProviderClient fusedLocationClient;

    private int drowsyFrameCount = 0;
    private static final int EMERGENCY_ALERT_THRESHOLD_FRAMES = 5; 
    private long lastSmsSentTime = 0;
    private static final long SMS_COOLDOWN = 60000; // 1 minute cooldown

    private long lastHistorySaveTime = 0;
    private static final long HISTORY_SAVE_COOLDOWN = 10000; // 10 seconds

    private float drowsyThreshold = 0.25f;
    private float yawnThreshold = 0.5f; 
    private static final long YAWN_COOLDOWN = 15000; // 15 seconds

    private final ActivityResultLauncher<String> requestCallPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    makeEmergencyCall();
                } else {
                    Toast.makeText(getContext(), "Call permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> requestSmsPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    sendEmergencySmsWithLocation();
                } else {
                    Toast.makeText(getContext(), "SMS permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTransformBinding.inflate(inflater, container, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TransformViewModel.class);
        
        loadThresholds();

        AppDatabase.getDatabase(requireContext()).userDao().getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                currentUser = user;
                if (binding != null) {
                    binding.tvYawnDetection.setText("Yawn Count: " + user.yawnCount);
                }
            }
        });

        setupGraph();

        viewModel.getEar().observe(getViewLifecycleOwner(), ear -> {
            Float mouthRatio = viewModel.getMouthRatio().getValue();
            updateUI(ear, mouthRatio != null ? mouthRatio : 0f);
        });

        binding.btnEmergencyCall.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                requestCallPermissionLauncher.launch(Manifest.permission.CALL_PHONE);
            } else {
                makeEmergencyCall();
            }
        });
        
        binding.btnRoute.setOnClickListener(v -> openMapsForRestStop());

        binding.btnHistory.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), DrowsinessHistoryActivity.class));
        });
        
        binding.btnAiSuggestion.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "AI analyzing driving behavior...", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadThresholds() {
        if (!isAdded()) return;
        SharedPreferences sharedPreferences = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE);
        drowsyThreshold = sharedPreferences.getFloat("drowsy_threshold", 0.25f);
        yawnThreshold = sharedPreferences.getFloat("yawn_threshold", 0.50f);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadThresholds();
    }

    private void setupGraph() {
        LineDataSet dataSet = new LineDataSet(earEntries, "EAR");
        dataSet.setColor(Color.parseColor("#009688")); 
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setLineWidth(3f);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillAlpha(40);
        dataSet.setFillColor(Color.parseColor("#009688"));

        LineData lineData = new LineData(dataSet);
        binding.earGraph.setData(lineData);
        binding.earGraph.getDescription().setEnabled(false);
        binding.earGraph.getLegend().setEnabled(false);
        binding.earGraph.getXAxis().setEnabled(false);
        
        YAxis leftAxis = binding.earGraph.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setAxisMaximum(1f);
        leftAxis.setGridColor(Color.LTGRAY);
        leftAxis.setTextColor(Color.DKGRAY);
        
        binding.earGraph.getAxisRight().setEnabled(false);
        binding.earGraph.invalidate();
    }

    private void updateUI(float ear, float mouthRatio) {
        if (!isAdded()) return;
        requireActivity().runOnUiThread(() -> {
            if (binding == null) return;
            earEntries.add(new Entry(frameCount++, ear));
            if (earEntries.size() > 50) earEntries.remove(0);
            
            if (binding.earGraph.getData() != null) {
                LineDataSet dataSet = (LineDataSet) binding.earGraph.getData().getDataSetByIndex(0);
                dataSet.setValues(earEntries);
                binding.earGraph.getData().notifyDataChanged();
                binding.earGraph.notifyDataSetChanged();
                binding.earGraph.invalidate();

                binding.tvDrowsinessScore.setText(String.format(Locale.getDefault(), "Drowsiness\nScore %.0f%%", (1 - ear) * 100));

                if (ear < drowsyThreshold) {
                    binding.btnAiSuggestion.setText("AI: Recommendation - Rest");
                    saveDrowsinessHistory(ear, "Rest");
                    handleAgenticAiAlert();
                } else {
                    binding.btnAiSuggestion.setText("AI: Recommendation - Drive");
                    drowsyFrameCount = 0;
                }

                if (mouthRatio > yawnThreshold) {
                    if (!mouthWasOpen) {
                        incrementYawnCount();
                    }
                    mouthWasOpen = true;
                } else {
                    mouthWasOpen = false;
                }
            }
        });
    }

    private void saveDrowsinessHistory(float ear, String status) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastHistorySaveTime > HISTORY_SAVE_COOLDOWN) {
            lastHistorySaveTime = currentTime;
            new Thread(() -> {
                DrowsinessRecord record = new DrowsinessRecord(currentTime, ear, status);
                AppDatabase.getDatabase(requireContext()).drowsinessDao().insert(record);
            }).start();
        }
    }

    private void handleAgenticAiAlert() {
        drowsyFrameCount++;
        if (drowsyFrameCount >= EMERGENCY_ALERT_THRESHOLD_FRAMES) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastSmsSentTime > SMS_COOLDOWN) {
                lastSmsSentTime = currentTime;
                sendEmergencySmsWithLocation();
            }
            drowsyFrameCount = 0; 
        }
    }

    @SuppressWarnings("deprecation")
    private void sendEmergencySmsWithLocation() {
        if (currentUser == null || currentUser.emergencyNumber == null || currentUser.emergencyNumber.isEmpty()) {
            Toast.makeText(getContext(), "No emergency contact saved in profile!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
             return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
            StringBuilder message = new StringBuilder("Emergency Alert from Fleet Vision! Driver is critically drowsy.");
            if (location != null) {
                message.append("\nLive Location: https://www.google.com/maps/search/?api=1&query=")
                        .append(location.getLatitude()).append(",").append(location.getLongitude());
            }
            
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                try {
                    SmsManager smsManager;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        smsManager = requireContext().getSystemService(SmsManager.class);
                    } else {
                        smsManager = SmsManager.getDefault();
                    }
                    if (smsManager != null) {
                        smsManager.sendTextMessage(currentUser.emergencyNumber, null, message.toString(), null, null);
                        Toast.makeText(getContext(), "Emergency SMS sent to " + currentUser.emergencyNumber, Toast.LENGTH_LONG).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(getContext(), "Failed to send SMS: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    e.printStackTrace();
                }
            } else {
                requestSmsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
            }
        });
    }

    private void incrementYawnCount() {
        if (currentUser == null) {
            currentUser = new User();
            currentUser.id = 1;
            currentUser.name = "Driver";
        }
        currentUser.yawnCount++;
        new Thread(() -> {
            AppDatabase.getDatabase(requireContext()).userDao().insert(currentUser);
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.tvYawnDetection.setText("Yawn Count: " + currentUser.yawnCount);
                        showYawnPopup();
                    }
                });
            }
        }).start();
    }

    private void showYawnPopup() {
        long currentTime = System.currentTimeMillis();
        if (!isYawnAlertShowing && (currentTime - lastYawnPopupTime > YAWN_COOLDOWN)) {
            isYawnAlertShowing = true;
            lastYawnPopupTime = currentTime;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Yawn Detected")
                    .setMessage("You've yawned " + currentUser.yawnCount + " times. Feeling tired?")
                    .setPositiveButton("Find Rest", (dialog, which) -> {
                        isYawnAlertShowing = false;
                        openMapsForRestStop();
                    })
                    .setNegativeButton("OK", (dialog, which) -> isYawnAlertShowing = false)
                    .setOnCancelListener(dialog -> isYawnAlertShowing = false)
                    .show();
        }
    }

    private void openMapsForRestStop() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1001);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
            String query = "truck stop rest area parking";
            Uri gmmIntentUri;
            if (location != null) {
                gmmIntentUri = Uri.parse("geo:" + location.getLatitude() + "," + location.getLongitude() + "?q=" + query);
            } else {
                gmmIntentUri = Uri.parse("geo:0,0?q=" + query);
            }
            
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
                startActivity(mapIntent);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openMapsForRestStop();
            }
        }
    }

    private void makeEmergencyCall() {
        if (currentUser != null && currentUser.emergencyNumber != null && !currentUser.emergencyNumber.isEmpty()) {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + currentUser.emergencyNumber));
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(getContext(), "Could not place call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getContext(), "Please set an emergency contact in your profile first.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
