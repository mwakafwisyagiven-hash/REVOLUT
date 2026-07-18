package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.Locale;

public class HomeFragment extends Fragment {

    private TextView textUserName;
    private TextView textBalance;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        textUserName = view.findViewById(R.id.text_user_name_home);
        textBalance = view.findViewById(R.id.text_total_balance);

        // Set user name from activity intent if available
        if (getActivity() != null && getActivity().getIntent() != null) {
            String user = getActivity().getIntent().getStringExtra(TransactionActivity.EXTRA_USERNAME);
            if (user != null && !user.isEmpty()) {
                textUserName.setText(user);
            }
        }

        // Action Buttons in Header
        MaterialButton btnDeposit = view.findViewById(R.id.btn_home_deposit);
        MaterialButton btnWithdraw = view.findViewById(R.id.btn_home_withdraw);

        btnDeposit.setOnClickListener(v -> navigateToCurrencies());
        btnWithdraw.setOnClickListener(v -> navigateToCurrencies());

        // Quick Actions Grid
        view.findViewById(R.id.card_quick_send).setOnClickListener(v -> navigateToCurrencies());
        
        view.findViewById(R.id.card_quick_pay).setOnClickListener(v -> {
            if (getActivity() instanceof TransactionActivity) {
                ((TransactionActivity) getActivity()).openDrawer();
            }
        });

        view.findViewById(R.id.card_quick_intl).setOnClickListener(v -> {
            if (getActivity() instanceof TransactionActivity) {
                ((TransactionActivity) getActivity()).triggerCurrenciesAction(2);
            }
        });
        
        view.findViewById(R.id.card_quick_bima).setOnClickListener(v -> {
            if (getActivity() instanceof TransactionActivity) {
                ((TransactionActivity) getActivity()).triggerCurrenciesAction(1);
            }
        });

        // Advertisement
        view.findViewById(R.id.card_advertisement).setOnClickListener(v -> {
            Toast.makeText(getContext(), "OFA: Cashback 5% imewashwa kwenye akaunti yako!", Toast.LENGTH_LONG).show();
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        
        // Refresh Balance and User Info
        String currentUserId = "Guest";
        if (getActivity() != null && getActivity().getIntent() != null) {
            currentUserId = getActivity().getIntent().getStringExtra(TransactionActivity.EXTRA_USERNAME);
            if (currentUserId == null) currentUserId = "Guest";
            if (textUserName != null) textUserName.setText(currentUserId);
        }

        SecureCurrencyManager secureManager = SecureCurrencyManager.getInstance(requireContext());
        double balance = secureManager.getBalanceForUser(currentUserId);
        if (textBalance != null) {
            textBalance.setText("TSh " + String.format(Locale.US, "%,.2f", balance));
        }

        if (getActivity() instanceof TransactionActivity) {
            TransactionActivity activity = (TransactionActivity) getActivity();
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().show();
                activity.getSupportActionBar().setTitle(R.string.nav_home);
            }
        }
    }

    private void navigateToCurrencies() {
        if (getActivity() instanceof TransactionActivity) {
            ((TransactionActivity) getActivity()).getBottomNavigationView().setSelectedItemId(R.id.nav_currencies);
        }
    }
}