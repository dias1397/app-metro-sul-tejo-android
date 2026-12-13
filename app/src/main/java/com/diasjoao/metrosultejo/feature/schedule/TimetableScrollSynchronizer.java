package com.diasjoao.metrosultejo.feature.schedule;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public class TimetableScrollSynchronizer {

    private final Set<RecyclerView> recyclers = Collections.newSetFromMap(new IdentityHashMap<>());
    private int scrollOffset;
    private boolean syncing;

    private final RecyclerView.OnScrollListener listener = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
            if (syncing || dx == 0) return;
            syncing = true;
            scrollOffset = Math.max(0, scrollOffset + dx);
            for (RecyclerView other : recyclers) {
                if (other != recyclerView) other.scrollBy(dx, 0);
            }
            syncing = false;
        }
    };

    public void add(RecyclerView recyclerView) {
        if (!recyclers.add(recyclerView)) return;
        recyclerView.addOnScrollListener(listener);
        recyclerView.post(() -> {
            if (!recyclers.contains(recyclerView) || scrollOffset == 0) return;
            recyclerView.removeOnScrollListener(listener);
            recyclerView.scrollBy(scrollOffset, 0);
            recyclerView.addOnScrollListener(listener);
        });
    }

    public void remove(RecyclerView recyclerView) {
        if (recyclers.remove(recyclerView)) recyclerView.removeOnScrollListener(listener);
    }

    public void reset() {
        scrollOffset = 0;
        syncing = true;
        for (RecyclerView recyclerView : recyclers) {
            recyclerView.post(() -> {
                if (recyclerView.getLayoutManager() instanceof LinearLayoutManager) {
                    ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
                }
            });
        }
        syncing = false;
    }
}
