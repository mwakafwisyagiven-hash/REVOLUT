package com.example.revolut;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class InvestmentHubActivity extends AppCompatActivity {

    private LineChart chart;
    private TextView txtPrice, txtChange, txtName, txtSymbol, txtPortfolioBalance, txtPortfolioValue;
    private ImageView imgIcon;
    private String assetType;
    private String currentUserId = "Guest";
    private SecureCurrencyManager secureManager;
    
    private final Handler simulationHandler = new Handler(Looper.getMainLooper());
    private Runnable simulationRunnable;
    private float lastValue = 67450f;
    private final List<Entry> entries = new ArrayList<>();
    private int timeIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_investment_hub);

        secureManager = SecureCurrencyManager.getInstance(this);
        currentUserId = getIntent().getStringExtra("username");
        if (currentUserId == null) currentUserId = "Guest";
        assetType = getIntent().getStringExtra("asset_type");
        if (assetType == null) assetType = "Crypto";

        initViews();
        setupChart();
        loadAssetDetails();
        startPriceSimulation();
    }

    private void initViews() {
        chart = findViewById(R.id.investment_chart);
        txtPrice = findViewById(R.id.asset_price);
        txtChange = findViewById(R.id.asset_change);
        txtName = findViewById(R.id.asset_name);
        txtSymbol = findViewById(R.id.asset_symbol);
        imgIcon = findViewById(R.id.asset_icon);
        txtPortfolioBalance = findViewById(R.id.portfolio_balance);
        txtPortfolioValue = findViewById(R.id.portfolio_value);

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());
        findViewById(R.id.btn_buy).setOnClickListener(v -> showTradeDialog(true));
        findViewById(R.id.btn_sell).setOnClickListener(v -> showTradeDialog(false));

        ChipGroup rangeGroup = findViewById(R.id.chip_group_range);
        if (rangeGroup != null) {
            rangeGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (!checkedIds.isEmpty()) {
                    generateStaticData(); // Simulate range change
                }
            });
        }
    }

    private void loadAssetDetails() {
        if ("Stocks".equals(assetType)) {
            txtName.setText("Apple Inc.");
            txtSymbol.setText("AAPL");
            imgIcon.setImageResource(R.drawable.ic_news);
            lastValue = 189.45f;
            txtPortfolioBalance.setText("5.2 Shares");
            txtPortfolioValue.setText("TSh 2,540,200");
        } else if ("Commodities".equals(assetType)) {
            txtName.setText("Gold");
            txtSymbol.setText("XAU");
            imgIcon.setImageResource(R.drawable.ic_money);
            lastValue = 2350.10f;
            txtPortfolioBalance.setText("1.5 oz");
            txtPortfolioValue.setText("TSh 9,050,000");
        } else {
            txtName.setText("Bitcoin");
            txtSymbol.setText("BTC");
            imgIcon.setImageResource(R.drawable.ic_crypto);
            lastValue = 67450.00f;
            txtPortfolioBalance.setText("0.024 BTC");
            txtPortfolioValue.setText("TSh 4,120,500");
        }
        generateStaticData();
    }

    private void setupChart() {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getLegend().setEnabled(false);
        chart.getXAxis().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setDrawGridLines(false);
        chart.getAxisLeft().setDrawAxisLine(false);
        chart.getAxisLeft().setTextColor(Color.GRAY);
        chart.setViewPortOffsets(0f, 0f, 0f, 0f);
    }

    private void generateStaticData() {
        entries.clear();
        Random r = new Random();
        float start = lastValue * 0.95f;
        for (int i = 0; i < 40; i++) {
            start += (r.nextFloat() * (lastValue * 0.01f)) - (lastValue * 0.005f);
            entries.add(new Entry(i, start));
            timeIndex = i;
        }
        updateChartDisplay();
    }

    private void updateChartDisplay() {
        LineDataSet dataSet = new LineDataSet(new ArrayList<>(entries), "Asset");
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setColor(Color.parseColor("#4CAF50"));
        dataSet.setLineWidth(3f);
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setDrawFilled(true);
        
        GradientDrawable gradient = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#334CAF50"), Color.TRANSPARENT}
        );
        dataSet.setFillDrawable(gradient);

        chart.setData(new LineData(dataSet));
        chart.invalidate();
    }

    private void startPriceSimulation() {
        simulationRunnable = new Runnable() {
            @Override
            public void run() {
                float change = (new Random().nextFloat() * (lastValue * 0.002f)) - (lastValue * 0.001f);
                lastValue += change;
                
                DecimalFormat df = new DecimalFormat("#,##0.00");
                txtPrice.setText("$" + df.format(lastValue));
                
                String sign = change >= 0 ? "+$" : "-$";
                txtChange.setText(sign + df.format(Math.abs(change)) + " (" + String.format("%.2f", (change/lastValue)*100) + "%) Today");
                txtChange.setTextColor(change >= 0 ? Color.parseColor("#4CAF50") : Color.parseColor("#F44336"));

                entries.add(new Entry(++timeIndex, lastValue));
                if (entries.size() > 60) entries.remove(0);
                updateChartDisplay();

                simulationHandler.postDelayed(this, 2000);
            }
        };
        simulationHandler.post(simulationRunnable);
    }

    private void showTradeDialog(boolean isBuy) {
        View view = getLayoutInflater().inflate(R.layout.dialog_modern_amount_entry, null);
        if (view == null) return;

        TextInputEditText inputAmount = view.findViewById(R.id.input_modern_amount);
        TextInputEditText inputAccount = view.findViewById(R.id.input_modern_account);
        TextView title = view.findViewById(R.id.text_modern_payment_title);
        
        // Investment Service Selection
        TextInputLayout layoutService = view.findViewById(R.id.layout_modern_service_type);
        AutoCompleteTextView dropdownService = view.findViewById(R.id.dropdown_modern_service_type);
        
        if (layoutService != null) layoutService.setVisibility(View.VISIBLE);
        String[] services = {"Hisa (Stocks)", "Crypto", "Madini (Metals)", "Benki ya NMB (Withdrawal)", "Bonasi za Serikali"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, services);
        if (dropdownService != null) dropdownService.setAdapter(adapter);

        if (title != null) title.setText((isBuy ? "Buy " : "Sell ") + (txtSymbol != null ? txtSymbol.getText() : "Asset"));
        if (inputAmount != null) {
            inputAmount.setHint("Kiasi katika TSh");
            // Real-time conversion feedback (Majibu sahihi ya ubadilishaji)
            inputAmount.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(android.text.Editable s) {
                    try {
                        double val = Double.parseDouble(s.toString());
                        double rate = 2550.0;
                        double priceInTsh = (lastValue > 0 ? lastValue : 1.0) * rate;
                        double units = val / priceInTsh;
                        if (title != null) title.setText(String.format(Locale.US, "Units Utakazopata: %.6f", units));
                    } catch (Exception e) {
                        if (title != null) title.setText((isBuy ? "Buy " : "Sell ") + (txtSymbol != null ? txtSymbol.getText() : "Asset"));
                    }
                }
            });
        }
        if (inputAccount != null) inputAccount.setHint("Akaunti ya NMB / Uwekezaji");

        new MaterialAlertDialogBuilder(this)
            .setView(view)
            .setPositiveButton("Thibitisha", (dialog, which) -> {
                if (inputAmount == null || inputAccount == null) return;
                
                String amountStr = inputAmount.getText() != null ? inputAmount.getText().toString() : "";
                String accountStr = inputAccount.getText() != null ? inputAccount.getText().toString() : "";
                String selectedService = (dropdownService != null && dropdownService.getText() != null) ? 
                                          dropdownService.getText().toString() : (assetType != null ? assetType : "Investment");

                if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(accountStr)) {
                    Toast.makeText(this, "Tafadhali jaza taarifa zote", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    double amt = Double.parseDouble(amountStr);
                    if (amt <= 0) {
                        Toast.makeText(this, "Kiasi lazima kiwe zaidi ya sifuri", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Thamani ya kubadilisha (Exchange Rate) - USD to TZS
                    double exchangeRate = 2550.0; 
                    // Thamani ya mali katika TSh (Asset price in TZS)
                    double assetPriceInTsh = (lastValue > 0 ? lastValue : 1.0) * exchangeRate;
                    // Kiwango cha units (Amount of units after conversion)
                    double accuracyAssetValue = amt / assetPriceInTsh;
                    
                    processTrade(isBuy, amt, accountStr, selectedService, accuracyAssetValue, exchangeRate);
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Ingiza kiasi sahihi cha namba", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Ghairi", null)
            .show();
    }

    private void processTrade(boolean isBuy, double amount, String account, String service, double assetUnits, double rate) {
        String type = (isBuy ? "INVEST_BUY_" : "INVEST_SELL_") + service.toUpperCase().replace(" ", "_");
        
        // Fix: Use correct currency flow for validation
        // Buying: TZS -> Asset | Selling: Asset -> TZS
        String fromCurr = isBuy ? "TZS" : type;
        String toCurr = isBuy ? type : "TZS";
        
        SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, fromCurr, toCurr);
        
        if (!result.isValid) {
            Toast.makeText(this, result.errorMessage, Toast.LENGTH_LONG).show();
            return;
        }

        // Logic fix: ensures balance updates correctly for both buy and sell
        if (isBuy) {
            secureManager.recordTransaction(currentUserId, -amount, "TZS", type + " (Acc: " + account + ")");
        } else {
            // For selling/withdrawal, we receive TZS from the investment type to increase balance
            secureManager.recordTransaction(currentUserId, amount, type + " (Acc: " + account + ")", "TZS");
        }
        
        String actionText = isBuy ? "kununua" : "kuuza";
        if (service.contains("NMB")) actionText = "kutoa kupitia NMB";

        // Onyesha maelezo kamili ya ubadilishaji (Detailed receipt)
        String msg = String.format(Locale.US, 
            "Ubadilishaji Umekamilika!\n\n" +
            "Umekamilisha: %s\n" +
            "Kiasi cha Units: %.6f units\n" +
            "Thamani ya TSh: TSh %,.2f\n" +
            "Rate: 1 USD = TSh %,.0f\n" +
            "Akaunti: %s", 
            actionText, assetUnits, amount, rate, account);
            
        new MaterialAlertDialogBuilder(this)
            .setTitle("Uthibitisho wa Ubadilishaji")
            .setMessage(msg)
            .setPositiveButton("Sawa", (d, w) -> finish())
            .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        simulationHandler.removeCallbacks(simulationRunnable);
    }
}
