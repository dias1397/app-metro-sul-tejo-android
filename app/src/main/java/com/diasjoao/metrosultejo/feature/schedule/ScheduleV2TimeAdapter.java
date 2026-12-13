package com.diasjoao.metrosultejo.feature.schedule;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;

import java.util.Collections;
import java.util.List;

public class ScheduleV2TimeAdapter extends RecyclerView.Adapter<ScheduleV2TimeAdapter.TimeViewHolder> {

    private List<String> times = Collections.emptyList();

    public void submitTimes(List<String> times) {
        this.times = times == null ? Collections.emptyList() : times;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView textView = new TextView(parent.getContext());
        textView.setLayoutParams(new ViewGroup.LayoutParams(dp(parent, 60), ViewGroup.LayoutParams.MATCH_PARENT));
        textView.setGravity(Gravity.CENTER);
        textView.setIncludeFontPadding(false);
        textView.setTextSize(13);
        textView.setTextColor(parent.getContext().getColor(R.color.colorOnSurface));
        return new TimeViewHolder(textView);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeViewHolder holder, int position) {
        holder.time.setText(times.get(position));
    }

    @Override
    public int getItemCount() {
        return times.size();
    }

    private int dp(ViewGroup parent, int value) {
        return Math.round(value * parent.getResources().getDisplayMetrics().density);
    }

    static final class TimeViewHolder extends RecyclerView.ViewHolder {
        final TextView time;

        TimeViewHolder(@NonNull View itemView) {
            super(itemView);
            time = (TextView) itemView;
        }
    }
}
