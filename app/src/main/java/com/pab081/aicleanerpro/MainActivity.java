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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private TextView statusText, logText;
    private Button btnScan, btnClean;
    private List<File> junkFiles = new ArrayList<>();
    private List<File> largeFiles = new ArrayList<>();
    private List<File> duplicateFiles = new ArrayList<>();
    private Map<String, Long> seenFiles = new HashMap<>();
    private long totalJunkBytes = 0, totalLargeBytes = 0;
    private int totalScannedFiles = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statusText = findViewById(R.id.statusText);
        logText = findViewById(R.id.logText);
        btnScan = findViewById(R.id.btnScan);
        btnClean = findViewById(R.id.btnClean);

        btnScan.setOnClickListener(v -> {
            if (checkStoragePermission()) startSmartAIScan();
            else requestStoragePermission();
        });
        btnClean.setOnClickListener(v -> cleanJunk());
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
        totalJunkBytes = 0; totalLargeBytes = 0; totalScannedFiles = 0;
        btnClean.setEnabled(false);
        statusText.setText("🤖 Smart AI विश्लेषण कर रहा है...");
        analyzeStorageWithAI(Environment.getExternalStorageDirectory());

        int score = Math.max(10, 100 - Math.min(35, junkFiles.size() * 2) - Math.min(30, duplicateFiles.size() * 3) - Math.min(25, largeFiles.size() * 5));
        double junkMB = totalJunkBytes / (1024.0 * 1024.0);
        double largeMB = totalLargeBytes / (1024.0 * 1024.0);
        statusText.setText(String.format("🧠 AI Health Score: %d/100 | जंक: %.2f MB", score, junkMB));

        StringBuilder r = new StringBuilder("=== 🤖 AI स्मार्ट स्टोरेज रिपोर्ट ===\n");
        r.append("• जांची गई फाइलें: ").append(totalScannedFiles).append("\n• हेल्थ स्कोर: ").append(score).append("/100\n\n💡 AI सुझाव:\n");
        if (junkFiles.isEmpty() && largeFiles.isEmpty() && duplicateFiles.isEmpty()) r.append("✅ फोन बिल्कुल साफ है!\n");
        if (!junkFiles.isEmpty()) r.append("1. जंक आइटम (").append(junkFiles.size()).append("): 'Clean Junk' से हटाएं।\n");
        if (!duplicateFiles.isEmpty()) r.append("2. डुप्लीकेट फाइलें (").append(duplicateFiles.size()).append("): एक ही फाइल की कई कॉपी मिली हैं।\n");
        if (!largeFiles.isEmpty()) r.append(String.format("3. भारी फाइलें (%.1f MB): 50MB+ फाइलें जगह घेर रही हैं।\n", largeMB));

        r.append("\n--- सूची ---\n");
        for (File f : junkFiles) r.append("🗑️ [जंक] ").append(f.getName()).append("\n");
        for (File f : duplicateFiles) r.append("👯 [डुप्लीकेट] ").append(f.getName()).append("\n");
        for (File f : largeFiles) r.append(String.format("📦 [बड़ी फाइल - %.1f MB] %s\n", f.length() / (1024.0 * 1024.0), f.getName()));

        logText.setText(r.toString());
        if (!junkFiles.isEmpty()) btnClean.setEnabled(true);
    }

    private void analyzeStorageWithAI(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.getName().startsWith(".")) continue;
            if (file.isDirectory()) {
                File[] inner = file.listFiles();
                if (inner != null && inner.length == 0) junkFiles.add(file);
                else analyzeStorageWithAI(file);
            } else {
                totalScannedFiles++;
                String name = file.getName().toLowerCase();
                long size = file.length();
                if (name.endsWith(".tmp") || name.endsWith(".log") || name.endsWith(".bak") || size == 0) {
                    junkFiles.add(file); totalJunkBytes += size;
                } else {
                    if (size > 50L * 1024 * 1024) { largeFiles.add(file); totalLargeBytes += size; }
                    String base = name.replaceAll("\\s*\\(\\d+\\)", "").replace("-copy", "");
                    if (seenFiles.containsKey(base) && seenFiles.get(base) == size && size > 10240) duplicateFiles.add(file);
                    else seenFiles.put(base, size);
                }
            }
        }
    }

    private void cleanJunk() {
        int del = 0;
        for (File f : junkFiles) if (f.delete()) del++;
        statusText.setText("✅ सफाई पूरी! " + del + " आइटम हटाए गए।");
        logText.setText("🧠 AI अपडेट: सभी जंक फाइलें साफ़ कर दी गई हैं।");
        junkFiles.clear(); totalJunkBytes = 0; btnClean.setEnabled(false);
    }
}
