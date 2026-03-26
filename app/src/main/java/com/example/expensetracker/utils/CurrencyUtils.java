package com.example.expensetracker.utils;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.DecimalFormat;

public class CurrencyUtils {
    private static final String PREFS_NAME = "expense_tracker_settings";
    private static final String KEY_CURRENCY = "currency";
    private static final String DEFAULT_CURRENCY = "INR (₹)";

    public static String getCurrencySymbol(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String currency = prefs.getString(KEY_CURRENCY, DEFAULT_CURRENCY);
        
        if (currency.contains("($)")) return "$";
        if (currency.contains("(€)")) return "€";
        if (currency.contains("(£)")) return "£";
        if (currency.contains("(₹)")) return "₹";
        if (currency.contains("(C$)")) return "C$";
        if (currency.contains("(A$)")) return "A$";
        if (currency.contains("INR")) return "₹";
        
        return "₹"; // Default to INR symbol
    }

    public static String formatAmount(double amount, Context context) {
        String symbol = getCurrencySymbol(context);
        DecimalFormat formatter = new DecimalFormat("#,##0.00");
        return symbol + formatter.format(amount);
    }
    
    public static String formatAmountWithSign(double amount, Context context) {
        String symbol = getCurrencySymbol(context);
        DecimalFormat formatter = new DecimalFormat("#,##0.00");
        String sign = amount >= 0 ? "+" : "-";
        return sign + symbol + formatter.format(Math.abs(amount));
    }
}
