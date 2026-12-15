package com.diasjoao.metrosultejo.feature.schedule;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.data.schedule.model.Station;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TimetableStationAdapter extends RecyclerView.Adapter<TimetableStationAdapter.StationViewHolder> {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private final TimetableScrollSynchronizer scrollSync;
    private List<Station> stations = Collections.emptyList();
    private int lineColor;

    public TimetableStationAdapter(TimetableScrollSynchronizer scrollSync) {
        this.scrollSync = scrollSync;
    }

    public void submitStations(List<Station> stations, int lineColor) {
        this.stations = stations == null ? Collections.emptyList() : stations;
        this.lineColor = lineColor;
        notifyDataSetChanged();
        scrollSync.reset();
    }

    @NonNull
    @Override
    public StationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_timetable_station, parent, false);
        return new StationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StationViewHolder holder, int position) {
        Station station = stations.get(position);
        holder.stationName.setText(station.getName());
        holder.lineAccent.setBackgroundColor(lineColor);
        holder.itemView.setBackgroundColor(holder.itemView.getContext().getColor(
                position % 2 == 0 ? R.color.rowPrimary : R.color.rowAlternate));

        List<String> times = new ArrayList<>();
        for (LocalDateTime time : station.getConvertedTimes()) {
            times.add(time.format(TIME_FORMAT));
        }
        holder.timeAdapter.submitTimes(times);
        scrollSync.add(holder.times);
    }

    @Override
    public void onViewRecycled(@NonNull StationViewHolder holder) {
        scrollSync.remove(holder.times);
        super.onViewRecycled(holder);
    }

    @Override
    public int getItemCount() {
        return stations.size();
    }

    static final class StationViewHolder extends RecyclerView.ViewHolder {
        final TextView stationName;
        final View lineAccent;
        final RecyclerView times;
        final DepartureTimeAdapter timeAdapter;

        StationViewHolder(@NonNull View itemView) {
            super(itemView);
            stationName = itemView.findViewById(R.id.station_name);
            lineAccent = itemView.findViewById(R.id.line_accent);
            times = itemView.findViewById(R.id.station_times);
            times.setLayoutManager(new LinearLayoutManager(
                    itemView.getContext(), RecyclerView.HORIZONTAL, false));
            times.setNestedScrollingEnabled(false);
            timeAdapter = new DepartureTimeAdapter();
            times.setAdapter(timeAdapter);
        }
    }
}
