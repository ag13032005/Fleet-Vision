package com.example.fleetvision;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.Menu;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import com.example.fleetvision.ui.transform.TransformViewModel;
import com.google.android.material.navigation.NavigationView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fleetvision.databinding.ActivityMainBinding;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.face.FaceLandmark;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@androidx.annotation.OptIn(markerClass = androidx.camera.core.ExperimentalGetImage.class)
public class MainActivity extends AppCompatActivity {

    private AppBarConfiguration mAppBarConfiguration;
    private ActivityMainBinding binding;
    private ExecutorService cameraExecutor;
    private FaceDetector detector;
    private TransformViewModel transformViewModel;
    private ToneGenerator toneGenerator;
    private long lastBuzzerTime = 0;
    private int drowsyFrameCount = 0;
    private static final int PERMISSION_CODE = 100;
    
    private float drowsyThreshold = 0.25f;
    private static final int DROWSY_FRAME_THRESHOLD = 5; // Reduced to 5 frames for immediate response

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences sharedPreferences = getSharedPreferences("settings", Context.MODE_PRIVATE);
        boolean isDarkMode = sharedPreferences.getBoolean("dark_mode", false);
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        
        drowsyThreshold = sharedPreferences.getFloat("drowsy_threshold", 0.25f);

        super.onCreate(savedInstanceState);

        // Keep screen on
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.appBarMain.toolbar);
        
        transformViewModel = new ViewModelProvider(this).get(TransformViewModel.class);
        // Using STREAM_ALARM and maximum volume (100) for the buzzer
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        } catch (Exception e) {
            e.printStackTrace();
            // Fallback to notification stream if alarm fails
            toneGenerator = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100);
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment_content_main);
        assert navHostFragment != null;
        NavController navController = navHostFragment.getNavController();

        NavigationView navigationView = binding.navView;
        if (navigationView != null) {
            mAppBarConfiguration = new AppBarConfiguration.Builder(
                    R.id.nav_transform, R.id.nav_reflow, R.id.nav_slideshow, R.id.nav_settings)
                    .setOpenableLayout(binding.drawerLayout)
                    .build();
            NavigationUI.setupActionBarWithNavController(this, navController, mAppBarConfiguration);
            NavigationUI.setupWithNavController(navigationView, navController);
            
            navigationView.setNavigationItemSelectedListener(item -> {
                if (item.getItemId() == R.id.nav_slideshow) {
                     startActivity(new Intent(this, ProfileActivity.class));
                     binding.drawerLayout.closeDrawers();
                     return true;
                }
                boolean handled = NavigationUI.onNavDestinationSelected(item, navController);
                if (handled) binding.drawerLayout.closeDrawers();
                return handled;
            });
        }

        cameraExecutor = Executors.newSingleThreadExecutor();
        checkPermissions();

        binding.appBarMain.contentMain.fabCameraToggle.setOnClickListener(v -> {
            View preview = binding.appBarMain.contentMain.globalPreviewView;
            View overlay = binding.appBarMain.contentMain.faceOverlayView;
            View fragmentContainer = binding.appBarMain.contentMain.navHostFragmentContentMain;
            if (preview.getVisibility() == View.VISIBLE) {
                preview.setVisibility(View.INVISIBLE);
                overlay.setVisibility(View.INVISIBLE);
                fragmentContainer.setVisibility(View.VISIBLE);
                if (getSupportActionBar() != null) getSupportActionBar().show();
            } else {
                preview.setVisibility(View.VISIBLE);
                overlay.setVisibility(View.VISIBLE);
                fragmentContainer.setVisibility(View.GONE);
                if (getSupportActionBar() != null) getSupportActionBar().hide();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences sharedPreferences = getSharedPreferences("settings", Context.MODE_PRIVATE);
        drowsyThreshold = sharedPreferences.getFloat("drowsy_threshold", 0.25f);
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_CODE);
        } else {
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build();
        detector = FaceDetection.getClient(options);
    }

    private void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                .build();

        preview.setSurfaceProvider(binding.appBarMain.contentMain.globalPreviewView.getSurfaceProvider());

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(cameraExecutor, image -> {
            analyzeImage(image);
        });

        try {
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void analyzeImage(ImageProxy imageProxy) {
        if (imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
        InputImage image = InputImage.fromMediaImage(imageProxy.getImage(), rotationDegrees);

        detector.process(image)
                .addOnSuccessListener(faces -> {
                    if (binding.appBarMain.contentMain.faceOverlayView.getVisibility() == View.VISIBLE) {
                        binding.appBarMain.contentMain.faceOverlayView.setFaces(faces, imageProxy.getWidth(), imageProxy.getHeight());
                    }
                    
                    if (faces.isEmpty()) {
                        drowsyFrameCount = 0;
                    }

                    for (Face face : faces) {
                        float leftEyeOpen = face.getLeftEyeOpenProbability() != null ? face.getLeftEyeOpenProbability() : 1.0f;
                        float rightEyeOpen = face.getRightEyeOpenProbability() != null ? face.getRightEyeOpenProbability() : 1.0f;
                        float ear = (leftEyeOpen + rightEyeOpen) / 2.0f;

                        float mouthRatio = calculateMouthOpening(face);
                        
                        transformViewModel.setEar(ear);
                        transformViewModel.setMouthRatio(mouthRatio);

                        checkDrowsiness(ear);
                    }
                })
                .addOnCompleteListener(task -> imageProxy.close());
    }

    private void checkDrowsiness(float ear) {
        if (ear < drowsyThreshold) {
            drowsyFrameCount++;
            if (drowsyFrameCount >= DROWSY_FRAME_THRESHOLD) {
                playBuzzer();
            }
        } else {
            drowsyFrameCount = 0;
        }
    }

    private void playBuzzer() {
        long currentTime = System.currentTimeMillis();
        // Play an alert tone every 800ms while eyes are detected as closed
        if (currentTime - lastBuzzerTime > 800) {
            if (toneGenerator != null) {
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400);
            }
            lastBuzzerTime = currentTime;
        }
    }

    private float calculateMouthOpening(Face face) {
        FaceLandmark left = face.getLandmark(FaceLandmark.MOUTH_LEFT);
        FaceLandmark right = face.getLandmark(FaceLandmark.MOUTH_RIGHT);
        FaceLandmark bottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM);
        FaceLandmark nose = face.getLandmark(FaceLandmark.NOSE_BASE);

        if (left != null && right != null && bottom != null && nose != null) {
            float mouthWidth = (float) Math.hypot(left.getPosition().x - right.getPosition().x, left.getPosition().y - right.getPosition().y);
            float noseToBottom = (float) Math.hypot(nose.getPosition().x - bottom.getPosition().x, nose.getPosition().y - bottom.getPosition().y);
            return (noseToBottom / mouthWidth) * 2.0f;
        }
        return 0f;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.overflow, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment_content_main);
            if (navHostFragment != null) {
                navHostFragment.getNavController().navigate(R.id.nav_settings);
            }
            return true;
        } else if (id == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
        return NavigationUI.navigateUp(navController, mAppBarConfiguration)
                || super.onSupportNavigateUp();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (detector != null) detector.close();
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}