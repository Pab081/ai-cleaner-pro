package com.pab081.aicleanerpro;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private TextView statusText, logText;
    private Button btnScan, btnClean, btnCleanDup;
    private List<File> junkFiles = new ArrayList<>();
    private List<File> largeFiles = new ArrayList<>();
    private List<File> duplicateFiles = new ArrayList<>();
    private Map<String, Long> seenFiles = new HashMap<>();
    private long totalJunkBytes = 0, totalLargeBytes = 0, totalDupBytes = 0;
    private int totalScannedFiles = 0;

    private static final Set<String> PROTECTED_FOLDERS = new HashSet<>(Arrays.asList(
            "download", "dcim", "pictures", "music", "documents", "movies", "alarms", "notifications", "ringtones", "podcasts"
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statusText = findViewById(R.id.statusText);
        logText = findViewById(R.id.logText);
        btnScan = findViewById(R.id.btnScan);
        btnClean = findViewById(R.id.btnClean);
        btnCleanDup = findViewById(R.id.btnCleanDup);

        btnScan.setOnClickListener(v -> {
            if (checkStoragePermission()) startSmartAIScan();
            else requestStoragePermission();
        });
        btnClean.setOnClickListener(v -> cleanList(junkFiles, btnClean, "जंक आइटम"));
        btnCleanDup.setOnClickListener(v -> cleanList(duplicateFiles, btnCleanDup, "डुप्लीकेट फाइलें"));
    }

    private boolean checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return Environment.isExternalStorageManager();
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestStoragePermission() {
        Toast.makeText(this, "कृपया स्टोरेज की अनुमति दें", Toast.LENGTH_LONG).show();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, 101);
        }
    }

    private void startSmartAIScan() {
        junkFiles.clear(); largeFiles.clear(); duplicateFiles.clear(); seenFiles.clear();
        totalJunkBytes = 0; totalLargeBytes = 0; totalDupBytes = 0; totalScannedFiles = 0;
        btnClean.setEnabled(false); btnCleanDup.setEnabled(false);
        statusText.setText("🤖 Smart AI विश्लेषण कर रहा है...");

        File root = Environment.getExternalStorageDirectory();
        analyzeStorageWithAI(root, true);

        int score = Math.max(10, 100 - Math.min(35, junkFiles.size() * 2) - Math.min(30, duplicateFiles.size() * 2) - Math.min(25, largeFiles.size() * 4));
        double junkMB = totalJunkBytes / (1024.0 * 1024.0);
        double dupMB = totalDupBytes / (1024.0 * 1024.0);
        double largeMB = totalLargeBytes / (1024.0 * 1024.0);
        statusText.setText(String.format("🧠 AI Health Score: %d/100 | बचत: %.1f MB", score, junkMB + dupMB));

        StringBuilder r = new StringBuilder("=== 🛡️ AI स्मार्ट स्टोरेज रिपोर्ट v2.0 ===\n");
        r.append("• जांची गई फाइलें: ").append(totalScannedFiles).append("\n• AI हेल्थ स्कोर: ").append(score).append("/100\n\n💡 AI सुझाव:\n");
        if (junkFiles.isEmpty() && largeFiles.isEmpty() && duplicateFiles.isEmpty()) r.append("✅ फोन बिल्कुल साफ है!\n");
        if (!junkFiles.isEmpty()) r.append("1. सुरक्षित जंक (").append(junkFiles.size()).append("): 'Clean Junk' से हटाएं (मुख्य फ़ोल्डर सुरक्षित हैं)।\n");
        if (!duplicateFiles.isEmpty()) r.append(String.format("2. डुप्लीकेट फाइलें (%d - %.1f MB): 'Clean Duplicates' से खाली करें।\n", duplicateFiles.size(), dupMB));
        if (!largeFiles.isEmpty()) r.append(String.format("3. भारी फाइलें (%.1f MB): 50MB+ वीडियो/फाइलें जगह घेर रही हैं।\n", largeMB));

        r.append("\n--- विस्तृत सूची ---\n");
        for (File f : junkFiles) r.append("🗑️ [जंक] ").append(f.getName()).append("\n");
        for (File f : duplicateFiles) r.append("👯 [डुप्लीकेट] ").append(f.getName()).append("\n");
        for (File f : largeFiles) r.append(String.format("📦 [बड़ी फाइल - %.1f MB] %s\n", f.length() / (1024.0 * 1024.0), f.getName()));

        logText.setText(r.toString());
        if (!junkFiles.isEmpty()) btnClean.setEnabled(true);
        if (!duplicateFiles.isEmpty()) btnCleanDup.setEnabled(true);
    }

    private void analyzeStorageWithAI(File dir, boolean isRootLevel) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            String nameLower = file.getName().toLowerCase();
            if (nameLower.startsWith(".") || nameLower.equals("android")) continue;
            if (file.isDirectory()) {
                File[] inner = file.listFiles();
                if (inner != null && inner.length == 0) {
                    if (!(isRootLevel && PROTECTED_FOLDERS.contains(nameLower))) {
                        junkFiles.add(file);
                    }
                } else {
                    analyzeStorageWithAI(file, false);
                }
            } else {
                totalScannedFiles++;
                long size = file.length();
                if (nameLower.endsWith(".tmp") || nameLower.endsWith(".log") || nameLower.endsWith(".bak") || size == 0) {
                    junkFiles.add(file); totalJunkBytes += size;
                } else {
                    if (size > 50L * 1024 * 1024) { largeFiles.add(file); totalLargeBytes += size; }
                    String base = nameLower.replaceAll("\\s*\\(\\d+\\)", "").replace("-copy", "");
                    if (seenFiles.containsKey(base) && seenFiles.get(base) == size && size > 10240) {
                        duplicateFiles.add(file); totalDupBytes += size;
                    } else {
                        seenFiles.put(base, size);
                    }
                }
            }
        }
    }

    private void cleanList(List<File> targetList, Button btn, String label) {
        int del = 0;
        for (File f : targetList) if (f.delete()) del++;
        statusText.setText("✅ सफाई पूरी! " + del + " " + label + " हटाए गए।");
        Toast.makeText(this, del + " " + label + " सुरक्षित रूप से हटाए गए", Toast.LENGTH_SHORT).show();
        targetList.clear();
        btn.setEnabled(false);
    }
}
