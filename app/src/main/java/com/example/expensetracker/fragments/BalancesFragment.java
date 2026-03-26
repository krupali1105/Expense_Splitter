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
import com.example.expensetracker.adapters.BalanceAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Member;
import com.example.expensetracker.utils.CurrencyUtils;
import com.example.expensetracker.utils.SMSHelper;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class BalancesFragment extends Fragment implements BalanceAdapter.OnMemberClickListener {
    private static final String ARG_GROUP_ID = "group_id";
    
    private RecyclerView recyclerViewBalances;
    private LinearLayout emptyStateLayout;
    private BalanceAdapter balanceAdapter;
    private DatabaseHelper databaseHelper;
    private List<Member> members;
    private int groupId;
    private SMSHelper smsHelper;

    public static BalancesFragment newInstance(int groupId) {
        BalancesFragment fragment = new BalancesFragment();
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
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_balances, container, false);
        
        initializeViews(view);
        initializeDatabase();
        setupRecyclerView();
        loadBalances();
        
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadBalances();
    }

    private void initializeViews(View view) {
        recyclerViewBalances = view.findViewById(R.id.recyclerViewBalances);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
    }

    private void initializeDatabase() {
        databaseHelper = new DatabaseHelper(getContext());
        smsHelper = new SMSHelper(getContext());
    }

    private void setupRecyclerView() {
        members = new ArrayList<>();
        balanceAdapter = new BalanceAdapter(getContext(), members);
        balanceAdapter.setOnMemberClickListener(this);
        recyclerViewBalances.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewBalances.setAdapter(balanceAdapter);
    }

    private void loadBalances() {
        try {
            members.clear();
            List<Member> groupMembers = databaseHelper.getMembersForGroup(groupId);
            if (groupMembers != null) {
                members.addAll(groupMembers);
            }
            balanceAdapter.updateMembers(members);

            if (members.isEmpty()) {
                recyclerViewBalances.setVisibility(View.GONE);
                emptyStateLayout.setVisibility(View.VISIBLE);
            } else {
                recyclerViewBalances.setVisibility(View.VISIBLE);
                emptyStateLayout.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            e.printStackTrace();
            recyclerViewBalances.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onMemberClick(Member member) {
        showPersonExpenseDialog(member);
    }

    private void showPersonExpenseDialog(Member member) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_person_expenses, null);
        builder.setView(dialogView);
        
        TextView tvPersonName = dialogView.findViewById(R.id.tvPersonName);
        TextView tvTotalBalance = dialogView.findViewById(R.id.tvTotalBalance);
        TextView tvTotalOwed = dialogView.findViewById(R.id.tvTotalOwed);
        TextView tvTotalOwing = dialogView.findViewById(R.id.tvTotalOwing);
        RecyclerView recyclerViewExpenses = dialogView.findViewById(R.id.recyclerViewExpenses);
        MaterialButton btnClose = dialogView.findViewById(R.id.btnClose);
        MaterialButton btnSendReminder = dialogView.findViewById(R.id.btnSendReminder);
        
        tvPersonName.setText(member.getMemberName());
        
        double balance = member.getBalance();
        String balanceStr;
        if (balance > 0.009) {
            balanceStr = "Status: Owes " + CurrencyUtils.formatAmount(balance, getContext());
        } else if (balance < -0.009) {
            balanceStr = "Status: Gets back " + CurrencyUtils.formatAmount(Math.abs(balance), getContext());
        } else {
            balanceStr = "Status: Settled up";
        }
        
        tvTotalBalance.setText(balanceStr);
        tvTotalOwed.setText("Owes: " + CurrencyUtils.formatAmount(member.getTotalOwed(), getContext()));
        tvTotalOwing.setText("Owed to them: " + CurrencyUtils.formatAmount(member.getTotalOwing(), getContext()));
        
        setupMemberExpenses(recyclerViewExpenses, member);
        
        android.app.AlertDialog dialog = builder.create();
        
        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnSendReminder.setOnClickListener(v -> {
            dialog.dismiss();
            sendReminderToMember(member);
        });
        
        dialog.show();
    }

    private void setupMemberExpenses(RecyclerView recyclerView, Member member) {
        try {
            List<com.example.expensetracker.models.Expense> memberExpenses = 
                databaseHelper.getExpensesForGroup(groupId);
            
            List<com.example.expensetracker.models.Expense> filteredExpenses = new ArrayList<>();
            if (memberExpenses != null) {
                for (com.example.expensetracker.models.Expense expense : memberExpenses) {
                    if (expense != null) {
                        if (expense.getParticipantIds() != null && !expense.getParticipantIds().isEmpty()) {
                            // Use ID-based check
                            String[] ids = expense.getParticipantIds().split(",");
                            boolean isParticipant = false;
                            for (String id : ids) {
                                if (id.trim().equals(String.valueOf(member.getMemberId()))) {
                                    isParticipant = true;
                                    break;
                                }
                            }
                            if (isParticipant) filteredExpenses.add(expense);
                        } else if (expense.getParticipants() != null && 
                            expense.getParticipants().contains(member.getMemberName())) {
                            // Fallback for old data
                            filteredExpenses.add(expense);
                        }
                    }
                }
            }
            
            com.example.expensetracker.adapters.ExpenseAdapter adapter = 
                new com.example.expensetracker.adapters.ExpenseAdapter(getContext(), filteredExpenses);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            recyclerView.setAdapter(adapter);
        } catch (Exception e) {
            e.printStackTrace();
            List<com.example.expensetracker.models.Expense> emptyList = new ArrayList<>();
            com.example.expensetracker.adapters.ExpenseAdapter adapter = 
                new com.example.expensetracker.adapters.ExpenseAdapter(getContext(), emptyList);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            recyclerView.setAdapter(adapter);
        }
    }
    
    private void sendReminderToMember(Member member) {
        if (!smsHelper.hasSMSPermission()) {
            Toast.makeText(getContext(), "SMS permission not granted.", Toast.LENGTH_LONG).show();
            return;
        }
        
        if (member.getPhoneNumber() == null || member.getPhoneNumber().trim().isEmpty()) {
            Toast.makeText(getContext(), "No phone number available for " + member.getMemberName(), Toast.LENGTH_LONG).show();
            return;
        }
        
        List<Member> singleMemberList = new ArrayList<>();
        singleMemberList.add(member);
        
        smsHelper.sendBalanceReminder(singleMemberList);
        Toast.makeText(getContext(), "Balance reminder sent to " + member.getMemberName(), Toast.LENGTH_SHORT).show();
    }
}
