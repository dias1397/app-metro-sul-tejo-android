package com.diasjoao.metrosultejo.feature.departures;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.feature.departures.DeparturesUi.Row;

import java.time.format.DateTimeFormatter;

public class UpcomingDeparturesAdapter extends ListAdapter<Row, UpcomingDeparturesAdapter.VH> {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final DiffUtil.ItemCallback<Row> DIFF = new DiffUtil.ItemCallback<Row>() {
        @Override
        public boolean areItemsTheSame(@NonNull Row a, @NonNull Row b) {
            return a.time.equals(b.time);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Row a, @NonNull Row b) {
            return a.equals(b);
        }
    };

    public UpcomingDeparturesAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_departure, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Row row = getItem(position);
        h.time.setText(row.time.format(TIME_FMT));
        h.badge.setVisibility(row.showBadge() ? View.VISIBLE : View.GONE);
        h.badge.setText(h.itemView.getContext().getString(R.string.live_minutes_badge, row.minutes));
        h.divider.setVisibility(position == getItemCount() - 1 ? View.GONE : View.VISIBLE);
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView time, badge;
        final View divider;

        VH(View v) {
            super(v);
            time = v.findViewById(R.id.time);
            badge = v.findViewById(R.id.badge);
            divider = v.findViewById(R.id.divider);
        }
    }
}