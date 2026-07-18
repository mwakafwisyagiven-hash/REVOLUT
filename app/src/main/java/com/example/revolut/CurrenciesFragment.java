package com.example.revolut;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CurrenciesFragment extends Fragment {

    private TextInputEditText inputAmountMain;
    private TextInputLayout layoutAmountMain;
    private TextView textTzsFormatted;
    private TextView textFromFlag, textFromCode;
    private TextView textToFlag, textToCode;
    private TextView textConvertResult;
    private View cardPostConversion;
    private TextView textConversionStatus;
    private TextView textSuccessUserName;
    private MaterialButton btnDownloadReceipt;
    private NestedScrollView scrollView;
    private ViewGroup transactionContent;
    private View cardUnifiedBills;
    private TextView badgeSupportUnread;
    private LinearLayout containerQuickHistory;
    private TextView textNoHistory;
    private TextView btnViewAllHistory;

    private Currency fromCurrency;
    private Currency toCurrency;
    private LineChart marketChart;
    private SecureCurrencyManager secureManager;
    private AdminManagementManager adminManager;
    private User currentUser;
    private String currentUserId = "Guest";

    private final Handler simulationHandler = new Handler(Looper.getMainLooper());
    private Runnable simulationRunnable;
    private final List<Entry> simulationEntries = new ArrayList<>();
    private float lastSimulatedValue = 2775.50f; // Accurate TZS/USD rate
    private float dayHigh = 2780.00f;
    private float dayLow = 2770.00f;
    private int simulationIndex = 0;
    private final Map<String, ExchangeViewHolder> exchangeTableRefs = new HashMap<>();

    private static final Currency[] CURRENCIES = {
            new Currency("USD", "🇺🇸", "United States Dollar", 1.0),
            new Currency("EUR", "🇪🇺", "Euro", 1.09),
            new Currency("GBP", "🇬🇧", "British Pound", 1.31),
            new Currency("TZS", "🇹🇿", "Tanzanian Shilling", 0.0003603), // Accurate 1/2775.5
            new Currency("KES", "🇰🇪", "Kenyan Shilling", 0.0077),
            new Currency("UGX", "🇺🇬", "Ugandan Shilling", 0.00027),
            new Currency("ZAR", "🇿🇦", "South African Rand", 0.056),
            new Currency("NGN", "🇳🇬", "Nigerian Naira", 0.00062),
            new Currency("RWF", "🇷🇼", "Rwandan Franc", 0.00075),
            new Currency("SAR", "🇸🇦", "Saudi Riyal", 0.27),
            new Currency("AED", "🇦🇪", "UAE Dirham", 0.27),
            new Currency("INR", "🇮🇳", "Indian Rupee", 0.012),
            new Currency("CNY", "🇨🇳", "Chinese Yuan", 0.14),
            new Currency("JPY", "🇯🇵", "Japanese Yen", 0.0070),
            new Currency("CAD", "🇨🇦", "Canadian Dollar", 0.74),
            new Currency("AUD", "🇦🇺", "Australian Dollar", 0.67)
    };

    private TextView priceStocks, priceCrypto, priceCommodities;
    private View cardLoanSelection, cardLoanForm;
    private ChipGroup chipGroupLoanTypes;
    private TextView textSelectedLoanType;
    private TextInputEditText inputLoanAmount, inputLoanDuration, inputLoanReason, inputMonthlyIncome, inputEmployerBusiness, inputLoanAccountNumber;
    private TextView priceToolbarGbp, priceToolbarEur, priceToolbarCad;
    private TextView textMarketStatusLive, textMarketPercentage;
    private View textLiveIndicator;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle saved) {
        View view = inflater.inflate(R.layout.fragment_currencies, container, false);

        secureManager = SecureCurrencyManager.getInstance(requireContext());
        adminManager = AdminManagementManager.getInstance(requireContext());
        
        if (getActivity() != null && getActivity().getIntent() != null) {
            String user = getActivity().getIntent().getStringExtra("username");
            if (user != null) currentUserId = user;
        }
        
        currentUser = adminManager.getUserByUsername(currentUserId);

        // Initialize UI Components
        inputAmountMain = view.findViewById(R.id.input_amount_main);
        layoutAmountMain = view.findViewById(R.id.layout_amount_main);
        textTzsFormatted = view.findViewById(R.id.text_tzs_formatted);
        textFromFlag = view.findViewById(R.id.text_currency_from_flag);
        textFromCode = view.findViewById(R.id.text_currency_from_code);
        textToFlag = view.findViewById(R.id.text_currency_to_flag);
        textToCode = view.findViewById(R.id.text_currency_to_code);
        textConvertResult = view.findViewById(R.id.text_convert_result);
        cardPostConversion = view.findViewById(R.id.card_post_conversion);
        textConversionStatus = view.findViewById(R.id.text_conversion_status);
        textSuccessUserName = view.findViewById(R.id.text_success_user_name);
        if (currentUser != null) {
            textSuccessUserName.setText(currentUser.getUsername());
        } else {
            textSuccessUserName.setText(currentUserId);
        }
        btnDownloadReceipt = view.findViewById(R.id.btn_download_receipt);
        scrollView = view.findViewById(R.id.transaction_scroll);
        transactionContent = view.findViewById(R.id.transaction_content);
        cardUnifiedBills = view.findViewById(R.id.card_unified_bills);
        badgeSupportUnread = view.findViewById(R.id.badge_support_unread);
        containerQuickHistory = view.findViewById(R.id.container_quick_history);
        textNoHistory = view.findViewById(R.id.text_no_history);
        btnViewAllHistory = view.findViewById(R.id.btn_view_all_history);
        marketChart = view.findViewById(R.id.market_chart);

        priceStocks = view.findViewById(R.id.price_stocks);
        priceCrypto = view.findViewById(R.id.price_crypto);
        priceCommodities = view.findViewById(R.id.price_commodities);
        
        priceToolbarGbp = view.findViewById(R.id.price_toolbar_gbp);
        priceToolbarEur = view.findViewById(R.id.price_toolbar_eur);
        priceToolbarCad = view.findViewById(R.id.price_toolbar_cad);

        textMarketStatusLive = view.findViewById(R.id.text_market_status_live);
        textMarketPercentage = view.findViewById(R.id.text_market_percentage);
        textLiveIndicator = view.findViewById(R.id.text_live_indicator);

        // Loan Components
        cardLoanSelection = view.findViewById(R.id.card_loan_selection);
        cardLoanForm = view.findViewById(R.id.card_loan_form);
        chipGroupLoanTypes = view.findViewById(R.id.chip_group_loan_types);
        textSelectedLoanType = view.findViewById(R.id.text_selected_loan_type);
        inputLoanAmount = view.findViewById(R.id.input_loan_amount);
        inputLoanDuration = view.findViewById(R.id.input_loan_duration);
        inputLoanReason = view.findViewById(R.id.input_loan_reason);
        inputMonthlyIncome = view.findViewById(R.id.input_monthly_income);
        inputEmployerBusiness = view.findViewById(R.id.input_employer_business);
        inputLoanAccountNumber = view.findViewById(R.id.input_loan_account_number);

        // Set Defaults
        fromCurrency = CURRENCIES[3]; // TZS
        toCurrency = CURRENCIES[0];   // USD
        updateCurrencyViews();
        setupMarketChart();
        initExchangeTable(view.findViewById(R.id.container_exchange_table));

        // Listeners
        view.findViewById(R.id.card_currency_from).setOnClickListener(v -> showCurrencyPicker(true));
        view.findViewById(R.id.card_currency_to).setOnClickListener(v -> showCurrencyPicker(false));
        view.findViewById(R.id.btn_swap_currency).setOnClickListener(v -> swapCurrencies());
        view.findViewById(R.id.btn_convert_unified).setOnClickListener(v -> convert());
        
        view.findViewById(R.id.btn_modern_intl_start).setOnClickListener(v -> showInternationalTransferDialog());

        view.findViewById(R.id.card_nmb_modern).setOnClickListener(v -> wireBank(v, R.drawable.ic_bank_nmb, R.color.bank_nmb, "NMB Bank"));
        view.findViewById(R.id.card_crdb_modern).setOnClickListener(v -> wireBank(v, R.drawable.ic_bank_crdb, R.color.bank_crdb, "CRDB Bank"));

        view.findViewById(R.id.btn_open_bills_menu).setOnClickListener(this::showBillsDropdownMenu);

        view.findViewById(R.id.btn_hub_qr_scan).setOnClickListener(v -> showQrScannerSimulation());
        view.findViewById(R.id.btn_hub_send_contact).setOnClickListener(v -> showContactPickerSimulation());
        view.findViewById(R.id.btn_hub_nearby).setOnClickListener(v -> showNearbySearchSimulation());
        view.findViewById(R.id.btn_hub_recurr).setOnClickListener(v -> showRecurringPaymentsDialog());

        // Knowledge Hub Listeners
        view.findViewById(R.id.card_hub_security).setOnClickListener(v -> showKnowledgeDetailDialog("Security & Safety"));
        view.findViewById(R.id.card_hub_market).setOnClickListener(v -> showKnowledgeDetailDialog("Market Insights"));
        view.findViewById(R.id.card_hub_forex).setOnClickListener(v -> showKnowledgeDetailDialog("Forex Education"));

        // Sticky Toolbar Chip Listeners
        view.findViewById(R.id.toolbar_currency_gbp).setOnClickListener(v -> setConverterToCurrency("GBP"));
        view.findViewById(R.id.toolbar_currency_eur).setOnClickListener(v -> setConverterToCurrency("EUR"));
        view.findViewById(R.id.toolbar_currency_cad).setOnClickListener(v -> setConverterToCurrency("CAD"));

        // Header Action Icons
        view.findViewById(R.id.btn_menu_hamburger_currencies).setOnClickListener(v -> Toast.makeText(getContext(), "Opening Menu...", Toast.LENGTH_SHORT).show());
        view.findViewById(R.id.btn_profile_currencies).setOnClickListener(v -> showProfileDialog());
        view.findViewById(R.id.btn_search_currencies).setOnClickListener(v -> Toast.makeText(getContext(), "Opening Search...", Toast.LENGTH_SHORT).show());
        view.findViewById(R.id.btn_help_currencies).setOnClickListener(v -> showChatWithAdmin());
        view.findViewById(R.id.btn_add_currency).setOnClickListener(v -> showAllCurrenciesPicker());

        // Support Card Chat Button
        view.findViewById(R.id.btn_chat_admin_from_card).setOnClickListener(v -> showChatWithAdmin());
        view.findViewById(R.id.btn_chat_admin).setOnClickListener(v -> showChatWithAdmin());
        view.findViewById(R.id.btn_repeat_conversion).setOnClickListener(v -> {
            cardPostConversion.setVisibility(View.GONE);
            inputAmountMain.setText("");
            inputAmountMain.requestFocus();
        });
        view.findViewById(R.id.btn_conversion_details).setOnClickListener(v -> Toast.makeText(getContext(), "Details view coming soon", Toast.LENGTH_SHORT).show());

        // View All Buttons
        view.findViewById(R.id.btn_view_all_currencies).setOnClickListener(v -> showAllCurrenciesPicker());
        btnViewAllHistory.setOnClickListener(v -> showFullHistoryDialog("General"));

        view.findViewById(R.id.invest_vaults).setOnClickListener(v -> showVaultsDialog());

        view.findViewById(R.id.invest_stocks).setOnClickListener(v -> showInvestmentDialog("Stocks"));
        view.findViewById(R.id.invest_crypto).setOnClickListener(v -> showInvestmentDialog("Crypto"));
        view.findViewById(R.id.invest_commodities).setOnClickListener(v -> showInvestmentDialog("Commodities"));

        view.findViewById(R.id.btn_continue_to_form).setOnClickListener(v -> {
            cardLoanSelection.setVisibility(View.GONE);
            cardLoanForm.setVisibility(View.VISIBLE);
        });

        view.findViewById(R.id.btn_send_loan_application).setOnClickListener(v -> {
            if (validateLoanForm()) {
                double amount = Double.parseDouble(inputLoanAmount.getText().toString());
                String loanId = "LN-" + System.currentTimeMillis() % 100000;
                
                // Ongeza salio la mkopo (Add loan amount to balance)
                secureManager.recordTransaction(currentUserId, amount, "LOAN", "TZS");
                
                showModernReceiptDialog("TZS", "LOAN", amount, "Loan Approved & Disbursed", loanId);
                
                clearLoanForm();
                cardLoanForm.setVisibility(View.GONE);
                cardLoanSelection.setVisibility(View.VISIBLE);
                
                refreshAmountDisplays();
                updateQuickHistory();
            } else {
                Toast.makeText(getContext(), "Please fill in all required fields", Toast.LENGTH_SHORT).show();
            }
        });

        chipGroupLoanTypes.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chip_personal_loan) textSelectedLoanType.setText("Selected: Personal Loan");
                else if (id == R.id.chip_business_loan) textSelectedLoanType.setText("Selected: Business Loan");
                else if (id == R.id.chip_emergency_loan) textSelectedLoanType.setText("Selected: Emergency Loan");
                else if (id == R.id.chip_education_loan) textSelectedLoanType.setText("Selected: Education Loan");
            }
        });

        inputAmountMain.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() > 0) {
                    try {
                        double val = Double.parseDouble(s.toString());
                        textTzsFormatted.setText(String.format(Locale.US, "TSh %,.2f", val));
                    } catch (Exception e) {
                        textTzsFormatted.setText("TSh 0.00");
                    }
                } else {
                    textTzsFormatted.setText("TSh 0.00");
                }
            }
        });

        startLiveSimulation(view);
        updateQuickHistory();
        updateUnreadBadge();

        // Kutoa Salio la kuanzia la TSh 80,000,000 (80M Deposit)
        if (secureManager.getBalanceForUser(currentUserId) < 80000000.0) {
            secureManager.recordTransaction(currentUserId, 80000000.0, "SYSTEM", "DEPOSIT");
            refreshAmountDisplays();
            updateQuickHistory();
        }

        return view;
    }

    private void showProfileDialog() {
        if (currentUser == null) {
            Toast.makeText(getContext(), "User profile not found: " + currentUserId, Toast.LENGTH_SHORT).show();
            return;
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("User Profile Details");
        
        StringBuilder details = new StringBuilder();
        details.append("Username: ").append(currentUser.getUsername()).append("\n");
        details.append("Email: ").append(currentUser.getEmail()).append("\n");
        details.append("Role: ").append(currentUser.getRole()).append("\n");
        details.append("Status: ").append(currentUser.getStatus()).append("\n");
        details.append("Verified: ").append(currentUser.isVerified() ? "Yes ✅" : "No ❌");
        
        builder.setMessage(details.toString());
        builder.setPositiveButton("Sawa", null);
        builder.show();
    }

    private boolean validateLoanForm() {
        if (TextUtils.isEmpty(inputLoanAmount.getText())) return false;
        if (TextUtils.isEmpty(inputLoanDuration.getText())) return false;
        if (TextUtils.isEmpty(inputMonthlyIncome.getText())) return false;
        return !TextUtils.isEmpty(inputLoanAccountNumber.getText());
    }

    private void clearLoanForm() {
        inputLoanAmount.setText("");
        inputLoanDuration.setText("");
        inputLoanReason.setText("");
        inputMonthlyIncome.setText("");
        inputEmployerBusiness.setText("");
        inputLoanAccountNumber.setText("");
    }

    private void showKnowledgeDetailDialog(String topic) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle(topic);
        String message = "Detailed information about " + topic + " in the Tanzanian market. Includes trends, risks, and projected growth for 2024.";
        builder.setMessage(message);
        builder.setPositiveButton("Sawa", null);
        builder.show();
    }

    private void setConverterToCurrency(String code) {
        for (Currency c : CURRENCIES) {
            if (c.code.equals(code)) {
                toCurrency = c;
                updateCurrencyViews();
                break;
            }
        }
    }

    private void updateInvestmentPrice(TextView view, double base, double volatility, String prefix) {
        double change = (Math.random() - 0.5) * volatility;
        double newVal = base + change;
        String color = change >= 0 ? "#4CAF50" : "#F44336";
        String arrow = change >= 0 ? "▲" : "▼";
        view.setText(String.format(Locale.US, "%s %s$%,.2f", arrow, prefix, newVal));
        view.setTextColor(android.graphics.Color.parseColor(color));
    }

    private void updateToolbarPrice(TextView view, double rate, double volatility) {
        double change = (Math.random() - 0.5) * volatility;
        double newVal = rate + change;
        String color = change >= 0 ? "#4CAF50" : "#F44336";
        view.setText(String.format(Locale.US, "%,.2f", newVal));
        view.setTextColor(android.graphics.Color.parseColor(color));
    }

    private void showInvestmentDialog(String category) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = getLayoutInflater().inflate(R.layout.layout_investment_options, null);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.invest_sheet_title);
        title.setText(category + " Market");

        LinearLayout container = sheet.findViewById(R.id.invest_options_container);
        String[] options;
        if (category.equals("Stocks")) options = new String[]{"Vodacom Tanzania (VODA)", "CRDB Bank (CRDB)", "NMB Bank (NMB)", "Twiga Cement (TPCC)"};
        else if (category.equals("Crypto")) options = new String[]{"Bitcoin (BTC)", "Ethereum (ETH)", "Solana (SOL)", "Cardano (ADA)"};
        else options = new String[]{"Gold (XAU)", "Silver (XAG)", "Crude Oil (WTI)", "Natural Gas"};

        for (String opt : options) {
            View row = getLayoutInflater().inflate(R.layout.item_invest_option, container, false);
            ((TextView) row.findViewById(R.id.text_invest_name)).setText(opt);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                showQuickInvestDialog(category, opt);
            });
            container.addView(row);
        }
        dialog.show();
    }

    private void showPaymentActionDialog(String service) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        title.setText(service);
        
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);
        btnConfirm.setOnClickListener(v -> handlePaymentAction(dialog, service));

        dialog.show();
    }

    private void handlePaymentAction(BottomSheetDialog dialog, String service) {
        TextInputEditText amountInput = dialog.findViewById(R.id.input_payment_amount);
        String amountStr = amountInput != null ? amountInput.getText().toString() : "";

        if (TextUtils.isEmpty(amountStr)) {
            Toast.makeText(getContext(), "Please enter amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);
        SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "BILL_PAYMENT");
        
        if (result.isValid) {
            secureManager.recordTransaction(currentUserId, -amount, "TZS", "BILL_" + service.toUpperCase().replace(" ", "_"));
            dialog.dismiss();
            showSimpleSuccessDialog("Malipo Yamekamilika", "Umefanikiwa kulipia " + service + " kiasi cha TSh " + String.format(Locale.US, "%,.2f", amount));
            refreshAmountDisplays();
            updateQuickHistory();
        } else {
            Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
        }
    }

    private void showQrScannerSimulation() {
        Toast.makeText(getContext(), "Opening Secure QR Scanner...", Toast.LENGTH_SHORT).show();
        new Handler().postDelayed(() -> {
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
            builder.setTitle("QR Code Detected");
            builder.setMessage("Pay 'Mama Ntilie Deluxe' TSh 5,500?");
            builder.setPositiveButton("Pay Now", (d, w) -> processUnifiedPayment("Mama Ntilie", 5500));
            builder.setNegativeButton("Cancel", null);
            builder.show();
        }, 1500);
    }

    private void showContactPickerSimulation() {
        String[] contacts = {"Baraka M.", "Aisha S.", "John D.", "Neema K.", "Frank J."};
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Send to Contact");
        builder.setItems(contacts, (dialog, which) -> showAmountEntryForContact(contacts[which]));
        builder.show();
    }

    private void showAmountEntryForContact(String contact) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Send to " + contact);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_modern_amount_entry, null);
        builder.setView(dialogView);
        
        TextInputEditText input = dialogView.findViewById(R.id.input_modern_amount);
        builder.setPositiveButton("Send", (d, w) -> {
            String val = input.getText().toString();
            if (!val.isEmpty()) {
                processUnifiedPayment(contact, Double.parseDouble(val));
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showNearbySearchSimulation() {
        ProgressDialog pd = new ProgressDialog(requireContext());
        pd.setMessage("Searching for nearby users...");
        pd.show();
        new Handler().postDelayed(() -> {
            pd.dismiss();
            String[] nearby = {"iPhone ya Aisha (2m away)", "Samsung S23 - Kevin (5m away)"};
            new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Users Nearby")
                .setItems(nearby, (d, w) -> showAmountEntryForContact(nearby[w]))
                .show();
        }, 2000);
    }

    private void showRecurringPaymentsDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = getLayoutInflater().inflate(R.layout.layout_recurring_payments, null);
        dialog.setContentView(sheet);
        
        LinearLayout container = sheet.findViewById(R.id.recurring_container);
        String[] active = {"Netflix - Monthly (25,000)", "Rent - 1st of Month (450,000)", "Internet - Weekly (10,000)"};
        
        for (String s : active) {
            TextView tv = new TextView(requireContext());
            tv.setText(s);
            tv.setPadding(20, 20, 20, 20);
            tv.setTextSize(16);
            container.addView(tv);
        }
        
        dialog.show();
    }

    private void processUnifiedPayment(String recipient, double amount) {
        SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "P2P_TRANSFER");
        if (result.isValid) {
            secureManager.recordTransaction(currentUserId, -amount, "TZS", "TRANSFER_TO_" + recipient.toUpperCase());
            showSimpleSuccessDialog("Transfer Success", "TSh " + amount + " sent to " + recipient);
            refreshAmountDisplays();
            updateQuickHistory();
        } else {
            Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
        }
    }

    private void showQuickInvestDialog(String category, String asset) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        title.setText("Invest in " + asset);
        
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);
        btnConfirm.setText("Buy " + asset);
        
        btnConfirm.setOnClickListener(v -> {
            TextInputEditText amountInput = sheet.findViewById(R.id.input_payment_amount);
            String amountStr = amountInput.getText().toString();
            if (TextUtils.isEmpty(amountStr)) return;
            
            double amount = Double.parseDouble(amountStr);
            SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "INVESTMENT");
            
            if (result.isValid) {
                secureManager.recordTransaction(currentUserId, -amount, "TZS", "INVEST_" + asset.toUpperCase().replace(" ", "_"));
                dialog.dismiss();
                showSimpleSuccessDialog("Investment Successful", "You have successfully invested TSh " + amountStr + " in " + asset);
                refreshAmountDisplays();
                updateQuickHistory();
            } else {
                Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
            }
        });

        dialog.show();
    }

    private void showVaultsDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_vaults, null);
        dialog.setContentView(sheet);

        sheet.findViewById(R.id.btn_create_vault).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "New Vault Feature Coming Soon!", Toast.LENGTH_SHORT).show();
        });

        LinearLayout container = sheet.findViewById(R.id.vaults_list_container);
        String[] myVaults = {"🏠 New House Save", "🚗 Car Fund", "🎓 Education Vault"};
        for (String vault : myVaults) {
            View row = getLayoutInflater().inflate(R.layout.item_vault, container, false);
            ((TextView) row.findViewById(R.id.text_vault_name)).setText(vault);
            row.setOnClickListener(v -> showVaultDetailDialog(vault));
            container.addView(row);
        }
        dialog.show();
    }

    private void showVaultDetailDialog(String vaultName) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = getLayoutInflater().inflate(R.layout.layout_vault_detail, null);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.text_vault_detail_name);
        title.setText(vaultName);

        sheet.findViewById(R.id.btn_vault_add_money).setOnClickListener(v -> processVaultTransaction(dialog, vaultName, "Add", true));
        sheet.findViewById(R.id.btn_vault_withdraw).setOnClickListener(v -> processVaultTransaction(dialog, vaultName, "Withdraw", false));

        dialog.show();
    }

    private void processVaultTransaction(BottomSheetDialog detailDialog, String vault, String action, boolean isAdd) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle(action + " to " + vault);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_modern_amount_entry, null);
        builder.setView(dialogView);
        
        TextInputEditText input = dialogView.findViewById(R.id.input_modern_amount);
        builder.setPositiveButton("Confirm", (d, w) -> {
            String amountStr = input.getText().toString();
            if (TextUtils.isEmpty(amountStr)) return;
            double amount = Double.parseDouble(amountStr);
            
            if (isAdd) {
                SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "VAULT_ADD");
                if (result.isValid) {
                    secureManager.recordTransaction(currentUserId, -amount, "TZS", "VAULT_DEPOSIT_" + vault.toUpperCase());
                    Toast.makeText(requireContext(), "Added to Vault!", Toast.LENGTH_SHORT).show();
                    refreshAmountDisplays();
                    updateQuickHistory();
                    detailDialog.dismiss();
                } else {
                    Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
                }
            } else {
                // Kurudisha pesa kwenye salio kuu kutoka Vault (Return money to main balance)
                secureManager.recordTransaction(currentUserId, amount, "VAULT", "TZS");
                Toast.makeText(requireContext(), "Withdrawn from Vault!", Toast.LENGTH_SHORT).show();
                refreshAmountDisplays();
                updateQuickHistory();
                detailDialog.dismiss();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showChatWithAdmin() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_quick_support, null);
        dialog.setContentView(sheet);

        sheet.findViewById(R.id.btn_quick_transfer_issue).setOnClickListener(v -> {
            dialog.dismiss();
            openFullSupportChat("TRANSFER");
        });

        sheet.findViewById(R.id.btn_quick_account_issue).setOnClickListener(v -> {
            dialog.dismiss();
            openFullSupportChat("ACCOUNT");
        });

        sheet.findViewById(R.id.btn_full_support_chat).setOnClickListener(v -> {
            dialog.dismiss();
            openFullSupportChat(null);
        });

        dialog.show();
    }

    private void openFullSupportChat(String type) {
        android.content.Intent intent = new android.content.Intent(requireContext(), SupportChatActivity.class);
        intent.putExtra("username", currentUserId);
        if (type != null) {
            intent.putExtra("focus_incident_type", type);
        }
        startActivity(intent);
    }

    private void showAllCurrenciesPicker() {
        showCurrencyPicker(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (simulationRunnable == null) {
            simulationRunnable = () -> {
                simulateMarketData();
                updateChartData();
                updateInvestmentPrice(priceStocks, 1250, 5, "Stock ");
                updateInvestmentPrice(priceCrypto, 42000, 200, "BTC ");
                updateInvestmentPrice(priceCommodities, 2050, 10, "Gold ");
                
                updateToolbarPrice(priceToolbarGbp, 3210, 5);
                updateToolbarPrice(priceToolbarEur, 2750, 4);
                updateToolbarPrice(priceToolbarCad, 1880, 3);

                // Update Main Live Market Card
                if (textMarketStatusLive != null) {
                    textMarketStatusLive.setText(String.format(Locale.US, "%,.2f", lastSimulatedValue));
                }
                if (textLiveIndicator != null) {
                    textLiveIndicator.setAlpha(textLiveIndicator.getAlpha() == 1.0f ? 0.3f : 1.0f);
                }

                // Update Exchange Table Rows
                for (Map.Entry<String, ExchangeViewHolder> entry : exchangeTableRefs.entrySet()) {
                    Currency c = findCurrencyByCode(entry.getKey());
                    ExchangeViewHolder holder = entry.getValue();
                    double buy = lastSimulatedValue * (1.0 / c.rateToUSD) * (0.97 + Math.random() * 0.02);
                    double sell = lastSimulatedValue * (1.0 / c.rateToUSD) * (1.01 + Math.random() * 0.02);
                    holder.buyText.setText(String.format(Locale.US, "%,.1f", buy));
                    holder.sellText.setText(String.format(Locale.US, "%,.1f", sell));
                }

                // Update support badge occasionally
                if (Math.random() > 0.8) {
                    updateUnreadBadge();
                }
                
                simulationHandler.postDelayed(simulationRunnable, 3000);
            };
        }
        simulationHandler.post(simulationRunnable);
    }

    private void updateQuickHistory() {
        if (containerQuickHistory == null) return;
        containerQuickHistory.removeAllViews();
        List<SecureCurrencyManager.Transaction> transactions = secureManager.getTransactionHistory(currentUserId);
        
        if (transactions.isEmpty()) {
            textNoHistory.setVisibility(View.VISIBLE);
        } else {
            textNoHistory.setVisibility(View.GONE);
            int count = 0;
            for (int i = transactions.size() - 1; i >= 0 && count < 5; i--) {
                SecureCurrencyManager.Transaction tx = transactions.get(i);
                View row = getLayoutInflater().inflate(R.layout.item_transaction_simple, containerQuickHistory, false);
                TextView title = row.findViewById(R.id.tx_simple_title);
                TextView amount = row.findViewById(R.id.tx_simple_amount);
                TextView time = row.findViewById(R.id.tx_simple_time);
                
                title.setText(tx.description);
                amount.setText(String.format(Locale.US, "%,.2f %s", tx.amount, tx.currency));
                amount.setTextColor(tx.amount >= 0 ? 0xFF4CAF50 : 0xFFF44336);
                time.setText(tx.timestamp);
                
                containerQuickHistory.addView(row);
                count++;
            }
        }
    }

    private void showModernInsuranceCard(String name, String policy, String control, double amount) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_insurance_card, null);
        builder.setView(view);

        ((TextView) view.findViewById(R.id.card_insurer_name)).setText(name);
        ((TextView) view.findViewById(R.id.card_policy_number)).setText("Policy: " + policy);
        ((TextView) view.findViewById(R.id.card_control_number)).setText("Control No: " + control);
        ((TextView) view.findViewById(R.id.card_paid_amount)).setText(String.format(Locale.US, "TSh %,.0f", amount));
        ((TextView) view.findViewById(R.id.card_payment_date)).setText(new java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(new java.util.Date()).toUpperCase());

        final androidx.appcompat.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        view.findViewById(R.id.btn_close_card).setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Kadi inapakuliwa...", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void playPopSound() {
        // Implementation for haptic/audio feedback
        if (getContext() != null) {
            View v = getView();
            if (v != null) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
        }
    }

    private void showModernReceiptDialog(String from, String to, double amount, String resultStr, String txId) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext(), R.style.ModernReceiptDialog);
        View view = getLayoutInflater().inflate(R.layout.dialog_modern_receipt, null);
        builder.setView(view);

        ((TextView) view.findViewById(R.id.receipt_amount)).setText(formatCurrencyAmount(amount, findCurrencyByCode(from)));
        ((TextView) view.findViewById(R.id.receipt_result)).setText(resultStr);
        ((TextView) view.findViewById(R.id.receipt_id)).setText("TXID: " + txId);
        ((TextView) view.findViewById(R.id.receipt_date)).setText(new java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(new java.util.Date()));

        MaterialButton btnDone = view.findViewById(R.id.btn_receipt_done);
        final androidx.appcompat.app.AlertDialog dialog = builder.create();
        btnDone.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private Currency findCurrencyByCode(String code) {
        for (Currency c : CURRENCIES) {
            if (c.code.equals(code)) return c;
        }
        return CURRENCIES[3]; // Default to TZS
    }

    private void updateUnreadBadge() {
        int count = (int) (Math.random() * 5); // Simulated dynamic unread messages
        if (count > 0) {
            badgeSupportUnread.setVisibility(View.VISIBLE);
            badgeSupportUnread.setText(String.valueOf(count));
        } else {
            badgeSupportUnread.setVisibility(View.GONE);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        simulationHandler.removeCallbacks(simulationRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        simulationHandler.removeCallbacks(simulationRunnable);
    }

    private void setupMarketChart() {
        if (marketChart == null) return;
        marketChart.getDescription().setEnabled(false);
        marketChart.getLegend().setEnabled(false);
        marketChart.setDrawGridBackground(false);
        marketChart.getAxisLeft().setDrawGridLines(false);
        marketChart.getAxisRight().setEnabled(false);
        marketChart.getXAxis().setEnabled(false);
        marketChart.setTouchEnabled(false);

        // Initial Data
        for (int i = 0; i < 20; i++) {
            float val = 2540f + (float) (Math.random() * 10 - 5);
            simulationEntries.add(new Entry(i, val));
        }
        updateChartData();
    }

    private void startLiveSimulation(View rootView) {
        // This is now integrated into onResume simulation
    }

    private void animateValueUpdate(TextView view, float from, float to) {
        android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(from, to);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> {
            float val = (float) animation.getAnimatedValue();
            view.setText(String.format(Locale.US, "%,.2f", val));
        });
        animator.start();
    }

    private void updateChartData() {
        if (marketChart == null) return;
        com.github.mikephil.charting.data.LineDataSet dataSet = new com.github.mikephil.charting.data.LineDataSet(simulationEntries, "TZS/USD");
        dataSet.setMode(com.github.mikephil.charting.data.LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setColor(0xFF2196F3);
        dataSet.setLineWidth(2f);
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setDrawFilled(true);
        dataSet.setFillDrawable(requireContext().getDrawable(R.drawable.chart_gradient));

        com.github.mikephil.charting.data.LineData lineData = new com.github.mikephil.charting.data.LineData(dataSet);
        marketChart.setData(lineData);
        marketChart.invalidate();
    }

    private void simulateMarketData() {
        float newVal = lastSimulatedValue + (float) (Math.random() * 4 - 2);
        
        // Realistic bounds check (2000-3000 TZS/USD)
        if (newVal < 2000f) newVal = 2000f;
        if (newVal > 3000f) newVal = 3000f;
        
        lastSimulatedValue = newVal;
        simulationEntries.remove(0);
        for (int i = 0; i < simulationEntries.size(); i++) {
            simulationEntries.get(i).setX(i);
        }
        simulationEntries.add(new Entry(19, newVal));
    }

    private void initExchangeTable(LinearLayout container) {
        if (container == null) return;
        container.removeAllViews();
        exchangeTableRefs.clear();
        for (Currency c : CURRENCIES) {
            if (c.code.equals("TZS")) continue;
            View row = getLayoutInflater().inflate(R.layout.item_exchange_row, container, false);
            ExchangeViewHolder holder = new ExchangeViewHolder(row);
            holder.nameText.setText(c.flag + " " + c.code);
            
            double buy = lastSimulatedValue * (1.0 / c.rateToUSD) * 0.98;
            double sell = lastSimulatedValue * (1.0 / c.rateToUSD) * 1.02;
            
            holder.buyText.setText(String.format(Locale.US, "%,.1f", buy));
            holder.sellText.setText(String.format(Locale.US, "%,.1f", sell));
            holder.changeText.setText("+0." + (int)(Math.random() * 9) + "%");
            
            row.setOnClickListener(v -> showCurrencyDetailsDialog(c));
            container.addView(row);
            exchangeTableRefs.put(c.code, holder);
        }
    }

    private void showCurrencyDetailsDialog(Currency c) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = getLayoutInflater().inflate(R.layout.layout_currency_details, null);
        dialog.setContentView(sheet);

        ((TextView) sheet.findViewById(R.id.detail_currency_name)).setText(c.flag + " " + c.country);
        ((TextView) sheet.findViewById(R.id.detail_currency_code)).setText(c.code);
        
        sheet.findViewById(R.id.btn_detail_buy).setOnClickListener(v -> {
            dialog.dismiss();
            setConverterToCurrency(c.code);
            scrollToCard(layoutAmountMain);
        });

        dialog.show();
    }

    private void showTradeDialog(Currency c, String type) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle(type + " " + c.code);
        View v = getLayoutInflater().inflate(R.layout.dialog_modern_amount_entry, null);
        builder.setView(v);

        TextInputEditText input = v.findViewById(R.id.input_modern_amount);
        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String valStr = input.getText().toString();
            if (!valStr.isEmpty()) {
                double amount = Double.parseDouble(valStr);
                String txId = "TRD-" + System.currentTimeMillis() / 1000;
                
                if (type.equals("Buy")) {
                    SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount * lastSimulatedValue, "TZS", "TRADE");
                    if (result.isValid) {
                        secureManager.recordTransaction(currentUserId, -(amount * lastSimulatedValue), "TZS", "BUY_" + c.code);
                        showModernReceiptDialog("TZS", c.code, amount * lastSimulatedValue, "Bought " + amount + " " + c.code, txId);
                    } else {
                        Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
                    }
                } else {
                    // Sell asset for TZS: (Asset -> TZS)
                    secureManager.recordTransaction(currentUserId, amount * lastSimulatedValue, "SELL_" + c.code, "TZS");
                    showModernReceiptDialog(c.code, "TZS", amount, "Sold for TSh " + (amount * lastSimulatedValue), txId);
                }
                refreshAmountDisplays();
                updateQuickHistory();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showOrderReviewDialog(String type, String code, double amount, double total, String method) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext(), R.style.ModernReceiptDialog);
        builder.setTitle("Review Order");
        builder.setMessage(String.format(Locale.US, "Confirm %s of %.2f %s\nTotal Cost: TSh %,.2f\nPayment: %s", type, amount, code, total, method));
        builder.setPositiveButton("Confirm", (d, w) -> {
            Toast.makeText(requireContext(), "Order Placed!", Toast.LENGTH_SHORT).show();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateCurrencyViews() {
        textFromFlag.setText(fromCurrency.flag);
        textFromCode.setText(fromCurrency.code);
        textToFlag.setText(toCurrency.flag);
        textToCode.setText(toCurrency.code);
    }

    private String generateControlNumber() {
        return "99" + (long) (Math.random() * 10000000000L);
    }

    private void refreshAmountDisplays() {
        double balance = secureManager.getBalanceForUser(currentUserId);
        if (textConvertResult != null) {
            textConvertResult.setText(String.format(Locale.US, "TSh %,.2f", balance));
        }
    }

    private void showCurrencyPicker(boolean isFrom) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Select Currency");

        String[] names = new String[CURRENCIES.length];
        for (int i = 0; i < CURRENCIES.length; i++) {
            names[i] = CURRENCIES[i].flag + " " + CURRENCIES[i].code + " - " + CURRENCIES[i].country;
        }

        builder.setItems(names, (dialog, which) -> {
            if (isFrom) fromCurrency = CURRENCIES[which];
            else toCurrency = CURRENCIES[which];
            updateCurrencyViews();
        });
        builder.show();
    }

    private void swapCurrencies() {
        Currency temp = fromCurrency;
        fromCurrency = toCurrency;
        toCurrency = temp;
        updateCurrencyViews();
    }

    private void convert() {
        Double amountVal = parseAmountInFromCurrency();
        if (amountVal == null) return;

        double currentBalance = secureManager.getBalanceForUser(currentUserId);
        
        // Zuia salio kuwa negative kama anatoa TZS
        if (fromCurrency.code.equals("TZS") && amountVal > currentBalance) {
            Toast.makeText(getContext(), "Salio halitoshi! (Insufficient Balance)", Toast.LENGTH_LONG).show();
            return;
        }

        BigDecimal amount = new BigDecimal(String.valueOf(amountVal));
        BigDecimal result;
        BigDecimal marketRate = new BigDecimal(String.valueOf(lastSimulatedValue));

        if (fromCurrency.code.equals("TZS")) {
            // TZS to Other: (Amount / marketRate) / toCurrency.rateToUSD
            result = amount.divide(marketRate, 8, RoundingMode.HALF_UP)
                           .divide(new BigDecimal(String.valueOf(toCurrency.rateToUSD)), 8, RoundingMode.HALF_UP);
        } else if (toCurrency.code.equals("TZS")) {
            // Other to TZS: (Amount * fromCurrency.rateToUSD) * marketRate
            result = amount.multiply(new BigDecimal(String.valueOf(fromCurrency.rateToUSD)))
                           .multiply(marketRate);
        } else {
            // Cross Asset: (Amount * fromCurrency.rateToUSD) / toCurrency.rateToUSD
            BigDecimal fromRate = new BigDecimal(String.valueOf(fromCurrency.rateToUSD));
            BigDecimal toRate = new BigDecimal(String.valueOf(toCurrency.rateToUSD));
            result = amount.multiply(fromRate).divide(toRate, 8, RoundingMode.HALF_UP);
        }

        double finalResult = result.doubleValue();
        textConvertResult.setText(formatCurrencyAmount(finalResult, toCurrency));
        cardPostConversion.setVisibility(View.VISIBLE);
        
        String rateInfo = String.format(Locale.US, "Rate: 1 %s = %.4f %s", fromCurrency.code, finalResult / amountVal, toCurrency.code);
        textConversionStatus.setText("Mabadilisho yamefanikiwa\n" + rateInfo);
        
        String txId = "TX-" + System.currentTimeMillis() % 100000;
        
        // Rekodi muamala kwa usahihi kwa ajili ya kupunguza/kuongeza salio
        if (fromCurrency.code.equals("TZS")) {
            // Punguza salio la TZS (Deduct from TZS)
            secureManager.recordTransaction(currentUserId, -amountVal, "TZS", "CONVERT_OUT_" + toCurrency.code);
        } else if (toCurrency.code.equals("TZS")) {
            // Ongeza salio la TZS (Add to TZS)
            secureManager.recordTransaction(currentUserId, finalResult, fromCurrency.code, "CONVERT_TO_TZS");
        } else {
            // Mabadilisho ya sarafu nyingine (Cross-currency)
            secureManager.recordTransaction(currentUserId, amountVal, fromCurrency.code, "EXCHANGE_TO_" + toCurrency.code);
        }
        
        // Onyesha salio jipya kwa ufupi
        double newBalance = secureManager.getBalanceForUser(currentUserId);
        Toast.makeText(getContext(), "Muamala Umekamilika. Salio: TSh " + String.format(Locale.US, "%,.2f", newBalance), Toast.LENGTH_LONG).show();
        
        updateQuickHistory();
        playPopSound();
    }

    private void wireBank(View anchor, int iconRes, int colorRes, String bankName) {
        showBankServicesSheet(bankName);
    }

    private void showBankServicesSheet(String bankName) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext(), R.style.TransparentBottomSheetDialog);
        View sheetView = LayoutInflater.from(getContext()).inflate(R.layout.layout_bank_services_sheet, null);

        TextView title = sheetView.findViewById(R.id.sheet_bank_name);
        ImageView icon = sheetView.findViewById(R.id.sheet_bank_icon);
        TextView labelSalio = sheetView.findViewById(R.id.label_salio);
        View cardVisual = sheetView.findViewById(R.id.virtual_card_container);
        TextView balText = sheetView.findViewById(R.id.sheet_bank_balance);
        
        // Buttons
        View btnSend = sheetView.findViewById(R.id.btn_sheet_send);
        View btnAirtime = sheetView.findViewById(R.id.btn_sheet_airtime);
        View btnPay = sheetView.findViewById(R.id.btn_sheet_pay);
        View btnDeposit = sheetView.findViewById(R.id.btn_sheet_deposit);
        View btnWithdraw = sheetView.findViewById(R.id.btn_sheet_withdraw);
        View btnTransfer = sheetView.findViewById(R.id.btn_sheet_transfer_banks);
        View btnHistory = sheetView.findViewById(R.id.btn_sheet_full_history);
        View btnAtm = sheetView.findViewById(R.id.btn_sheet_atm_token);
        View btnLoans = sheetView.findViewById(R.id.btn_sheet_loans);
        View btnCards = sheetView.findViewById(R.id.btn_sheet_cards);

        double currentBalance = secureManager.getBalanceForUser(currentUserId);
        balText.setText(getString(R.string.salio_halisi_label, String.format(Locale.US, "%,.2f", currentBalance)));

        // Rebranding and Logic Specialization
        if (bankName.contains("NMB")) {
            title.setText("NMBhalisi");
            if (labelSalio != null) labelSalio.setText("HUDUMA ZA UHAMISHO");
            
            // NMB logic: focused on transfer services
            btnDeposit.setVisibility(View.GONE);
            btnWithdraw.setVisibility(View.GONE);
            btnAirtime.setVisibility(View.GONE);
            btnAtm.setVisibility(View.GONE);
            if (btnLoans != null) btnLoans.setVisibility(View.VISIBLE);
        } else if (bankName.contains("CRDB")) {
            title.setText("CRDB SimBanking");
            if (labelSalio != null) labelSalio.setText("CRDB DEPOSIT / WITHDRAW");
            
            // CRDB logic: focused on Deposit/Withdraw
            btnSend.setVisibility(View.GONE);
            btnTransfer.setVisibility(View.GONE);
            btnAirtime.setVisibility(View.GONE);
            btnPay.setVisibility(View.GONE);
            if (btnLoans != null) btnLoans.setVisibility(View.VISIBLE);
        }

        if (btnLoans != null) {
            btnLoans.setOnClickListener(v -> {
                bottomSheetDialog.dismiss();
                showLoansDialog(bankName);
            });
        }

        if (btnCards != null) {
            btnCards.setOnClickListener(v -> {
                bottomSheetDialog.dismiss();
                showCardUsageDialog(bankName);
            });
        }

        btnSend.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showInterBankTransferDialog(bankName);
        });

        btnDeposit.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showSecureBankActionDialog(bankName, "Deposit");
        });

        btnWithdraw.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showSecureBankActionDialog(bankName, "Withdraw");
        });

        btnPay.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showPaymentSheet(bankName, new String[]{"LUKU", "Maji", "Internet", "Azam TV"});
        });

        btnTransfer.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showInterBankTransferDialog(bankName);
        });

        btnHistory.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            showFullHistoryDialog(bankName);
        });

        if (btnAtm != null) {
            btnAtm.setOnClickListener(v -> {
                bottomSheetDialog.dismiss();
                showAtmTokenDialog(bankName);
            });
        }

        if (cardVisual != null) {
            cardVisual.setOnClickListener(v -> {
                Toast.makeText(getContext(), "Inahakiki salio la " + bankName + "...", Toast.LENGTH_SHORT).show();
                double balance = secureManager.getBalanceForUser(currentUserId);
                balText.setText(getString(R.string.salio_halisi_label, String.format(Locale.US, "%,.2f", balance)));
            });
        }

        sheetView.findViewById(R.id.btn_sheet_close).setOnClickListener(v -> bottomSheetDialog.dismiss());
        bottomSheetDialog.setContentView(sheetView);
        bottomSheetDialog.show();
    }

    private void showSecureBankActionDialog(String bankName, String action) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        TextView subtitle = sheet.findViewById(R.id.payment_sheet_subtitle);
        TextInputEditText inputAmount = sheet.findViewById(R.id.input_payment_amount);
        TextInputEditText inputAccount = sheet.findViewById(R.id.input_reference_number);
        TextInputLayout layoutAccount = sheet.findViewById(R.id.layout_reference_number);
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);

        title.setText(action + " - " + bankName);
        subtitle.setText("Weka kiasi na namba ya akaunti ya " + bankName);
        
        layoutAccount.setHint("Namba ya Akaunti");
        inputAccount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        
        btnConfirm.setText("Thibitisha " + action);

        btnConfirm.setOnClickListener(v -> {
            String amountStr = inputAmount.getText().toString();
            String accountStr = inputAccount.getText().toString();

            if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(accountStr)) {
                Toast.makeText(requireContext(), "Tafadhali jaza kiasi na namba ya akaunti", Toast.LENGTH_SHORT).show();
                return;
            }

            if (accountStr.length() < 8) {
                Toast.makeText(requireContext(), "Namba ya akaunti siyo sahihi", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = Double.parseDouble(amountStr);
            
            ProgressDialog loading = new ProgressDialog(requireContext());
            loading.setMessage("Inahakiki akaunti...");
            loading.show();

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                loading.dismiss();
                SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", action.toUpperCase() + "_" + bankName.toUpperCase());
                
                if (result.isValid) {
                    if (action.equals("Deposit")) {
                        // Deposit money INTO the app balance
                        secureManager.recordTransaction(currentUserId, amount, bankName, "DEPOSIT");
                    } else {
                        // Withdraw money FROM the app balance
                        secureManager.recordTransaction(currentUserId, -amount, "TZS", "WITHDRAW_" + bankName.toUpperCase() + "_" + accountStr);
                    }
                    dialog.dismiss();
                    String msg = action.equals("Deposit") ? 
                        "Kiasi cha TSh " + String.format(Locale.US, "%,.2f", amount) + " kimeongezwa kwenye salio lako kutoka " + bankName :
                        "Umefanikiwa kutoa TSh " + String.format(Locale.US, "%,.2f", amount) + " kwenda akaunti " + accountStr + " ya " + bankName;
                    showSimpleSuccessDialog("Muamala Umekamilika", msg);
                    refreshAmountDisplays();
                    updateQuickHistory();
                    playPopSound();
                } else {
                    Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
                }
            }, 1500);
        });

        dialog.show();
    }

    public void showInsuranceSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_insurance, null, false);
        dialog.setContentView(sheet);

        AutoCompleteTextView inputName = sheet.findViewById(R.id.input_insurer_name);
        TextInputEditText inputControl = sheet.findViewById(R.id.input_control_number);
        TextInputEditText inputPolicy = sheet.findViewById(R.id.input_policy_number);
        TextInputEditText inputPhone = sheet.findViewById(R.id.input_insurance_phone);
        TextInputEditText inputAmount = sheet.findViewById(R.id.input_insurance_amount);
        TextInputEditText inputNote = sheet.findViewById(R.id.input_insurance_note);
        MaterialButton btnPay = sheet.findViewById(R.id.btn_insurance_pay);

        // Populate Insurer Names
        String[] insurers = {"Jubilee Insurance", "NHIF", "Heritage Insurance", "Alliance Insurance", "Britam", "ICEA LION", "Bancassurance"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, insurers);
        inputName.setAdapter(adapter);

        // Automatic Control Number Generation
        inputControl.setText(generateControlNumber());
        inputControl.setEnabled(false); // Make it read-only as it's auto-generated
        
        TextInputLayout layoutControl = sheet.findViewById(R.id.layout_control_number);
        layoutControl.setEndIconOnClickListener(v -> {
            inputControl.setText(generateControlNumber());
            Toast.makeText(requireContext(), "Control Number Mpya Imetengenezwa", Toast.LENGTH_SHORT).show();
        });

        // Default Policy Number
        String defaultPolicy = "POL-" + (int)(Math.random() * 900000 + 100000);
        inputPolicy.setText(defaultPolicy);

        // Pre-fill amount if entered in main screen
        if (inputAmountMain != null && inputAmountMain.getText() != null && !TextUtils.isEmpty(inputAmountMain.getText())) {
            inputAmount.setText(inputAmountMain.getText());
        }

        btnPay.setOnClickListener(v -> {
            String name = inputName.getText() != null ? inputName.getText().toString().trim() : "";
            String control = inputControl.getText() != null ? inputControl.getText().toString().trim() : "";
            String policy = inputPolicy.getText() != null ? inputPolicy.getText().toString().trim() : "";
            String phone = inputPhone.getText() != null ? inputPhone.getText().toString().trim() : "";
            String amount = inputAmount.getText() != null ? inputAmount.getText().toString().trim() : "";
            String reference = inputNote.getText() != null ? inputNote.getText().toString().trim() : "";

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(control) || TextUtils.isEmpty(amount)) {
                Toast.makeText(getContext(), getString(R.string.error_fill_all_sw), Toast.LENGTH_SHORT).show();
                return;
            }

            double amountVal;
            try {
                amountVal = Double.parseDouble(amount);
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), R.string.error_amount, Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Security Check
            SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amountVal, "TZS", "TZS");
            if (!result.isValid) {
                Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
                return;
            }

            // Record transaction (Payment should be negative)
            String userId = getActivity() != null ? getActivity().getIntent().getStringExtra("username") : "User";
            if (userId == null) userId = "Guest";
            secureManager.recordTransaction(userId, -amountVal, "TZS", "INSURANCE_PAY_" + name.toUpperCase().replace(" ", "_"));
            refreshAmountDisplays();
            updateQuickHistory();

            // Sauti ya Pop na Kadi ya Bima ya Kisasa
            playPopSound();
            showModernInsuranceCard(name, policy, control, amountVal);

            // Simplified Success Feedback
            dialog.dismiss();
        });

        dialog.show();
    }

    private void scrollToCard(View card) {
        if (scrollView != null && card != null) {
            scrollView.post(() -> {
                int[] loc = new int[2];
                card.getLocationOnScreen(loc);
                scrollView.smoothScrollTo(0, loc[1] - 100);
            });
        }
    }

    public void showInternationalTransferDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_international_transfer, null);
        builder.setView(dialogView);
        builder.setTitle(R.string.international_transfer_title);

        // Get views
        AutoCompleteTextView sourceBankDropdown = dialogView.findViewById(R.id.dropdown_source_bank);
        AutoCompleteTextView destinationCountryDropdown = dialogView.findViewById(R.id.dropdown_destination_country);
        TextInputEditText recipientInput = dialogView.findViewById(R.id.input_recipient);
        TextInputEditText accountInput = dialogView.findViewById(R.id.input_account);
        TextInputEditText amountInput = dialogView.findViewById(R.id.input_amount);
        TextInputEditText referenceInput = dialogView.findViewById(R.id.input_reference);
        MaterialButton cancelButton = dialogView.findViewById(R.id.btn_cancel_transfer);
        MaterialButton sendButton = dialogView.findViewById(R.id.btn_send_transfer);
        TextView textRate = dialogView.findViewById(R.id.text_transfer_rate);
        TextView textRecipientGets = dialogView.findViewById(R.id.text_recipient_gets);

        final androidx.appcompat.app.AlertDialog dialog = builder.create();

        // Dynamic Update for International Transfer Breakdown
        amountInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() > 0) {
                    try {
                        double amtTzs = Double.parseDouble(s.toString());
                        double rate = 1.0 / lastSimulatedValue;
                        double recipientGets = amtTzs * rate;
                        textRecipientGets.setText(String.format(Locale.US, "$ %,.2f", recipientGets));
                        textRate.setText(String.format(Locale.US, "1 TZS = %.6f USD", rate));
                    } catch (Exception e) {
                        textRecipientGets.setText("$ 0.00");
                    }
                }
            }
        });

        // Set up source bank dropdown
        String[] bankNames = {
            "NMBhalisi",
            "CRDB SimBanking",
            getString(R.string.bank_exim)
        };
        
        ArrayAdapter<String> bankAdapter = new ArrayAdapter<>(requireContext(), 
            android.R.layout.simple_dropdown_item_1line, bankNames);
        sourceBankDropdown.setAdapter(bankAdapter);

        cancelButton.setOnClickListener(v -> dialog.dismiss());
        sendButton.setOnClickListener(v -> {
            String amountStr = amountInput.getText().toString();
            if (TextUtils.isEmpty(amountStr)) {
                Toast.makeText(requireContext(), "Enter amount", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = Double.parseDouble(amountStr);
            SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "INTL_TRANSFER");
            if (result.isValid) {
                secureManager.recordTransaction(currentUserId, -amount, "TZS", "INTL_TRANSFER_TO_" + recipientInput.getText());
                dialog.dismiss();
                
                String txId = "INTL-" + System.currentTimeMillis() % 100000;
                playPopSound();
                showModernReceiptDialog("TZS", "USD", amount, "International Transfer Sent", txId);

                refreshAmountDisplays();
                updateQuickHistory();
            } else {
                Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
            }
        });

        dialog.show();
    }

    private void showSimpleSuccessDialog(String title, String message) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext(), R.style.ModernReceiptDialog);
        builder.setTitle(title);
        builder.setMessage(message);
        builder.setPositiveButton("Sawa", null);
        builder.show();
    }

    private void showInterBankTransferDialog(String sourceBank) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        TextView subtitle = sheet.findViewById(R.id.payment_sheet_subtitle);
        TextInputEditText inputAmount = sheet.findViewById(R.id.input_payment_amount);
        TextInputEditText inputAccount = sheet.findViewById(R.id.input_reference_number);
        TextInputLayout layoutAccount = sheet.findViewById(R.id.layout_reference_number);
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);

        title.setText("Uhamisho wa Benki");
        subtitle.setText("Kutoka: " + sourceBank);
        
        layoutAccount.setHint("Akaunti ya Mpokeaji");
        btnConfirm.setText("Tuma Pesa");

        TextInputLayout layoutBank = sheet.findViewById(R.id.layout_service_type);
        AutoCompleteTextView dropdown = sheet.findViewById(R.id.dropdown_service_type);
        layoutBank.setHint("Benki ya Mpokeaji");
        
        String[] banks = {"NMB", "CRDB", "Exim", "NBC", "Standard Chartered", "Absa", "Equity"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, banks);
        dropdown.setAdapter(adapter);

        btnConfirm.setOnClickListener(v -> {
            String amountStr = inputAmount.getText().toString();
            String accountStr = inputAccount.getText().toString();
            String destBank = dropdown.getText().toString();

            if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(accountStr) || TextUtils.isEmpty(destBank)) {
                Toast.makeText(requireContext(), "Jaza maeneo yote", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = Double.parseDouble(amountStr);
            SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, amount, "TZS", "BANK_TRANSFER");
            
            if (result.isValid) {
                secureManager.recordTransaction(currentUserId, -amount, "TZS", "TRANSFER_" + sourceBank.toUpperCase() + "_TO_" + destBank.toUpperCase());
                dialog.dismiss();
                showSimpleSuccessDialog("Uhamisho Umekamilika", 
                    "Umefanikiwa kutuma TSh " + String.format(Locale.US, "%,.2f", amount) + " kwenda " + destBank + " Akaunti: " + accountStr);
                refreshAmountDisplays();
                updateQuickHistory();
            } else {
                Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
            }
        });

        dialog.show();
    }

    private void showFullHistoryDialog(String bankName) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Historia ya " + bankName);
        
        List<SecureCurrencyManager.Transaction> all = secureManager.getTransactionHistory(currentUserId);
        List<String> bankTx = new ArrayList<>();
        for (SecureCurrencyManager.Transaction t : all) {
            if (t.description.contains(bankName.toUpperCase().substring(0, 3))) {
                bankTx.add(t.timestamp + ": " + t.description + " (" + t.amount + ")");
            }
        }
        
        if (bankTx.isEmpty()) {
            builder.setMessage("Hakuna miamala ya hivi karibuni.");
        } else {
            builder.setItems(bankTx.toArray(new String[0]), null);
        }
        
        builder.setPositiveButton("Sawa", null);
        builder.show();
    }

    private void showAtmTokenDialog(String bankName) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("ATM Token (" + bankName + ")");
        builder.setMessage("Je, unataka kutengeneza Token ya kutoa pesa kwenye ATM bila kadi?");
        
        builder.setPositiveButton("Tengeneza", (d, w) -> {
            String token = String.valueOf((int)(Math.random() * 900000 + 100000));
            showSimpleSuccessDialog("Token Imetengenezwa", "Token yako ni: " + token + "\nItumie kwenye ATM ya " + bankName + " ndani ya dakika 30.");
        });
        builder.setNegativeButton("Ghairi", null);
        builder.show();
    }

    private void showPaymentSheet(String bankName, String[] services) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        title.setText("Lipia Huduma - " + bankName);

        TextInputLayout layoutService = sheet.findViewById(R.id.layout_service_type);
        AutoCompleteTextView dropdown = sheet.findViewById(R.id.dropdown_service_type);
        layoutService.setHint("Chagua Huduma");
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, services);
        dropdown.setAdapter(adapter);

        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);
        btnConfirm.setOnClickListener(v -> {
            String service = dropdown.getText().toString();
            if (TextUtils.isEmpty(service)) return;
            handlePaymentAction(dialog, service);
        });

        dialog.show();
    }

    private void showCardUsageDialog(String bankName) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        TextView subtitle = sheet.findViewById(R.id.payment_sheet_subtitle);
        
        // Hide unused fields for Card management
        sheet.findViewById(R.id.layout_payment_amount).setVisibility(View.GONE);
        sheet.findViewById(R.id.layout_payment_phone).setVisibility(View.GONE);
        sheet.findViewById(R.id.layout_reference_number).setVisibility(View.GONE);
        
        title.setText("Usimamizi wa Kadi - " + bankName);
        subtitle.setText("Chagua huduma ya kadi yako");

        TextInputLayout layoutService = sheet.findViewById(R.id.layout_service_type);
        AutoCompleteTextView dropdown = sheet.findViewById(R.id.dropdown_service_type);
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);

        if (layoutService != null) layoutService.setHint("Huduma ya Kadi");
        String[] services = {"Fungia Kadi (Freeze)", "Badili PIN", "Omba Kadi Mpya", "Taarifa za Matumizi"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, services);
        if (dropdown != null) dropdown.setAdapter(adapter);
        
        btnConfirm.setText("Endelea");

        btnConfirm.setOnClickListener(v -> {
            String selected = dropdown.getText().toString();
            if (TextUtils.isEmpty(selected)) {
                Toast.makeText(requireContext(), "Tafadhali chagua huduma", Toast.LENGTH_SHORT).show();
                return;
            }

            dialog.dismiss();
            if (selected.contains("Freeze")) {
                showSimpleSuccessDialog("Kadi Imefungiwa", "Kadi yako ya " + bankName + " imefungiwa kwa usalama. Unaweza kuifungua wakati wowote.");
            } else if (selected.contains("PIN")) {
                showChangePinDialog(bankName);
            } else if (selected.contains("Mpya")) {
                showRequestCardDialog(bankName);
            } else {
                // Show usage history
                MaterialAlertDialogBuilder usageBuilder = new MaterialAlertDialogBuilder(requireContext());
                usageBuilder.setTitle("Matumizi ya Kadi - " + bankName);
                String[] usage = {
                    "🛒 Manunuzi (POS): TSh 450,000",
                    "🏧 ATM Withdrawal: TSh 200,000",
                    "🌐 Online (Netflix/Amazon): TSh 25,000",
                    "📱 Mobile App Transfer: TSh 120,000"
                };
                usageBuilder.setItems(usage, null);
                usageBuilder.setPositiveButton("Sawa", null);
                usageBuilder.show();
            }
        });

        dialog.show();
    }

    private void showChangePinDialog(String bankName) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Badili PIN ya Kadi (" + bankName + ")");
        
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_modern_amount_entry, null);
        TextInputEditText input = dialogView.findViewById(R.id.input_modern_amount);
        TextView title = dialogView.findViewById(R.id.text_modern_payment_title);
        
        if (title != null) title.setText("Weka PIN Mpya");
        if (input != null) {
            input.setHint("PIN ya siri (Namba 4)");
            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        }

        builder.setView(dialogView);
        builder.setPositiveButton("Thibitisha", (d, w) -> {
            showSimpleSuccessDialog("PIN Imebadilishwa", "PIN ya kadi yako ya " + bankName + " imebadilishwa kikamilifu!");
        });
        builder.setNegativeButton("Ghairi", null);
        builder.show();
    }

    private void showRequestCardDialog(String bankName) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Omba Kadi Mpya (" + bankName + ")");
        builder.setMessage("Je, unataka kuomba kadi mpya ya ATM (Visa/Mastercard)? Gharama ya kadi ni TSh 15,000 itakatwa kwenye salio lako.");
        
        builder.setPositiveButton("Omba Sasa", (d, w) -> {
            SecureCurrencyManager.SecurityResult result = secureManager.validateTransaction(currentUserId, 15000, "TZS", "CARD_REQUEST");
            if (result.isValid) {
                secureManager.recordTransaction(currentUserId, -15000, "TZS", "CARD_REQUEST_" + bankName.toUpperCase());
                refreshAmountDisplays();
                updateQuickHistory();
                showSimpleSuccessDialog("Ombi Limepokelewa", "Ombi lako la kadi mpya ya " + bankName + " linashughulikiwa. Utapokea SMS kadi itakapokuwa tayari.");
            } else {
                Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_LONG).show();
            }
        });
        builder.setNegativeButton("Ghairi", null);
        builder.show();
    }

    private void showLoansDialog(String bankName) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ModernBottomSheetDialogTheme);
        View sheet = getLayoutInflater().inflate(R.layout.layout_payment_form, null, false);
        dialog.setContentView(sheet);

        TextView title = sheet.findViewById(R.id.payment_sheet_title);
        TextView subtitle = sheet.findViewById(R.id.payment_sheet_subtitle);
        TextInputEditText inputAmount = sheet.findViewById(R.id.input_payment_amount);
        TextInputEditText inputPhone = sheet.findViewById(R.id.input_payment_phone);
        TextInputLayout layoutPhone = sheet.findViewById(R.id.layout_payment_phone);
        TextInputLayout layoutRef = sheet.findViewById(R.id.layout_reference_number);
        TextInputEditText inputRef = sheet.findViewById(R.id.input_reference_number);
        
        title.setText("Huduma za Mikopo - " + bankName);
        subtitle.setText("Weka maelezo ya mkopo wako");
        
        if (layoutPhone != null) layoutPhone.setHint("Muda wa Mkopo (Miezi)");
        if (inputPhone != null) inputPhone.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        
        if (layoutRef != null) layoutRef.setHint("Sababu ya Mkopo");
        if (inputRef != null) inputRef.setInputType(android.text.InputType.TYPE_CLASS_TEXT);

        TextInputLayout layoutService = sheet.findViewById(R.id.layout_service_type);
        AutoCompleteTextView dropdown = sheet.findViewById(R.id.dropdown_service_type);
        MaterialButton btnConfirm = sheet.findViewById(R.id.btn_confirm_payment);

        if (layoutService != null) layoutService.setHint("Aina ya Mkopo");
        String[] loanTypes = {"Mkopo wa Fast", "Mkopo wa Biashara", "Mkopo wa Elimu", "NMB Pikipiki", "M-Pawa / Songesha Integration"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, loanTypes);
        if (dropdown != null) dropdown.setAdapter(adapter);
        
        btnConfirm.setText("Omba Mkopo");

        btnConfirm.setOnClickListener(v -> {
            String amountStr = inputAmount.getText().toString();
            String monthsStr = inputPhone.getText().toString();
            String type = dropdown.getText().toString();

            if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(monthsStr) || TextUtils.isEmpty(type)) {
                Toast.makeText(requireContext(), "Tafadhali jaza maeneo yote", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = Double.parseDouble(amountStr);
            
            ProgressDialog loading = new ProgressDialog(requireContext());
            loading.setMessage("Tunahakiki vigezo vya mkopo...");
            loading.show();

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                loading.dismiss();
                dialog.dismiss();
                
                // For simulation, we approve all loans under 5M
                if (amount <= 5000000) {
                    // Ongeza salio la mkopo (Add loan to balance)
                    secureManager.recordTransaction(currentUserId, amount, "LOAN", "TZS");
                    refreshAmountDisplays();
                    updateQuickHistory();
                    showSimpleSuccessDialog("Mkopo Umepitishwa", 
                        "Hongera! Mkopo wako wa " + type + " wa TSh " + String.format(Locale.US, "%,.2f", amount) + " umewekwa kwenye akaunti yako ya " + bankName);
                } else {
                    showSimpleSuccessDialog("Ombi Linapitiwa", 
                        "Ombi lako la mkopo mkubwa wa TSh " + String.format(Locale.US, "%,.2f", amount) + " limepokelewa na linafanyiwa kazi na maafisa mikopo wa " + bankName);
                }
            }, 2500);
        });

        dialog.show();
    }

    private static class Currency {
        final String code;
        final String flag;
        final String country;
        final double rateToUSD;

        Currency(String code, String flag, String country, double rateToUSD) {
            this.code = code;
            this.flag = flag;
            this.country = country;
            this.rateToUSD = rateToUSD;
        }
    }

    private static class ExchangeViewHolder {
        final TextView nameText;
        final TextView buyText;
        final TextView sellText;
        final TextView changeText;
        float lastPrice;

        ExchangeViewHolder(View itemView) {
            nameText = itemView.findViewById(R.id.row_currency_name);
            buyText = itemView.findViewById(R.id.row_buy_rate);
            sellText = itemView.findViewById(R.id.row_sell_rate);
            changeText = itemView.findViewById(R.id.row_change);
        }
    }

    private Double parseAmountInFromCurrency() {
        if (inputAmountMain.getText() == null) {
            return null;
        }
        String s = inputAmountMain.getText().toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v)) {
                Toast.makeText(getContext(), "Invalid numeric value", Toast.LENGTH_SHORT).show();
                return null;
            }
            if (v < 0) {
                Toast.makeText(getContext(), "Amount cannot be negative", Toast.LENGTH_SHORT).show();
                return null;
            }
            if (v == 0) {
                Toast.makeText(getContext(), "Amount cannot be zero", Toast.LENGTH_SHORT).show();
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Please enter a valid numeric amount", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private static String formatCurrencyAmount(double amount, Currency c) {
        String num = String.format(Locale.US, "%.2f", amount);
        switch (c.code) {
            case "USD":
                return "$" + num + " USD";
            case "EUR":
                return "€" + num + " EUR";
            case "GBP":
                return "£" + num + " GBP";
            case "SAR":
                return num + " SAR";
            case "KES":
                return "KSh " + num;
            case "TZS":
            default:
                return "TSh " + num + " TZS";
        }
    }

    public void showBillPaymentDialog(boolean fromDrawer) {
        showPaymentActionDialog("Bill Payment");
    }

    public void showProductPaymentDialog(boolean fromDrawer) {
        showPaymentActionDialog("Product Payment");
    }

    public void showFlightPaymentDialog(boolean fromDrawer) {
        showPaymentActionDialog("Flight Booking");
    }

    public void showHotelPaymentDialog(boolean fromDrawer) {
        showPaymentActionDialog("Hotel Booking");
    }

    private void showBillsDropdownMenu(View anchor) {
        String[] bills = {"LUKU (Umeme)", "Maji (DAWASA)", "TV (Azam/DSTV)", "Internet (TTCL/Fiber)", "Tra/Bima", "Serikali (Gepg)"};
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setTitle("Chagua Huduma ya Malipo");
        builder.setItems(bills, (dialog, which) -> {
            if (bills[which].equals("Tra/Bima")) {
                showInsuranceSheet();
            } else {
                showPaymentActionDialog(bills[which]);
            }
        });
        builder.show();
    }
}
