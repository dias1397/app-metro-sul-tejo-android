package com.diasjoao.metrosultejo.ui.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.material.appbar.MaterialToolbar;

public class LiveV2Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_live_v2);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        getWindow().setStatusBarColor(getResources().getColor(R.color.colorPrimaryVariant, null));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new DummyAdapter());

        ((AdView) findViewById(R.id.adView)).loadAd(new AdRequest.Builder().build());
    }

    // Temporary: removed in step 2, when real data comes in
    private static class DummyAdapter extends RecyclerView.Adapter<DummyAdapter.VH> {
        private final String[] times = {"23:00", "23:15", "23:30", "23:45", "00:00"};
        private final int[] minutes = {25, 40, 55, 70, 85};

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_live_departure, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            h.time.setText(times[position]);
            boolean show = minutes[position] <= 60;   // the 60-minute rule
            h.badge.setVisibility(show ? View.VISIBLE : View.GONE);
            h.badge.setText(h.itemView.getContext()
                    .getString(R.string.live_minutes_badge, minutes[position]));
        }

        @Override
        public int getItemCount() { return times.length; }

        static class VH extends RecyclerView.ViewHolder {
            final TextView time, badge;
            VH(View v) {
                super(v);
                time = v.findViewById(R.id.time);
                badge = v.findViewById(R.id.badge);
            }
        }
    }
}
