package com.example.revolut;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SupportChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private MessageAdapter adapter;
    private List<IncidentNotification> messages;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support_chat);

        currentUserId = getIntent().getStringExtra("username");
        if (currentUserId == null) currentUserId = "Guest_User";

        MaterialToolbar toolbar = findViewById(R.id.toolbar_support);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recycler_support_messages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        loadMessages();

        // Advanced: Handle focused incident from Transfer Flow
        String focusId = getIntent().getStringExtra("focus_incident_id");
        if (focusId != null) {
            showFocusedIncidentSummary(focusId);
        } else {
            String focusType = getIntent().getStringExtra("focus_incident_type");
            if ("TRANSFER".equals(focusType)) {
                showTransferSummary();
            }
        }

        findViewById(R.id.btn_new_message).setOnClickListener(v -> showNewRequestDialog());
    }

    private void showFocusedIncidentSummary(String incidentId) {
        IncidentNotification incident = IncidentNotificationManager.getInstance(this).getIncidentById(incidentId);
        if (incident != null) {
            View card = findViewById(R.id.card_receiver_details);
            if (card != null) {
                card.setVisibility(View.VISIBLE);
                ((TextView) findViewById(R.id.text_detail_recipient)).setText(getString(R.string.support_recipient_label, incident.getUserId()));
                ((TextView) findViewById(R.id.text_detail_amount)).setText(getString(R.string.support_amount_label, String.format(Locale.getDefault(), "%.2f", incident.getAmount())));
                ((TextView) findViewById(R.id.text_detail_status)).setText(getString(R.string.support_status_label, incident.getStatus()));
                
                TextView chatHeader = findViewById(R.id.text_chat_header);
                if (chatHeader != null) chatHeader.setText(R.string.support_chat_header);
                
                // Set toolbar title to Receiver Name for advanced feel
                MaterialToolbar toolbar = findViewById(R.id.toolbar_support);
                if (toolbar != null) {
                    toolbar.setTitle(getString(R.string.support_chat_with, incident.getUserId()));
                }
            }
        }
    }

    private void showTransferSummary() {
        // ... (keep existing implementation or merge)
    }

    private void loadMessages() {
        IncidentNotificationManager manager = IncidentNotificationManager.getInstance(this);
        List<IncidentNotification> allIncidents = new ArrayList<>();
        
        // Incidents where user is the recipient (e.g., received messages or received transfers)
        allIncidents.addAll(manager.getUserIncidents(currentUserId));
        
        // Incidents where user is the sender (e.g., sent messages or sent transfers)
        // Avoid duplicates if reportedBy == userId
        List<IncidentNotification> reported = manager.getReportedIncidents(currentUserId);
        for (IncidentNotification inc : reported) {
            boolean exists = false;
            for (IncidentNotification existing : allIncidents) {
                if (existing.getIncidentId().equals(inc.getIncidentId())) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                allIncidents.add(inc);
            }
        }

        // Filter for chat-relevant types: MESSAGE and TRANSFER
        List<IncidentNotification> chatMessages = new ArrayList<>();
        for (IncidentNotification inc : allIncidents) {
            if ("MESSAGE".equals(inc.getType()) || "TRANSFER".equals(inc.getType())) {
                chatMessages.add(inc);
            }
        }
        
        Collections.sort(chatMessages, (a, b) -> b.getCreatedDate().compareTo(a.getCreatedDate()));
        
        adapter = new MessageAdapter(chatMessages);
        recyclerView.setAdapter(adapter);

        // Mark all as read when user enters chat
        manager.markAllAsRead(currentUserId);
    }

    private void showNewRequestDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.support_new_request);
        
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_report_incident, null);
        builder.setView(dialogView);
        
        TextInputEditText inputTitle = dialogView.findViewById(R.id.input_incident_title);
        TextInputEditText inputDesc = dialogView.findViewById(R.id.input_incident_description);
        
        if (inputTitle != null) inputTitle.setText(R.string.support_help_request);
        
        builder.setPositiveButton(R.string.support_send, (dialog, which) -> {
            String desc = inputDesc.getText().toString();
            if (!TextUtils.isEmpty(desc)) {
                IncidentNotificationManager.getInstance(this).reportIncident(
                    "Support Request", desc, "MEDIUM", "MESSAGE", currentUserId, currentUserId, 0.0);
                loadMessages();
                Toast.makeText(this, R.string.support_msg_sent, Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton(R.string.transfer_cancel, null);
        builder.show();
    }

    private class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {
        private List<IncidentNotification> items;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());

        MessageAdapter(List<IncidentNotification> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user_message, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            IncidentNotification msg = items.get(position);
            boolean isSender = currentUserId.equals(msg.getReportedBy());
            
            if ("TRANSFER".equals(msg.getType())) {
                holder.user.setText(isSender ? R.string.support_sent_transfer : R.string.support_received_transfer);
                String senderInfo = isSender ? getString(R.string.support_to_label, msg.getUserId()) : getString(R.string.support_from_label, msg.getReportedBy());
                holder.content.setText(msg.getDescription() + "\n(" + senderInfo + ")");
            } else {
                holder.user.setText(isSender ? R.string.support_you : R.string.support_admin);
                holder.content.setText(msg.getDescription());
            }

            holder.time.setText(sdf.format(msg.getCreatedDate()));
            holder.status.setText(msg.getStatus());

            if ("RESOLVED".equals(msg.getStatus())) {
                holder.status.setTextColor(androidx.core.content.ContextCompat.getColor(SupportChatActivity.this, R.color.status_resolved));
                holder.status.setText(R.string.support_completed);
                holder.layoutReply.setVisibility(View.VISIBLE);
                
                // Advanced: Change label based on type
                TextView label = holder.itemView.findViewById(R.id.text_admin_reply_label);
                if (label != null) {
                    label.setText("TRANSFER".equals(msg.getType()) ? R.string.support_recipient_feedback : R.string.support_response);
                }

                holder.adminReplyText.setText(msg.getResolution());
                holder.btnReply.setVisibility(View.GONE);
            } else {
                holder.layoutReply.setVisibility(View.GONE);
                holder.status.setText(R.string.support_pending);
                // Allow the recipient to reply/feedback
                if (!isSender) {
                    holder.btnReply.setVisibility(View.VISIBLE);
                    holder.btnReply.setText(R.string.support_acknowledge_reply);
                    holder.btnReply.setOnClickListener(v -> showFeedbackDialog(msg));
                } else {
                    holder.btnReply.setVisibility(View.GONE);
                }
            }
        }

        private void showFeedbackDialog(IncidentNotification msg) {
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(SupportChatActivity.this);
            builder.setTitle(getString(R.string.support_feedback_for, msg.getReportedBy()));
            
            final TextInputEditText input = new TextInputEditText(SupportChatActivity.this);
            input.setHint(R.string.support_type_message);
            android.widget.FrameLayout container = new android.widget.FrameLayout(SupportChatActivity.this);
            android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = 50; params.rightMargin = 50;
            input.setLayoutParams(params);
            container.addView(input);
            builder.setView(container);

            builder.setPositiveButton(R.string.support_send_feedback, (dialog, which) -> {
                String feedback = input.getText().toString();
                if (!feedback.isEmpty()) {
                    IncidentNotificationManager.getInstance(SupportChatActivity.this)
                        .resolveIncident(msg.getIncidentId(), feedback, currentUserId);
                    loadMessages();
                    Toast.makeText(SupportChatActivity.this, R.string.support_feedback_sent, Toast.LENGTH_SHORT).show();
                }
            });
            builder.setNegativeButton(R.string.transfer_cancel, null);
            builder.show();
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView user, content, time, status, adminReplyText;
            View layoutReply;
            MaterialButton btnReply;

            ViewHolder(View itemView) {
                super(itemView);
                user = itemView.findViewById(R.id.text_message_user);
                content = itemView.findViewById(R.id.text_message_content);
                time = itemView.findViewById(R.id.text_message_time);
                status = itemView.findViewById(R.id.text_message_status);
                adminReplyText = itemView.findViewById(R.id.text_admin_reply_content);
                layoutReply = itemView.findViewById(R.id.layout_admin_reply);
                btnReply = itemView.findViewById(R.id.btn_reply_message);
            }
        }
    }
}
