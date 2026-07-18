package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class TransactionActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = MainActivity.EXTRA_USERNAME;

    private BottomNavigationView bottomNavigationView;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private LinearLayout rootLayout;
    private com.google.android.material.appbar.AppBarLayout appBarLayout;
    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_transaction);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.drawer_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rootLayout = findViewById(R.id.root_layout);
        appBarLayout = findViewById(R.id.app_bar);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        
        // Ensure the toolbar title itself is clickable to ACTIVATE Currencies immediately
        toolbar.setOnClickListener(v -> {
            activateCurrencies();
        });
        
        // Support for navigation icon (hamburger)
        toolbar.setNavigationOnClickListener(v -> {
            if (drawerLayout != null) {
                drawerLayout.open();
            }
        });

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        String user = getIntent().getStringExtra(EXTRA_USERNAME);
        if (user != null && !user.isEmpty()) {
            toolbar.setSubtitle(getString(R.string.welcome_user, user));
        }

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(this::onNavigationItemSelected);

        navigationView.setNavigationItemSelectedListener(item -> {
            boolean handled = onNavigationItemSelected(item);
            if (handled) {
                drawerLayout.closeDrawers();
                
                // Sync bottom nav if it's one of the main fragments
                int itemId = item.getItemId();
                if (itemId == R.id.nav_home || itemId == R.id.nav_news || 
                    itemId == R.id.nav_currencies || itemId == R.id.nav_profile) {
                    bottomNavigationView.setSelectedItemId(itemId);
                }
            }
            return handled;
        });

        // Load default fragment
        if (savedInstanceState == null) {
            loadFragment(new CurrenciesFragment());
            bottomNavigationView.setSelectedItemId(R.id.nav_currencies);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_transaction_toolbar, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history) {
            showHistoryDialog();
            return true;
        } else if (id == R.id.action_support) {
            String user = getIntent().getStringExtra(EXTRA_USERNAME);
            if (user == null) user = "Guest";
            
            Intent intent = new Intent(this, SupportChatActivity.class);
            intent.putExtra("username", user);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showHistoryDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.tx_history_title);
        
        String user = getIntent().getStringExtra(EXTRA_USERNAME);
        if (user == null) user = "Guest";
        
        Map<String, String> transactions = 
            SecureCurrencyManager.getInstance(this).getRecentTransactionsForUser(user, 10);
            
        if (transactions.isEmpty()) {
            builder.setMessage(R.string.tx_no_history);
        } else {
            StringBuilder sb = new StringBuilder();
            // SecureCurrencyManager returns a Map<String, String> where key is transaction_UUID 
            // and value is userId|amount|fromCurrency|toCurrency|timestamp[|tzsEquivalent]
            for (String txData : transactions.values()) {
                String[] parts = txData.split("\\|");
                if (parts.length >= 5) {
                    try {
                        String amount = parts[1];
                        String from = parts[2];
                        String to = parts[3];
                        long time = Long.parseLong(parts[4]);
                        
                        sb.append("• ").append(from).append(" → ").append(to)
                          .append(": ").append(amount).append("\n")
                          .append("  [").append(new java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault()).format(new Date(time))).append("]\n\n");
                    } catch (Exception e) {
                        // Skip malformed
                    }
                }
            }
            builder.setMessage(sb.toString().isEmpty() ? getString(R.string.tx_no_history) : sb.toString());
        }
        
        builder.setPositiveButton(R.string.success_done, null);
        builder.setNeutralButton(R.string.success_share, (d, w) -> {
            SecureCurrencyManager.getInstance(this).clearTransactionHistory();
            Toast.makeText(this, R.string.tx_history_cleared, Toast.LENGTH_SHORT).show();
        });
        builder.show();
    }

    public void openDrawer() {
        if (drawerLayout != null) {
            drawerLayout.open();
        }
    }

    public BottomNavigationView getBottomNavigationView() {
        return bottomNavigationView;
    }

    private void activateCurrencies() {
        if (!(getSupportFragmentManager().findFragmentById(R.id.fragment_container) instanceof CurrenciesFragment)) {
            loadFragment(new CurrenciesFragment());
            if (bottomNavigationView != null) {
                bottomNavigationView.setSelectedItemId(R.id.nav_currencies);
            }
        }
    }

    private boolean onNavigationItemSelected(MenuItem item) {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        
        int itemId = item.getItemId();
        if (itemId == R.id.nav_home) {
            loadFragment(new HomeFragment());
            return true;
        } else if (itemId == R.id.nav_news) {
            loadFragment(new NewsFragment());
            return true;
        } else if (itemId == R.id.nav_currencies) {
            loadFragment(new CurrenciesFragment());
            return true;
        } else if (itemId == R.id.nav_send) {
            triggerCurrenciesAction(2); // Triggers International Transfer dialog
            return true;
        } else if (itemId == R.id.nav_profile) {
            loadFragment(new ProfileFragment());
            return true;
        } else if (itemId == R.id.nav_report) {
            loadFragment(new ReportFragment());
            return true;
        } else if (itemId == R.id.nav_pay_bill || itemId == R.id.nav_pay_product || 
                   itemId == R.id.nav_pay_flight || itemId == R.id.nav_pay_hotel) {
            
            // If we are not on CurrenciesFragment, switch to it first
            if (!(currentFragment instanceof CurrenciesFragment)) {
                loadFragment(new CurrenciesFragment());
                // Small delay or post to let fragment attach before calling methods
                navigationView.post(() -> handleDrawerPayment(itemId));
            } else {
                handleDrawerPayment(itemId);
            }
            return true;
        }
        return false;
    }

    private void handleDrawerPayment(int itemId) {
        if (isFinishing() || isDestroyed()) return;
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (fragment instanceof CurrenciesFragment) {
            CurrenciesFragment currenciesFragment = (CurrenciesFragment) fragment;
            if (itemId == R.id.nav_pay_bill) {
                currenciesFragment.showBillPaymentDialog(true);
            } else if (itemId == R.id.nav_pay_product) {
                currenciesFragment.showProductPaymentDialog(true);
            } else if (itemId == R.id.nav_pay_flight) {
                currenciesFragment.showFlightPaymentDialog(true);
            } else if (itemId == R.id.nav_pay_hotel) {
                currenciesFragment.showHotelPaymentDialog(true);
            }
        }
    }

    public void triggerCurrenciesAction(int actionId) {
        if (bottomNavigationView != null) {
            bottomNavigationView.setSelectedItemId(R.id.nav_currencies);
            // Using post to ensure fragment is loaded before trying to access it
            bottomNavigationView.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
                if (fragment instanceof CurrenciesFragment) {
                    CurrenciesFragment cf = (CurrenciesFragment) fragment;
                    if (actionId == 1) { // Insurance
                        cf.showInsuranceSheet();
                    } else if (actionId == 2) { // International
                        cf.showInternationalTransferDialog();
                    }
                }
            });
        }
    }

    private void loadFragment(Fragment fragment) {
        if (isFinishing() || isDestroyed()) return;

        updateUIForFragment(fragment);
        
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setCustomAnimations(
            android.R.anim.fade_in, 
            android.R.anim.fade_out,
            android.R.anim.fade_in, 
            android.R.anim.fade_out
        );
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commitAllowingStateLoss();
    }

    private void updateUIForFragment(Fragment fragment) {
        boolean isDark = fragment instanceof CurrenciesFragment;
        
        int bgColor = isDark ? getColor(R.color.dark_navy) : getColor(R.color.white);
        int itemColor = isDark ? getColor(R.color.white) : getColor(R.color.primary_blue);
        int bottomNavBg = isDark ? getColor(R.color.card_dark) : getColor(R.color.white);
        
        rootLayout.setBackgroundColor(bgColor);
        appBarLayout.setBackgroundColor(bgColor);
        toolbar.setTitleTextColor(itemColor);
        toolbar.setNavigationIconTint(itemColor);
        
        if (bottomNavigationView != null) {
            bottomNavigationView.setBackgroundColor(bottomNavBg);
            bottomNavigationView.setItemIconTintList(android.content.res.ColorStateList.valueOf(itemColor));
            bottomNavigationView.setItemTextColor(android.content.res.ColorStateList.valueOf(itemColor));
            bottomNavigationView.setItemRippleColor(android.content.res.ColorStateList.valueOf(isDark ? 0x20FFFFFF : 0x201565C0));
        }
        
        // Update status bar icon color
        ViewCompat.getWindowInsetsController(getWindow().getDecorView()).setAppearanceLightStatusBars(!isDark);
    }
}
