package com.safeherai.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safeherai.R;
import com.safeherai.model.SafetyTip;

import java.util.List;

public class SafetyTipAdapter extends RecyclerView.Adapter<SafetyTipAdapter.SafetyTipViewHolder> {

    private List<SafetyTip> safetyTipList;

    public SafetyTipAdapter(List<SafetyTip> safetyTipList) {
        this.safetyTipList = safetyTipList;
    }

    @NonNull
    @Override
    public SafetyTipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_safety_tip, parent, false);
        return new SafetyTipViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SafetyTipViewHolder holder, int position) {
        SafetyTip safetyTip = safetyTipList.get(position);
        holder.tvSafetyTipTitle.setText(safetyTip.getTitle());

        // Dynamically add tip entries
        holder.llTipEntries.removeAllViews(); // Clear previous views
        for (String tip : safetyTip.getTips()) {
            TextView tipView = new TextView(holder.itemView.getContext());
            tipView.setText("• " + tip);
            tipView.setTextAppearance(R.style.TextAppearance_App_CardTitle);
            tipView.setPadding(0, 4, 0, 4);
            holder.llTipEntries.addView(tipView);
        }
    }

    @Override
    public int getItemCount() {
        return safetyTipList.size();
    }

    public static class SafetyTipViewHolder extends RecyclerView.ViewHolder {
        TextView tvSafetyTipTitle;
        LinearLayout llTipEntries;

        public SafetyTipViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSafetyTipTitle = itemView.findViewById(R.id.tvSafetyTipTitle);
            llTipEntries = itemView.findViewById(R.id.llTipEntries);
        }
    }
}
