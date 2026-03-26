package com.example.expensetracker.fragments;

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

import com.example.expensetracker.R;
import com.example.expensetracker.adapters.CategoryAdapter;
import com.example.expensetracker.adapters.ExpenseAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Expense;
import com.example.expensetracker.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class CategoriesFragment extends Fragment implements CategoryAdapter.OnCategoryClickListener {
    private static final String ARG_GROUP_ID = "group_id";

    private RecyclerView recyclerViewCategories;
    private LinearLayout emptyStateLayout;
    private CategoryAdapter categoryAdapter;
    private DatabaseHelper databaseHelper;
    private List<String> categories;
    private int groupId;

    public static CategoriesFragment newInstance(int groupId) {
        CategoriesFragment fragment = new CategoriesFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_GROUP_ID, groupId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            groupId = getArguments().getInt(ARG_GROUP_ID);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_categories, container, false);

        initializeViews(view);
        initializeDatabase();
        setupRecyclerView();
        loadCategories();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCategories();
    }

    private void initializeViews(View view) {
        recyclerViewCategories = view.findViewById(R.id.recyclerViewCategories);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
    }

    private void initializeDatabase() {
        databaseHelper = new DatabaseHelper(getContext());
    }

    private void setupRecyclerView() {
        categories = new ArrayList<>();
        categoryAdapter = new CategoryAdapter(getContext(), categories, groupId);
        categoryAdapter.setOnCategoryClickListener(this);
        recyclerViewCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewCategories.setAdapter(categoryAdapter);
    }

    private void loadCategories() {
        categories.clear();
        categories.addAll(databaseHelper.getCategoriesForGroup(groupId));
        categoryAdapter.updateCategories(categories);

        if (categories.isEmpty()) {
            recyclerViewCategories.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);
        } else {
            recyclerViewCategories.setVisibility(View.VISIBLE);
            emptyStateLayout.setVisibility(View.GONE);
        }
    }

    @Override
    public void onCategoryClick(String category) {
        showCategoryExpensesDialog(category);
    }

    private void showCategoryExpensesDialog(String category) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_category_details, null);
        builder.setView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tvCategoryTitle);
        TextView tvTotal = dialogView.findViewById(R.id.tvCategoryTotal);
        TextView tvSubtitle = dialogView.findViewById(R.id.tvCategorySubtitle);
        RecyclerView recyclerViewExpenses = dialogView.findViewById(R.id.recyclerViewCategoryExpenses);
        MaterialButton btnDone = dialogView.findViewById(R.id.btnDone);

        tvTitle.setText(category);
        
        List<Expense> categoryExpenses = databaseHelper.getExpensesByCategory(groupId, category);
        double totalAmount = databaseHelper.getCategoryTotal(groupId, category);
        
        tvTotal.setText(CurrencyUtils.formatAmount(totalAmount, getContext()));
        tvSubtitle.setText(categoryExpenses.size() + (categoryExpenses.size() == 1 ? " expense in total" : " expenses in total"));

        ExpenseAdapter adapter = new ExpenseAdapter(getContext(), categoryExpenses);
        recyclerViewExpenses.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewExpenses.setAdapter(adapter);

        android.app.AlertDialog dialog = builder.create();
        // Make background transparent for rounded corners
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        btnDone.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }
}
