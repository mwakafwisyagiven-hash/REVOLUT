package com.example.revolut;

import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class BlockerPanelActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocker_panel);

        setupCommandConsole();

        setupCard(R.id.card_spam_control, "Spam Control", R.drawable.ic_news, "Active");
        setupCard(R.id.card_security_protection, "Security Shield", R.drawable.ic_lock, "Protected");
        setupCard(R.id.card_parental_control, "Parental Lock", R.drawable.ic_lock, "Locked");
        setupCard(R.id.card_account_mgmt, "Account Vault", R.drawable.ic_profile, "Manage");
        setupCard(R.id.card_app_usage, "Usage Limit", R.drawable.ic_report, "Monitoring");
        setupCard(R.id.card_location_control, "Region Guard", R.drawable.ic_currencies, "Global");
        setupCard(R.id.card_fraud_prevention, "Fraud Alert", R.drawable.ic_lock, "Scanning");
        setupCard(R.id.card_performance_control, "System Boost", R.drawable.ic_savings, "Optimized");
    }

    private void setupCommandConsole() {
        TextView txtOutput = findViewById(R.id.txt_cmd_output);
        EditText inputCmd = findViewById(R.id.input_manual_cmd);
        ImageButton btnSend = findViewById(R.id.btn_send_cmd);

        if (txtOutput == null || inputCmd == null || btnSend == null) return;

        txtOutput.setMovementMethod(new ScrollingMovementMethod());

        btnSend.setOnClickListener(v -> {
            String cmd = inputCmd.getText().toString().trim().toLowerCase();
            if (cmd.isEmpty()) return;

            inputCmd.setText("");
            processCommand(cmd, txtOutput);
        });
    }

    private void processCommand(String cmd, TextView output) {
        StringBuilder response = new StringBuilder();
        response.append("\n> ").append(cmd.toUpperCase()).append("\n");

        switch (cmd) {
            case "sys_status":
                response.append("[INFO] CPU: 12% | RAM: 450MB/2GB\n[INFO] Shield: ACTIVE\n[INFO] Uptime: 48:12:05");
                break;
            case "net_trace":
                response.append("[TRACE] Scanning ports...\n[ALERT] 3 Active connections found\n[INFO] Connection stable.");
                break;
            case "scan_threats":
                response.append("[SCAN] Initializing deep scan...\n[OK] No malware found.\n[OK] 0 Vulnerabilities.");
                break;
            case "block_ip":
                response.append("[SEC] IP 192.168.1.105 added to BLACKLIST.\n[SEC] Traffic dropped.");
                break;
            case "firewall_on":
                response.append("[FIREWALL] LEVEL 10 PROTECTION ENABLED.\n[FIREWALL] Strict Mode: ON");
                break;
            case "log_access":
                response.append("[LOG] 14:02: Admin Login Success\n[LOG] 14:45: Failed attempt (IP: 10.0.0.5)\n[LOG] 15:10: Sys-Check OK");
                break;
            case "kill_proc":
                response.append("[PROC] Scanning processes...\n[OK] Terminated: 'hidden_tracker.sh'\n[OK] Memory freed.");
                break;
            case "secure_vault":
                response.append("[VAULT] Encryption: AES-256\n[VAULT] STATUS: LOCKED\n[VAULT] All keys rotated.");
                break;
            case "ping_server":
                response.append("[PING] Security-Srv-01: 45ms\n[PING] Security-Srv-02: 120ms\n[OK] Servers Online.");
                break;
            case "track_attacker":
                response.append("[TRACK] Last Attack Attempt: 5 mins ago\n[TRACK] Origin: VPN_SERVER_EST\n[TRACK] Target: PORT 443");
                break;
            case "all_users":
                AdminManagementManager userMgr = AdminManagementManager.getInstance(this);
                List<User> allUsers = userMgr.getAllUsers();
                response.append("[USERS] Total Registered: ").append(allUsers.size()).append("\n");
                for (User u : allUsers) {
                    response.append("- ").append(u.getUsername()).append(" (").append(u.getRole()).append(")\n");
                }
                break;
            case "net_perf":
                response.append("[PERF] Latency: 12ms | Jitter: 2ms\n[PERF] DL: 45.2 Mbps | UL: 12.8 Mbps\n[INFO] Status: OPTIMAL");
                break;
            case "all_trans":
                response.append("[TX] ID_9812: 50,000 TZS (Success)\n[TX] ID_9813: 12,500 TZS (Success)\n[TX] ID_9814: 3,000 TZS (Pending)");
                break;
            case "sys_crashes":
                response.append("[CRASH] Log: No fatal crashes detected.\n[WARN] Minor overflow in 'SyncManager' - HANDLED.");
                break;
            case "verify_user":
                AdminManagementManager verifyMgr = AdminManagementManager.getInstance(this);
                List<User> verifyList = verifyMgr.getAllUsers();
                response.append("[VERIFY] Starting deep identity check...\n");
                if (verifyList.isEmpty()) {
                    response.append("[WARN] No users found in database.\n");
                } else {
                    for (User u : verifyList) {
                        response.append("[ID] NAME: ").append(u.getUsername().toUpperCase())
                                .append("\n     MAIL: ").append(u.getEmail())
                                .append("\n     STATUS: ").append(u.isVerified() ? "VERIFIED ✅" : "PENDING ⚠️")
                                .append("\n     AUTH: ").append(u.getRole())
                                .append("\n-------------------------\n");
                    }
                }
                response.append("[OK] All identities scanned.");
                break;
            case "help":
                response.append("Available Commands:\nsys_status, net_trace, scan_threats, block_ip, firewall_on, log_access, kill_proc, secure_vault, ping_server, track_attacker, all_users, net_perf, all_trans, sys_crashes, verify_user");
                break;
            case "clear":
                output.setText("Console cleared.\nReady...");
                return;
            default:
                response.append("[ERR] Unknown command. Type 'help' for list.");
                break;
        }

        output.append(response.toString());
        
        // Auto-scroll to bottom
        int scrollAmount = output.getLayout().getLineTop(output.getLineCount()) - output.getHeight();
        if (scrollAmount > 0) output.scrollTo(0, scrollAmount);
    }

    private void setupCard(int layoutId, String title, int iconRes, String status) {
        View card = findViewById(layoutId);
        if (card == null) return;
        
        TextView txtTitle = card.findViewById(R.id.blocker_title);
        TextView txtStatus = card.findViewById(R.id.blocker_status);
        ImageView imgIcon = card.findViewById(R.id.blocker_icon);
        SwitchMaterial switchMaterial = card.findViewById(R.id.blocker_switch);

        if (txtTitle != null) txtTitle.setText(title);
        if (txtStatus != null) txtStatus.setText(status);
        if (imgIcon != null) imgIcon.setImageResource(iconRes);

        if (switchMaterial != null) {
            switchMaterial.setOnCheckedChangeListener((buttonView, isChecked) -> {
                String msg = title + (isChecked ? " Enabled" : " Disabled");
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                if (txtStatus != null) {
                    txtStatus.setText(isChecked ? status : "Off");
                }
            });
        }
    }
}