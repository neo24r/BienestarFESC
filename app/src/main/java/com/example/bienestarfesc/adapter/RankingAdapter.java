package com.example.bienestarfesc.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bienestarfesc.R;
import com.example.bienestarfesc.model.AppUsage; // Importación de tu modelo
import java.util.List;

public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(AppUsage usage, int position);
    }

    private final Context context;
    private final List<AppUsage> list;
    private final long maxTime;
    private final OnItemClickListener listener;

    public RankingAdapter(Context context, List<AppUsage> list, long maxTime, OnItemClickListener listener) {
        this.context = context;
        this.list = list;
        this.maxTime = maxTime;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_ranking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppUsage usage = list.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));
        holder.tvName.setText(usage.getAppName());
        holder.tvTime.setText(usage.getFormattedTime());

        int pct = maxTime > 0 ? (int) (usage.getTotalTimeInForeground() * 100 / maxTime) : 0;
        holder.tvPct.setText(pct + "%");
        holder.progressBar.setProgress(pct);

        // app icon
        try {
            Drawable icon = context.getPackageManager().getApplicationIcon(usage.getPackageName());
            holder.ivIcon.setImageDrawable(icon);
        } catch (Exception e) {
            // CORREGIDO: Usamos el icono genérico por defecto de Android sin descargar nada
            holder.ivIcon.setImageResource(android.R.drawable.sym_def_app_icon);
        }

        // over limit indicator
        if (usage.isOverLimit()) {
            holder.tvLimitBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvLimitBadge.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(usage, position));
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvRank, tvName, tvTime, tvPct, tvLimitBadge;
        ImageView ivIcon;
        ProgressBar progressBar;

        VH(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_rank);
            tvName = itemView.findViewById(R.id.tv_app_name);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvPct = itemView.findViewById(R.id.tv_pct);
            ivIcon = itemView.findViewById(R.id.iv_icon);
            progressBar = itemView.findViewById(R.id.progress_bar);
            tvLimitBadge = itemView.findViewById(R.id.tv_limit_badge);
        }
    }
}