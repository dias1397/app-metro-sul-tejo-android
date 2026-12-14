package com.diasjoao.metrosultejo.feature.tariffs;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.data.tariffs.TariffPriceFormatter;
import com.diasjoao.metrosultejo.data.tariffs.model.TariffCategory;
import com.diasjoao.metrosultejo.data.tariffs.model.Tariff;
import com.diasjoao.metrosultejo.feature.tariffs.TariffDetailsActivity;

import java.util.ArrayList;
import java.util.List;

public class TariffAdapter extends RecyclerView.Adapter<TariffAdapter.GroupViewHolder> {

    private final Context context;
    private final List<Tariff> tariffs;
    private final List<Row> rows = new ArrayList<>();

    public TariffAdapter(Context context, List<Tariff> tariffs) {
        this.context = context;
        this.tariffs = tariffs;
        setCategory(null);
    }

    public void setCategory(TariffCategory category) {
        rows.clear();

        TariffCategory[] categories = category == null
                ? TariffCategory.values()
                : new TariffCategory[]{category};

        for (TariffCategory current : categories) {
            List<Tariff> grouped = new ArrayList<>();
            for (Tariff tariff : tariffs) {
                if (tariff.getCategory() == current) {
                    grouped.add(tariff);
                }
            }
            if (!grouped.isEmpty()) rows.add(new Row(current, grouped));
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tariff_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        Row row = rows.get(position);
        holder.title.setText(sectionTitle(row.category));
        bindGroup(holder, row.tariffs);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private String sectionTitle(TariffCategory category) {
        switch (category) {
            case PASSES:
                return context.getString(R.string.tariffs_v2_filter_passes);
            case COMPLEMENTOS:
                return context.getString(R.string.tariffs_v2_filter_complements);
            case NAVEGANTE:
                return context.getString(R.string.tariffs_v2_filter_navegante);
            case BILHETES:
            default:
                return context.getString(R.string.tariffs_v2_filter_tickets);
        }
    }

    private void bindGroup(GroupViewHolder holder, List<Tariff> tariffs) {
        holder.rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(holder.rows.getContext());

        for (int i = 0; i < tariffs.size(); i++) {
            Tariff tariff = tariffs.get(i);
            View row = inflater.inflate(R.layout.item_tariff, holder.rows, false);
            TextView name = row.findViewById(R.id.tariff_name);
            TextView price = row.findViewById(R.id.tariff_price);
            TextView freeBadge = row.findViewById(R.id.tariff_free_badge);
            name.setText(tariff.getTitle());
            boolean isFree = tariff.isFree();
            price.setText(isFree ? null : TariffPriceFormatter.format(tariff.getPrice()));
            price.setVisibility(isFree ? View.GONE : View.VISIBLE);
            freeBadge.setVisibility(isFree ? View.VISIBLE : View.GONE);
            row.setOnClickListener(v -> {
                Intent intent = new Intent(context, TariffDetailsActivity.class);
                intent.putExtra(TariffDetailsActivity.EXTRA_TARIFF_INDEX, tariff.getSourceIndex());
                context.startActivity(intent);
            });
            holder.rows.addView(row);

            if (i < tariffs.size() - 1) {
                View divider = new View(holder.rows.getContext());
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        context.getResources().getDimensionPixelSize(R.dimen.app_divider_height)));
                divider.setBackgroundColor(context.getResources().getColor(
                        R.color.app_divider, context.getTheme()));
                holder.rows.addView(divider);
            }
        }
    }

    static class Row {
        final TariffCategory category;
        final List<Tariff> tariffs;

        Row(TariffCategory category, List<Tariff> tariffs) {
            this.category = category;
            this.tariffs = tariffs;
        }
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final LinearLayout rows;

        GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.section_title);
            rows = itemView.findViewById(R.id.tariff_group_rows);
        }
    }
}
