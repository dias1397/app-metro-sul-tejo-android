package com.diasjoao.metrosultejo.feature.schedule;

import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;

import java.util.Collections;
import java.util.List;

public class DepartureTimeAdapter extends RecyclerView.Adapter<DepartureTimeAdapter.TimeViewHolder> {

    private List<String> times = Collections.emptyList();

    public void submitTimes(List<String> times) {
        this.times = times == null ? Collections.emptyList() : times;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView textView = new TextView(parent.getContext());
        textView.setLayoutParams(new ViewGroup.LayoutParams(
                parent.getResources().getDimensionPixelSize(R.dimen.schedule_departure_time_cell_width),
                ViewGroup.LayoutParams.MATCH_PARENT));
        textView.setGravity(Gravity.CENTER);
        textView.setIncludeFontPadding(false);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                parent.getResources().getDimension(R.dimen.schedule_departure_time_size));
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

    static final class TimeViewHolder extends RecyclerView.ViewHolder {
        final TextView time;

        TimeViewHolder(@NonNull View itemView) {
            super(itemView);
            time = (TextView) itemView;
        }
    }
}
