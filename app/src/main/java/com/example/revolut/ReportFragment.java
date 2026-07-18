package com.example.revolut;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportFragment extends Fragment {

    private TextView textBalance;
    private TextView textIncome;
    private TextView textExpense;
    private RecyclerView recyclerViewHistory;
    private TransactionAdapter adapter;
    private List<TransactionRecord> transactionList = new ArrayList<>();
    private PieChart pieChart;
    private HorizontalBarChart barChart;
    private com.google.android.material.button.MaterialButtonToggleGroup toggleFilter;
    private com.google.android.material.progressindicator.LinearProgressIndicator healthProgress;
    private TextView textHealthStatus;
    private SecureCurrencyManager secureManager;
    private int currentFilterDays = 1;
    private String currentUserId = "Guest";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report, container, false);

        if (getActivity() != null && getActivity().getIntent() != null) {
            currentUserId = getActivity().getIntent().getStringExtra("username");
            if (currentUserId == null) currentUserId = "Guest";
        }

        secureManager = SecureCurrencyManager.getInstance(requireContext());
        
        textBalance = view.findViewById(R.id.text_report_balance);
        textIncome = view.findViewById(R.id.text_report_income);
        textExpense = view.findViewById(R.id.text_report_expense);
        recyclerViewHistory = view.findViewById(R.id.recycler_history);
        pieChart = view.findViewById(R.id.report_pie_chart);
        barChart = view.findViewById(R.id.report_bar_chart);
        toggleFilter = view.findViewById(R.id.toggle_group_filter);
        healthProgress = view.findViewById(R.id.progress_financial_health);
        textHealthStatus = view.findViewById(R.id.text_health_status);
        MaterialButton btnGenerate = view.findViewById(R.id.btn_generate_report);
        MaterialButton btnClear = view.findViewById(R.id.btn_clear_history);

        setupCharts();
        setupFilters();
        setupRecyclerView();
        loadData();

        btnGenerate.setOnClickListener(v -> {
            Toast.makeText(getContext(), "Inatengeneza Ripoti ya PDF... Tafadhali subiri.", Toast.LENGTH_LONG).show();
        });

        if (btnClear != null) {
            btnClear.setOnClickListener(v -> {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Futa Historia?")
                        .setMessage("Je, una uhakika unataka kufuta historia yote ya miamala? Tendo hili haliwezi kurudishwa.")
                        .setPositiveButton("Futa", (d, w) -> {
                            secureManager.clearTransactionHistory();
                            loadData();
                            Toast.makeText(getContext(), "Historia imefutwa", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Ghairi", null)
                        .show();
            });
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() instanceof TransactionActivity) {
            TransactionActivity activity = (TransactionActivity) getActivity();
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().show();
                activity.getSupportActionBar().setTitle(R.string.transactions_title);
            }
        }
    }

    private void setupCharts() {
        // Pie Chart
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setExtraOffsets(5, 10, 5, 5);
        pieChart.setDragDecelerationFrictionCoef(0.95f);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setTransparentCircleRadius(61f);
        pieChart.setCenterText("Mchanganuo");
        pieChart.setCenterTextSize(12f);
        pieChart.getLegend().setEnabled(false);

        // Bar Chart
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setDrawBarShadow(false);
        barChart.setHighlightFullBarEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getLegend().setEnabled(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(Color.GRAY);
    }

    private void setupRecyclerView() {
        recyclerViewHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TransactionAdapter(transactionList);
        recyclerViewHistory.setAdapter(adapter);
    }

    private void updateFinancialHealth(double income, double expense) {
        if (income == 0) {
            healthProgress.setProgress(0);
            textHealthStatus.setText("Anza kuweka fedha kuona afya yako");
            return;
        }

        double ratio = (expense / income) * 100;
        int health = (int) (100 - ratio);
        if (health < 0) health = 0;
        
        healthProgress.setProgress(health, true);
        
        if (health > 70) {
            textHealthStatus.setText("Afya nzuri sana! Matumizi ni machache.");
            healthProgress.setIndicatorColor(Color.parseColor("#4CAF50"));
        } else if (health > 40) {
            textHealthStatus.setText("Afya ya wastani. Kuwa mwangalifu.");
            healthProgress.setIndicatorColor(Color.parseColor("#FFC107"));
        } else {
            textHealthStatus.setText("Hatari! Matumizi yamezidi mapato.");
            healthProgress.setIndicatorColor(Color.parseColor("#FF5252"));
        }
    }

    private void updateCharts(Map<String, Float> categories) {
        updatePieChart(categories);
        updateBarChart(categories);
    }

    private void updateBarChart(Map<String, Float> categories) {
        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Float> entry : categories.entrySet()) {
            entries.add(new BarEntry(i, entry.getValue()));
            labels.add(entry.getKey());
            i++;
        }

        if (entries.isEmpty()) {
            barChart.setVisibility(View.GONE);
            return;
        }
        barChart.setVisibility(View.VISIBLE);

        BarDataSet dataSet = new BarDataSet(entries, "Matumizi");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(10f);
        
        BarData data = new BarData(dataSet);
        barChart.setData(data);
        barChart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                if (index >= 0 && index < labels.size()) {
                    return labels.get(index);
                }
                return "";
            }
        });
        barChart.animateY(1000);
        barChart.invalidate();
    }

    private void setupFilters() {
        toggleFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_filter_today) currentFilterDays = 1;
                else if (checkedId == R.id.btn_filter_week) currentFilterDays = 7;
                else if (checkedId == R.id.btn_filter_month) currentFilterDays = 30;
                loadData();
            }
        });
    }

    private void loadData() {
        if (secureManager == null) return;
        
        double balance = secureManager.getBalanceForUser(currentUserId);
        textBalance.setText("TSh " + String.format(Locale.US, "%,.2f", balance));

        Map<String, String> transactionsMap = secureManager.getRecentTransactionsForUser(currentUserId, 150);
        transactionList.clear();

        double totalIncome = 0;
        double totalExpense = 0;
        long filterStartTime = getStartTime(currentFilterDays);

        Map<String, Float> categories = new HashMap<>();

        for (Map.Entry<String, String> entry : transactionsMap.entrySet()) {
            try {
                String data = entry.getValue();
                String[] parts = data.split("\\|");
                if (parts.length >= 5) {
                    TransactionRecord record = new TransactionRecord(
                        parts[0],
                        Double.parseDouble(parts[1]),
                        parts[2],
                        parts[3],
                        Long.parseLong(parts[4])
                    );
                    
                    if (record.timestamp >= filterStartTime) {
                        transactionList.add(record);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Sort by timestamp descending (newest first)
        Collections.sort(transactionList, (a, b) -> Long.compare(b.timestamp, a.timestamp));

        for (TransactionRecord record : transactionList) {
            if (record.to.equals("DEPOSIT")) {
                totalIncome += record.amount;
            } else if (isExpense(record.to)) {
                totalExpense += record.amount;
                String category = getCategoryName(record.to);
                categories.put(category, categories.getOrDefault(category, 0f) + (float) record.amount);
            } else {
                totalExpense += record.amount;
                String category = "Nyinginezo";
                categories.put(category, categories.getOrDefault(category, 0f) + (float) record.amount);
            }
        }

        adapter.notifyDataSetChanged();

        updateCharts(categories);
        updateFinancialHealth(totalIncome, totalExpense);

        String periodLabel = currentFilterDays == 1 ? "(Leo)" : (currentFilterDays == 7 ? "(Wiki)" : "(Mwezi)");
        View root = getView();
        if (root != null) {
            TextView incLabel = root.findViewById(R.id.text_income_label);
            TextView expLabel = root.findViewById(R.id.text_expense_label);
            if (incLabel != null) incLabel.setText("Mapato " + periodLabel);
            if (expLabel != null) expLabel.setText("Matumizi " + periodLabel);
        }

        textIncome.setText("+TSh " + String.format(Locale.US, "%,.0f", totalIncome));
        textExpense.setText("-TSh " + String.format(Locale.US, "%,.0f", totalExpense));
    }

    private long getStartTime(int days) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        if (days > 1) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -(days - 1));
        }
        return calendar.getTimeInMillis();
    }

    private boolean isExpense(String type) {
        if (type == null) return true;
        return type.startsWith("PAYMENT_") || type.equals("WITHDRAW") || 
               type.startsWith("INTL_") || type.startsWith("INSURANCE_") || 
               type.startsWith("INVEST_") || type.startsWith("BANK_") || 
               type.startsWith("TRANSFER_") || type.contains("OUT");
    }

    private String getCategoryName(String type) {
        if (type == null) return "Nyinginezo";
        if (type.startsWith("PAYMENT_")) return "Malipo ya Ankara";
        if (type.startsWith("INVEST_")) return "Uwekezaji";
        if (type.startsWith("INSURANCE_")) return "Bima (Insurance)";
        if (type.startsWith("INTL_")) return "Kimataifa";
        if (type.startsWith("BANK_")) return "Uhamisho wa Benki";
        if (type.equals("WITHDRAW")) return "Kutoa Fedha";
        return "Nyinginezo";
    }

    private void updatePieChart(Map<String, Float> categories) {
        ArrayList<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Float> entry : categories.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        if (entries.isEmpty()) {
            pieChart.setVisibility(View.GONE);
            return;
        } else {
            pieChart.setVisibility(View.VISIBLE);
        }

        PieDataSet dataSet = new PieDataSet(entries, "Categories");
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        ArrayList<Integer> colors = new ArrayList<>();
        for (int c : ColorTemplate.MATERIAL_COLORS) colors.add(c);
        for (int c : ColorTemplate.VORDIPLOM_COLORS) colors.add(c);
        dataSet.setColors(colors);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(pieChart));
        data.setValueTextSize(11f);
        data.setValueTextColor(Color.WHITE);

        pieChart.setData(data);
        pieChart.invalidate();
    }

    private long getStartOfDay() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}