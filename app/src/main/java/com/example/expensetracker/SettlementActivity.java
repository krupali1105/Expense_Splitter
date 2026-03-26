package com.example.expensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.adapters.SettlementAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Member;
import com.example.expensetracker.models.Settlement;
import com.example.expensetracker.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class SettlementActivity extends AppCompatActivity implements SettlementAdapter.OnSettlementClickListener {
    private static final String TAG = "SettlementActivity";
    private RecyclerView recyclerViewSettlements;
    private LinearLayout emptyStateLayout;
    private MaterialButton btnBack;
    private MaterialButton btnRecalculate;
    
    private SettlementAdapter settlementAdapter;
    private DatabaseHelper databaseHelper;
    private List<Settlement> settlements;
    private int groupId;
    private String groupName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settlement);
        
        initializeViews();
        initializeDatabase();
        loadGroupData();
        setupRecyclerView();
        setupClickListeners();
        
        // Initial load
        recalculateAndLoad();
    }

    private void initializeViews() {
        recyclerViewSettlements = findViewById(R.id.recyclerViewSettlements);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        btnBack = findViewById(R.id.btnBack);
        btnRecalculate = findViewById(R.id.btnRecalculate);
    }

    private void initializeDatabase() {
        databaseHelper = new DatabaseHelper(this);
    }

    private void loadGroupData() {
        Intent intent = getIntent();
        groupId = intent.getIntExtra("group_id", -1);
        groupName = intent.getStringExtra("group_name");
        
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(groupName + " - Settlement");
        }
    }

    private void setupRecyclerView() {
        settlements = new ArrayList<>();
        settlementAdapter = new SettlementAdapter(this, settlements, this);
        recyclerViewSettlements.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewSettlements.setAdapter(settlementAdapter);
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnRecalculate.setOnClickListener(v -> recalculateAndLoad());
    }

    private void recalculateAndLoad() {
        // 1. Recalculate all member balances first to ensure accuracy
        databaseHelper.recalculateAllBalancesForGroup(groupId);
        
        // 2. Load current members with updated balances
        List<Member> members = databaseHelper.getMembersForGroup(groupId);
        
        // 3. Clear existing UNSETTLED settlements to regenerate them
        databaseHelper.clearUnsettledSettlementsForGroup(groupId);
        
        // 4. Calculate new settlement suggestions
        if (members != null && !members.isEmpty()) {
            List<Settlement> newSettlements = calculateSettlements(members);
            
            // 5. Save new suggestions to database
            for (Settlement s : newSettlements) {
                databaseHelper.addSettlement(s, groupId);
            }
        }
        
        // 6. Finally, load everything from database to show in UI
        loadSettlementsFromDb();
    }

    private void loadSettlementsFromDb() {
        settlements.clear();
        List<Settlement> dbSettlements = databaseHelper.getSettlementsForGroup(groupId);
        if (dbSettlements != null) {
            settlements.addAll(dbSettlements);
        }
        
        settlementAdapter.updateSettlements(settlements);
        
        if (settlements.isEmpty()) {
            recyclerViewSettlements.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);
        } else {
            recyclerViewSettlements.setVisibility(View.VISIBLE);
            emptyStateLayout.setVisibility(View.GONE);
        }
    }

    private List<Settlement> calculateSettlements(List<Member> members) {
        List<Settlement> suggestions = new ArrayList<>();
        List<com.example.expensetracker.models.Expense> expenses = databaseHelper.getExpensesForGroup(groupId);
        
        // Map of who owes whom: owes.get(debtorId).get(creditorId) = amount
        java.util.Map<Integer, java.util.Map<Integer, Double>> owes = new java.util.HashMap<>();
        
        // Initialize the map
        for (Member m : members) {
            owes.put(m.getMemberId(), new java.util.HashMap<>());
            for (Member m2 : members) {
                owes.get(m.getMemberId()).put(m2.getMemberId(), 0.0);
            }
        }
        
        List<Settlement> existingSettlements = databaseHelper.getSettlementsForGroup(groupId);
        
        // Calculate raw debts from expenses
        for (com.example.expensetracker.models.Expense expense : expenses) {
            if (expense == null) continue;
            
            // Try to use IDs first
            int payerId = expense.getPayerId();
            Member payer = null;
            
            if (payerId != 0) {
                for (Member m : members) {
                    if (m.getMemberId() == payerId) {
                        payer = m;
                        break;
                    }
                }
            }
            
            // Fallback to name if ID is missing (should only happen for corrupted data/testing)
            if (payer == null && expense.getPayer() != null) {
                String payerName = expense.getPayer();
                for (Member m : members) {
                    if (m.getMemberName().equalsIgnoreCase(payerName.trim())) {
                        payer = m;
                        break;
                    }
                }
            }
            
            if (payer == null) continue;
            
            String[] participantIdsArr = (expense.getParticipantIds() != null && !expense.getParticipantIds().isEmpty())
                    ? (expense.getParticipantIds().contains(", ") ? expense.getParticipantIds().split(", ") : expense.getParticipantIds().split(","))
                    : null;
            
            String[] participants = expense.getParticipants().split(", ");
            String[] participantAmounts = null;
            if (expense.getParticipantAmounts() != null && !expense.getParticipantAmounts().isEmpty()) {
                participantAmounts = expense.getParticipantAmounts().split(", ");
            }
            
            if (participantIdsArr != null && participantIdsArr.length > 0) {
                // Use ID-based participants
                for (int i = 0; i < participantIdsArr.length; i++) {
                    try {
                        int pId = Integer.parseInt(participantIdsArr[i].trim());
                        Member participant = null;
                        for (Member m : members) {
                            if (m.getMemberId() == pId) {
                                participant = m;
                                break;
                            }
                        }
                        if (participant == null) continue;
                        
                        double share;
                        if (participantAmounts != null && i < participantAmounts.length) {
                            share = Double.parseDouble(participantAmounts[i].trim());
                        } else {
                            share = expense.getAmount() / participantIdsArr.length;
                        }
                        
                        if (participant.getMemberId() != payer.getMemberId()) {
                            double currentOwed = owes.get(participant.getMemberId()).get(payer.getMemberId());
                            owes.get(participant.getMemberId()).put(payer.getMemberId(), currentOwed + share);
                        }
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Error parsing participant ID: " + participantIdsArr[i], e);
                    }
                }
            } else {
                // Fallback to name-based participants
                for (int i = 0; i < participants.length; i++) {
                    String participantName = participants[i].trim();
                    if (participantName.isEmpty()) continue;
                    
                    Member participant = null;
                    for (Member m : members) {
                        if (m.getMemberName().equalsIgnoreCase(participantName)) {
                            participant = m;
                            break;
                        }
                    }
                    if (participant == null) continue;
                    
                    double share;
                    if (participantAmounts != null && i < participantAmounts.length) {
                        try {
                            share = Double.parseDouble(participantAmounts[i].trim());
                        } catch (NumberFormatException e) {
                            share = expense.getAmount() / participants.length;
                        }
                    } else {
                        share = expense.getAmount() / participants.length;
                    }
                    
                    if (participant.getMemberId() != payer.getMemberId()) {
                        double currentOwed = owes.get(participant.getMemberId()).get(payer.getMemberId());
                        owes.get(participant.getMemberId()).put(payer.getMemberId(), currentOwed + share);
                    }
                }
            }
        }
        
        // Deduct amounts that have already been settled
        if (existingSettlements != null) {
            for (Settlement s : existingSettlements) {
                if (s.isSettled()) {
                    int fromId = s.getFromMemberId();
                    int toId = s.getToMemberId();
                    if (owes.containsKey(fromId) && owes.get(fromId).containsKey(toId)) {
                        double currentOwed = owes.get(fromId).get(toId);
                        owes.get(fromId).put(toId, currentOwed - s.getAmount());
                    }
                }
            }
        }
        
        // Resolve net debts pairwise
        for (int i = 0; i < members.size(); i++) {
            Member m1 = members.get(i);
            for (int j = i + 1; j < members.size(); j++) {
                Member m2 = members.get(j);
                
                double m1OwesM2 = owes.get(m1.getMemberId()).get(m2.getMemberId());
                double m2OwesM1 = owes.get(m2.getMemberId()).get(m1.getMemberId());
                
                double net = round(m1OwesM2 - m2OwesM1);
                
                if (net > 0.01) {
                    // m1 owes m2 net
                    Settlement s = new Settlement();
                    s.setFromMember(m1.getMemberName());
                    s.setToMember(m2.getMemberName());
                    s.setFromMemberId(m1.getMemberId());
                    s.setToMemberId(m2.getMemberId());
                    s.setAmount(net);
                    s.setSettled(false);
                    suggestions.add(s);
                } else if (net < -0.01) {
                    // m2 owes m1 net
                    Settlement s = new Settlement();
                    s.setFromMember(m2.getMemberName());
                    s.setToMember(m1.getMemberName());
                    s.setFromMemberId(m2.getMemberId());
                    s.setToMemberId(m1.getMemberId());
                    s.setAmount(Math.abs(net));
                    s.setSettled(false);
                    suggestions.add(s);
                }
            }
        }
        
        return suggestions;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public void onSettlementClick(Settlement settlement) {
        if (!settlement.isSettled()) {
            showSettlementConfirmationDialog(settlement);
        }
    }

    private void showSettlementConfirmationDialog(Settlement settlement) {
        String formattedAmount = CurrencyUtils.formatAmount(settlement.getAmount(), this);
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Mark as Settled")
            .setMessage(settlement.getFromMember() + " should pay " + 
                       settlement.getToMember() + " " + formattedAmount + 
                       "\n\nMark this settlement as completed?")
            .setPositiveButton("Mark as Settled", (dialog, which) -> {
                boolean updated = databaseHelper.updateSettlementStatus(
                    groupId, 
                    settlement.getFromMemberId(), 
                    settlement.getToMemberId(), 
                    settlement.getAmount(), 
                    true
                );
                
                if (updated) {
                    Toast.makeText(this, "Settlement marked as completed.", Toast.LENGTH_SHORT).show();
                    recalculateAndLoad(); // Refresh everything
                } else {
                    Toast.makeText(this, "Failed to update settlement.", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
