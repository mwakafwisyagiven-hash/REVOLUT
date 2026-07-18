package com.example.revolut;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying incidents in RecyclerView
 */
public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.IncidentViewHolder> {

    private List<IncidentNotification> incidents;
    private OnIncidentClickListener listener;
    private static final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());

    public interface OnIncidentClickListener {
        void onIncidentClick(IncidentNotification incident);
    }

    public IncidentAdapter(List<IncidentNotification> incidents, OnIncidentClickListener listener) {
        this.incidents = incidents;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IncidentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_incident, parent, false);
        return new IncidentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IncidentViewHolder holder, int position) {
        IncidentNotification incident = incidents.get(position);
        holder.bind(incident, listener);
    }

    @Override
    public int getItemCount() {
        return incidents.size();
    }

    static class IncidentViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        private TextView tvDescription;
        private TextView tvSeverity;
        private TextView tvStatus;
        private TextView tvType;
        private TextView tvDate;

        public IncidentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_incident_title);
            tvDescription = itemView.findViewById(R.id.tv_incident_description);
            tvSeverity = itemView.findViewById(R.id.tv_incident_severity);
            tvStatus = itemView.findViewById(R.id.tv_incident_status);
            tvType = itemView.findViewById(R.id.tv_incident_type);
            tvDate = itemView.findViewById(R.id.tv_incident_date);
        }

        public void bind(IncidentNotification incident, OnIncidentClickListener listener) {
            tvTitle.setText(incident.getTitle());
            tvDescription.setText(incident.getDescription());
            tvSeverity.setText("Severity: " + incident.getSeverity());
            tvStatus.setText("Status: " + incident.getStatus());
            tvType.setText("Type: " + incident.getType());
            tvDate.setText(sdf.format(incident.getCreatedDate()));

            // Set color based on severity
            int severityColor = getSeverityColor(incident.getSeverity());
            tvSeverity.setTextColor(severityColor);

            itemView.setOnClickListener(v -> listener.onIncidentClick(incident));
        }

        private int getSeverityColor(String severity) {
            switch (severity) {
                case "CRITICAL":
                    return itemView.getContext().getColor(android.R.color.holo_red_dark);
                case "HIGH":
                    return itemView.getContext().getColor(android.R.color.holo_orange_dark);
                case "MEDIUM":
                    return itemView.getContext().getColor(android.R.color.holo_blue_dark);
                case "LOW":
                default:
                    return itemView.getContext().getColor(android.R.color.holo_green_dark);
            }
        }
    }
}
