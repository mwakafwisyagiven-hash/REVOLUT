package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import java.util.Random;

public class ITOperationActivity extends AppCompatActivity {

    private TextView statUptime, statLatency, statLoad, tvLogs;
    private android.widget.ScrollView logScrollView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_it_operation);

        statUptime = findViewById(R.id.it_stat_uptime);
        statLatency = findViewById(R.id.it_stat_latency);
        statLoad = findViewById(R.id.it_stat_load);
        tvLogs = findViewById(R.id.it_live_logs);
        logScrollView = findViewById(R.id.logScrollView);

        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            startActivity(new Intent(ITOperationActivity.this, LoginActivity.class));
            finish();
        });

        setupDashboardActions();
        startLiveMonitoring();
        startLogSimulation();
    }

    private void startLiveMonitoring() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                // Simulate fluctuating latency and load
                int latency = 10 + random.nextInt(15);
                int load = 5 + random.nextInt(20);
                
                statLatency.setText(latency + "ms");
                statLoad.setText(load + "%");
                
                // Color coding for load
                if (load > 20) statLoad.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                else statLoad.setTextColor(0xFFF59E0B);

                handler.postDelayed(this, 3000);
            }
        }, 3000);
    }

    private void startLogSimulation() {
        String[] events = {
            "[AUTH] User login attempt: SUCCESS",
            "[DB] Query optimized (3ms)",
            "[NET] Load balancer redirected 140 req",
            "[SEC] SSL handshake verified",
            "[API] Exchange rate sync complete",
            "[SYS] Periodic cleanup: 24MB freed"
        };

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                String newLog = events[random.nextInt(events.length)];
                tvLogs.append("\n" + newLog);
                logScrollView.post(() -> logScrollView.fullScroll(android.view.View.FOCUS_DOWN));
                handler.postDelayed(this, 4000 + random.nextInt(4000));
            }
        }, 2000);
    }

    private void setupDashboardActions() {
        CardView cardAppHealth = findViewById(R.id.cardAppHealth);
        CardView cardSecurity = findViewById(R.id.cardSecurity);
        CardView cardManageTX = findViewById(R.id.cardManageTX);
        CardView cardNetwork = findViewById(R.id.cardNetwork);
        CardView cardBackup = findViewById(R.id.cardBackup);
        CardView cardLogs = findViewById(R.id.cardLogs);

        cardAppHealth.setOnClickListener(v -> 
            showStatusDialog("System Health", "All primary and secondary clusters are operational.\n\nStatus: Healthy\nNodes: 12 Active"));
        
        cardSecurity.setOnClickListener(v -> 
            showStatusDialog("Security Firewall", "Real-time threat detection active.\n\nLast Scan: 5 mins ago\nThreats: 0 detected\nFirewall: LEVEL 5"));
        
        cardManageTX.setOnClickListener(v -> 
            showStatusDialog("Transaction Monitoring", "System is processing transactions in real-time.\n\nTPS: 450/sec\nSuccess Rate: 99.8%"));
        
        cardNetwork.setOnClickListener(v -> 
            showStatusDialog("Global Network", "Traffic routing optimized for low latency.\n\nMain: London (AWS)\nRelay: Singapore\nBandwidth: 1.2 Gbps"));
        
        cardBackup.setOnClickListener(v -> 
            performBackup());
        
        cardLogs.setOnClickListener(v -> 
            Toast.makeText(this, "Fetching real-time encrypted logs...", Toast.LENGTH_SHORT).show());
    }

    private void showStatusDialog(String title, String message) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show();
    }

    private void performBackup() {
        com.google.android.material.progressindicator.LinearProgressIndicator progress = new com.google.android.material.progressindicator.LinearProgressIndicator(this);
        progress.setIndeterminate(true);
        progress.setPadding(40, 40, 40, 40);

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("System Backup")
            .setMessage("Syncing encrypted databases to cold storage...")
            .setView(progress)
            .setCancelable(false)
            .create();
        
        dialog.show();

        handler.postDelayed(() -> {
            dialog.dismiss();
            Toast.makeText(this, "Cloud Backup Completed Successfully", Toast.LENGTH_LONG).show();
        }, 2500);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
