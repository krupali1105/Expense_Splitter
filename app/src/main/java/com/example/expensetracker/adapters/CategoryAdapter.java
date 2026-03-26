package com.example.expensetracker.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.database.DatabaseHelper;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
    private Context context;
    private List<String> categories;
    private int groupId;
    private OnCategoryClickListener listener;
    private DatabaseHelper databaseHelper;

    public interface OnCategoryClickListener {
        void onCategoryClick(String category);
    }

    public CategoryAdapter(Context context, List<String> categories, int groupId) {
        this.context = context;
        this.categories = categories;
        this.groupId = groupId;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public void setOnCategoryClickListener(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void updateCategories(List<String> newCategories) {
        this.categories = newCategories;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        String category = categories.get(position);
        holder.bind(category);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class CategoryViewHolder extends RecyclerView.ViewHolder {
        private TextView tvCategoryName;
        private TextView tvExpenseCount;
        private TextView tvTotalAmount;
        private ImageView ivCategoryIcon;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvExpenseCount = itemView.findViewById(R.id.tvExpenseCount);
            tvTotalAmount = itemView.findViewById(R.id.tvTotalAmount);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onCategoryClick(categories.get(position));
                    }
                }
            });
        }

        public void bind(String category) {
            tvCategoryName.setText(category);
            int count = databaseHelper.getExpensesByCategory(groupId, category).size();
            tvExpenseCount.setText(count + (count == 1 ? " expense" : " expenses"));
            
            double total = databaseHelper.getCategoryTotal(groupId, category);
            tvTotalAmount.setText(com.example.expensetracker.utils.CurrencyUtils.formatAmount(total, context));
            
            // Set icon based on category with more options
            String catLower = category.toLowerCase();
            if (catLower.contains("food") || catLower.contains("dining") || catLower.contains("restaurant")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_today); // Substitute with better if available
            } else if (catLower.contains("travel") || catLower.contains("transport") || catLower.contains("car") || catLower.contains("fuel")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_send);
            } else if (catLower.contains("shopping") || catLower.contains("groceries")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_save);
            } else if (catLower.contains("health") || catLower.contains("medical") || catLower.contains("doctor")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_call);
            } else if (catLower.contains("entertainment") || catLower.contains("fun") || catLower.contains("movie")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_slideshow);
            } else if (catLower.contains("services") || catLower.contains("bill") || catLower.contains("rent")) {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_agenda);
            } else {
                ivCategoryIcon.setImageResource(android.R.drawable.ic_menu_directions);
            }
        }
    }
}
