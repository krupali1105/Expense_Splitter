package com.example.expensetracker.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.models.ParticipantBreakdown;

import com.example.expensetracker.utils.CurrencyUtils;
import java.util.List;

public class ParticipantBreakdownAdapter extends RecyclerView.Adapter<ParticipantBreakdownAdapter.ParticipantBreakdownViewHolder> {

    private Context context;
    private List<ParticipantBreakdown> participantBreakdowns;

    public ParticipantBreakdownAdapter(Context context, List<ParticipantBreakdown> participantBreakdowns) {
        this.context = context;
        this.participantBreakdowns = participantBreakdowns;
    }

    @NonNull
    @Override
    public ParticipantBreakdownViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_participant_breakdown, parent, false);
        return new ParticipantBreakdownViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ParticipantBreakdownViewHolder holder, int position) {
        ParticipantBreakdown breakdown = participantBreakdowns.get(position);
        holder.bind(breakdown);
    }

    @Override
    public int getItemCount() {
        return participantBreakdowns.size();
    }

    public class ParticipantBreakdownViewHolder extends RecyclerView.ViewHolder {
        TextView tvMemberName, tvAmountPaid, tvAmountOwed, tvNetBalance;

        public ParticipantBreakdownViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMemberName = itemView.findViewById(R.id.tvMemberName);
            tvAmountPaid = itemView.findViewById(R.id.tvAmountPaid);
            tvAmountOwed = itemView.findViewById(R.id.tvAmountOwed);
            tvNetBalance = itemView.findViewById(R.id.tvNetBalance);
        }

        public void bind(ParticipantBreakdown breakdown) {
            tvMemberName.setText(breakdown.getParticipantName());
            tvAmountPaid.setText("Paid: " + CurrencyUtils.formatAmount(breakdown.getAmountPaid(), context));
            tvAmountOwed.setText("Owes: " + CurrencyUtils.formatAmount(breakdown.getAmountOwed(), context));

            double netBalance = breakdown.getNetBalance();
            if (netBalance > 0) {
                tvNetBalance.setText("Owes " + CurrencyUtils.formatAmount(netBalance, context));
                tvNetBalance.setTextColor(ContextCompat.getColor(context, R.color.red));
            } else if (netBalance < 0) {
                tvNetBalance.setText("Gets back " + CurrencyUtils.formatAmount(Math.abs(netBalance), context));
                tvNetBalance.setTextColor(ContextCompat.getColor(context, R.color.green));
            } else {
                tvNetBalance.setText("Settled up");
                tvNetBalance.setTextColor(ContextCompat.getColor(context, R.color.gray));
            }
        }
    }
}
