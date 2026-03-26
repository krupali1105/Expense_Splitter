package com.example.expensetracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.stream.Collectors;
import com.example.expensetracker.utils.BackupHelper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class SettingsActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private Switch switchNotifications;
    private Switch switchLocationTracking;
    private Switch switchSMSReminders;
    private Switch switchDarkMode;
    private TextView tvCurrency;
    private TextView tvDefaultSplit;
    private MaterialButton btnChangeCurrency;
    private MaterialButton btnChangeSplit;
    private MaterialButton btnExportData;
    private MaterialButton btnImportData;
    private MaterialButton btnClearData;
    private MaterialButton btnAbout;
    private MaterialCardView cardNotifications;
    private MaterialCardView cardPrivacy;
    private MaterialCardView cardData;
    private MaterialCardView cardAppearance;
    
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "expense_tracker_settings";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        
        initializeViews();
        setupToolbar();
        loadSettings();
        setupClickListeners();
    }

    private final ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    importDataFromUri(uri);
                }
            }
    );

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        switchNotifications = findViewById(R.id.switchNotifications);
        switchLocationTracking = findViewById(R.id.switchLocationTracking);
        switchSMSReminders = findViewById(R.id.switchSMSReminders);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        tvCurrency = findViewById(R.id.tvCurrency);
        tvDefaultSplit = findViewById(R.id.tvDefaultSplit);
        btnChangeCurrency = findViewById(R.id.btnChangeCurrency);
        btnChangeSplit = findViewById(R.id.btnChangeSplit);
        btnExportData = findViewById(R.id.btnExportData);
        btnImportData = findViewById(R.id.btnImportData);
        btnClearData = findViewById(R.id.btnClearData);
        btnAbout = findViewById(R.id.btnAbout);
        cardNotifications = findViewById(R.id.cardNotifications);
        cardPrivacy = findViewById(R.id.cardPrivacy);
        cardData = findViewById(R.id.cardData);
        cardAppearance = findViewById(R.id.cardAppearance);
        
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings");
        }
        
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadSettings() {
        // Load notification settings
        boolean notificationsEnabled = sharedPreferences.getBoolean("notifications_enabled", true);
        boolean locationTracking = sharedPreferences.getBoolean("location_tracking", true);
        boolean smsReminders = sharedPreferences.getBoolean("sms_reminders", false);
        boolean darkMode = sharedPreferences.getBoolean("dark_mode", false);
        
        switchNotifications.setChecked(notificationsEnabled);
        switchLocationTracking.setChecked(locationTracking);
        switchSMSReminders.setChecked(smsReminders);
        switchDarkMode.setChecked(darkMode);
        
        // Load currency and split settings
        String currency = sharedPreferences.getString("currency", "INR (₹)");
        String defaultSplit = sharedPreferences.getString("default_split", "Equal");
        
        tvCurrency.setText(currency);
        tvDefaultSplit.setText(defaultSplit);
    }

    private void setupClickListeners() {
        // Notification settings
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("notifications_enabled", isChecked).apply();
            showToast(isChecked ? "Notifications enabled" : "Notifications disabled");
        });

        switchLocationTracking.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("location_tracking", isChecked).apply();
            showToast(isChecked ? "Location tracking enabled" : "Location tracking disabled");
        });

        switchSMSReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("sms_reminders", isChecked).apply();
            showToast(isChecked ? "SMS reminders enabled" : "SMS reminders disabled");
        });

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("dark_mode", isChecked).apply();
            showToast(isChecked ? "Dark mode enabled" : "Dark mode disabled");
            // Note: Dark mode change requires app restart for full effect
        });

        // Currency settings
        btnChangeCurrency.setOnClickListener(v -> showCurrencyDialog());
        
        // Split settings
        btnChangeSplit.setOnClickListener(v -> showSplitDialog());
        
        // Data management
        btnExportData.setOnClickListener(v -> exportData());
        
        btnImportData.setOnClickListener(v -> {
            importLauncher.launch(new String[]{"application/json"});
        });
        
        btnClearData.setOnClickListener(v -> showClearDataDialog());
        
        // About
        btnAbout.setOnClickListener(v -> {
            Intent intent = new Intent(this, AboutActivity.class);
            startActivity(intent);
        });
    }

    private void showCurrencyDialog() {
        String[] currencies = {"INR (₹)", "USD ($)", "EUR (€)", "GBP (£)", "CAD (C$)", "AUD (A$)"};
        String currentCurrency = sharedPreferences.getString("currency", "INR (₹)");
        
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Select Currency")
                .setSingleChoiceItems(currencies, getCurrencyIndex(currentCurrency), (dialog, which) -> {
                    String selectedCurrency = currencies[which];
                    sharedPreferences.edit().putString("currency", selectedCurrency).apply();
                    tvCurrency.setText(selectedCurrency);
                    showToast("Currency changed to " + selectedCurrency);
                    dialog.dismiss();
                    // Optional: Broadcast currency change if needed
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showSplitDialog() {
        String[] splitOptions = {"Equal", "Custom", "Percentage"};
        String currentSplit = sharedPreferences.getString("default_split", "Equal");
        
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Default Split Type")
                .setSingleChoiceItems(splitOptions, getSplitIndex(currentSplit), (dialog, which) -> {
                    String selectedSplit = splitOptions[which];
                    sharedPreferences.edit().putString("default_split", selectedSplit).apply();
                    tvDefaultSplit.setText(selectedSplit);
                    showToast("Default split changed to " + selectedSplit);
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showClearDataDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Clear All Data")
                .setMessage("This will permanently delete all groups, expenses, and members. This action cannot be undone.")
                .setPositiveButton("Clear All Data", (dialog, which) -> {
                    clearAllData();
                    showToast("All data has been cleared");
                    Intent intent = new Intent(this, HomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearAllData() {
        com.example.expensetracker.database.DatabaseHelper dbHelper = new com.example.expensetracker.database.DatabaseHelper(this);
        dbHelper.clearAllData();
        dbHelper.close();
        
        String currency = sharedPreferences.getString("currency", "INR (₹)");
        String defaultSplit = sharedPreferences.getString("default_split", "Equal");
        sharedPreferences.edit().clear().apply();
        sharedPreferences.edit()
                .putString("currency", currency)
                .putString("default_split", defaultSplit)
                .apply();
    }

    private int getCurrencyIndex(String currency) {
        String[] currencies = {"INR (₹)", "USD ($)", "EUR (€)", "GBP (£)", "CAD (C$)", "AUD (A$)"};
        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].equals(currency)) {
                return i;
            }
        }
        return 0; // Default to INR if not found
    }

    private int getSplitIndex(String split) {
        String[] splitOptions = {"Equal", "Custom", "Percentage"};
        for (int i = 0; i < splitOptions.length; i++) {
            if (splitOptions[i].equals(split)) {
                return i;
            }
        }
        return 0;
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void exportData() {
        Uri uri = BackupHelper.exportData(this);
        if (uri != null) {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Export Data via"));
        } else {
            showToast("Export failed");
        }
    }

    private void importDataFromUri(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String json = reader.lines().collect(Collectors.joining("\n"));
            inputStream.close();

            if (BackupHelper.importData(this, json)) {
                showToast("Data imported successfully");
                // Refresh App
                Intent intent = new Intent(this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            } else {
                showToast("Import failed - invalid file format");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showToast("Error reading file");
        }
    }
}
