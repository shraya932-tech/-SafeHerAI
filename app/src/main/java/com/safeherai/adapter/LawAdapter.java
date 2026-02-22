package com.safeherai.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safeherai.R;
import com.safeherai.model.Law;

import java.util.List;

public class LawAdapter extends RecyclerView.Adapter<LawAdapter.LawViewHolder> {

    private List<Law> lawList;

    public LawAdapter(List<Law> lawList) {
        this.lawList = lawList;
    }

    @NonNull
    @Override
    public LawViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_law, parent, false);
        return new LawViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LawViewHolder holder, int position) {
        Law law = lawList.get(position);
        // Corrected: Use both getSection() and getTitle()
        holder.txtLawTitle.setText(law.getSection() + ": " + law.getTitle());
        holder.txtLawDescription.setText(law.getDescription());
    }

    @Override
    public int getItemCount() {
        return lawList.size();
    }

    static class LawViewHolder extends RecyclerView.ViewHolder {
        TextView txtLawTitle;
        TextView txtLawDescription;

        public LawViewHolder(@NonNull View itemView) {
            super(itemView);
            txtLawTitle = itemView.findViewById(R.id.txtLawTitle);
            txtLawDescription = itemView.findViewById(R.id.txtLawDescription);
        }
    }
}
