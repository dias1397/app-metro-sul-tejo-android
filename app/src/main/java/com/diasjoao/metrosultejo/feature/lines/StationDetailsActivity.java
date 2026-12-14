package com.diasjoao.metrosultejo.feature.lines;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.data.map.MapDataManager;
import com.diasjoao.metrosultejo.feature.departures.DeparturesActivity;
import com.diasjoao.metrosultejo.feature.map.NetworkMapActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.appbar.MaterialToolbar;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StationDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_LINE_ID = "lineId";
    public static final String EXTRA_STATION_ID = "stationId";

    private static final int[] LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations,
            R.array.line_21_stations, R.array.line_22_stations,
            R.array.line_31_stations, R.array.line_32_stations
    };
    private static final int[] UNIQUE_LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_21_stations, R.array.line_31_stations
    };
    private static final int[] UNIQUE_LINE_COLORS = {
            R.color.linha1, R.color.linha2, R.color.linha3
    };
    private static final int[] UNIQUE_LINE_LABELS = {
            R.string.line_1, R.string.line_2, R.string.line_3
    };
    private static final int[] UNIQUE_LINE_DIRECTIONS = {
            R.string.line_11_name, R.string.line_21_name, R.string.line_31_name
    };
    private static final int[] ROUTE_LINE_LABELS = {
            R.string.line_1, R.string.line_1,
            R.string.line_2, R.string.line_2,
            R.string.line_3, R.string.line_3
    };
    private static final Map<String, Integer> MAP_LINE_COLORS = Map.of(
            "linha1", R.color.linha1,
            "linha2", R.color.linha2,
            "linha3", R.color.linha3
    );
    private static final double DEFAULT_LATITUDE = 38.6662430;
    private static final double DEFAULT_LONGITUDE = -9.1779545;

    private int selectedLineId;
    private int stationIndex;
    private String stationName;
    private LinearLayout servedLines;
    private MapView mapPreview;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_station_details);

        if (!readSelection()) {
            finish();
            return;
        }

        setupWindow();
        setupToolbar();
        setupStationContent();
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.routes_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    private boolean readSelection() {
        Intent intent = getIntent();
        selectedLineId = intent.getIntExtra(EXTRA_LINE_ID, 0);
        stationIndex = intent.getIntExtra(EXTRA_STATION_ID, -1);
        if (selectedLineId < 1 || selectedLineId > LINE_STATIONS.length) return false;
        String[] stations = getResources().getStringArray(LINE_STATIONS[selectedLineId - 1]);
        if (stationIndex < 0 || stationIndex >= stations.length) return false;
        stationName = stations[stationIndex];
        return true;
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        int toolbarBaseHeight = toolbar.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            ViewGroup.LayoutParams toolbarParams = toolbar.getLayoutParams();
            toolbarParams.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(toolbarParams);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);

            view.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(stationName);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupStationContent() {
        ImageView image = findViewById(R.id.station_image);
        servedLines = findViewById(R.id.served_lines);
        mapPreview = findViewById(R.id.map_preview);

        image.setContentDescription(getString(R.string.station_image_description, stationName));
        mapPreview.setContentDescription(getString(R.string.station_map_preview_description, stationName));
        int imageResource = getResources().getIdentifier(
                "station_" + imageSlug(stationName), "drawable", getPackageName());
        if (imageResource != 0) {
            image.setImageResource(imageResource);
        } else {
            image.setVisibility(View.GONE);
        }

        addServedLineRows();
        setupMapPreview();
        View.OnClickListener openMap = v -> {
            Intent intent = new Intent(this, NetworkMapActivity.class);
            intent.putExtra(NetworkMapActivity.EXTRA_STATION_NAME, stationName);
            startActivity(intent);
        };
        findViewById(R.id.map_preview_card).setOnClickListener(openMap);
        findViewById(R.id.map_preview_action).setOnClickListener(openMap);
        findViewById(R.id.next_departures_button).setOnClickListener(v -> showDepartureRoutes());
    }

    private void showDepartureRoutes() {
        List<StationRoute> routes = getDepartureRoutes();
        if (routes.isEmpty()) {
            android.widget.Toast.makeText(this, R.string.station_departures_unavailable,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        String[] routeLabels = new String[routes.size()];
        for (int i = 0; i < routes.size(); i++) {
            StationRoute route = routes.get(i);
            routeLabels[i] = getString(R.string.station_departures_route,
                    getString(ROUTE_LINE_LABELS[route.lineId - 1]),
                    stationName,
                    route.destination);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.station_departures_choose_route)
                .setItems(routeLabels, (dialog, which) -> openDepartures(routes.get(which)))
                .show();
    }

    private List<StationRoute> getDepartureRoutes() {
        List<StationRoute> routes = new ArrayList<>();
        for (int lineIndex = 0; lineIndex < LINE_STATIONS.length; lineIndex++) {
            String[] stations = getResources().getStringArray(LINE_STATIONS[lineIndex]);
            int currentStationIndex = indexOfStation(stations, stationName);
            if (currentStationIndex < 0 || currentStationIndex == stations.length - 1) continue;

            routes.add(new StationRoute(lineIndex + 1, currentStationIndex,
                    stations[stations.length - 1]));
        }
        return routes;
    }

    private void openDepartures(StationRoute route) {
        Intent intent = new Intent(this, DeparturesActivity.class);
        intent.putExtra(EXTRA_LINE_ID, route.lineId);
        intent.putExtra(EXTRA_STATION_ID, route.stationIndex);
        startActivity(intent);
    }

    private static class StationRoute {
        final int lineId;
        final int stationIndex;
        final String destination;

        StationRoute(int lineId, int stationIndex, String destination) {
            this.lineId = lineId;
            this.stationIndex = stationIndex;
            this.destination = destination;
        }
    }

    private void addServedLineRows() {
        for (int lineIndex = 0; lineIndex < UNIQUE_LINE_STATIONS.length; lineIndex++) {
            String[] stations = getResources().getStringArray(UNIQUE_LINE_STATIONS[lineIndex]);
            if (indexOfStation(stations, stationName) < 0) continue;

            int lineColor = getColor(UNIQUE_LINE_COLORS[lineIndex]);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(10), dp(4), dp(10));

            View stripe = new View(this);
            stripe.setBackgroundColor(lineColor);
            LinearLayout.LayoutParams stripeParams = new LinearLayout.LayoutParams(dp(4), dp(28));
            stripeParams.setMarginEnd(dp(12));
            row.addView(stripe, stripeParams);

            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);

            TextView lineName = new TextView(this);
            lineName.setText(getString(UNIQUE_LINE_LABELS[lineIndex]));
            lineName.setTextColor(getColor(R.color.colorOnSurface));
            lineName.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.app_row_text_size));
            lineName.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView direction = new TextView(this);
            direction.setText(getString(UNIQUE_LINE_DIRECTIONS[lineIndex]));
            direction.setTextColor(getColor(R.color.colorOnSurface));
            direction.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.app_supporting_text_size));

            labels.addView(lineName);
            labels.addView(direction);
            row.addView(labels);
            servedLines.addView(row);
        }
    }

    private void setupMapPreview() {
        Configuration.getInstance().setUserAgentValue(getPackageName());
        mapPreview.setTileSource(TileSourceFactory.MAPNIK);
        mapPreview.setMultiTouchControls(false);
        mapPreview.setBuiltInZoomControls(false);

        Drawable markerDrawable = ResourcesCompat.getDrawable(getResources(), R.drawable.ic_map_marker, null);
        MapDataManager mapDataManager = new MapDataManager(this);
        GeoPoint selectedStation = null;

        for (MapDataManager.Line line : mapDataManager.getLines()) {
            int lineColor = getColor(MAP_LINE_COLORS.getOrDefault(line.getColor(), R.color.Black));
            Polyline polyline = new Polyline();
            polyline.setColor(lineColor);
            polyline.setWidth(dp(4));

            List<GeoPoint> points = new ArrayList<>();
            for (MapDataManager.Station station : line.getStations()) {
                GeoPoint point = station.getGeoPoint().clone();
                offsetPreviewPoint(point, line.getColor());
                points.add(point);
                if (indexOfStation(new String[]{station.getName()}, stationName) >= 0) {
                    selectedStation = station.getGeoPoint().clone();
                }
            }
            polyline.setPoints(points);
            mapPreview.getOverlays().add(polyline);
        }
        if (selectedStation == null) {
            selectedStation = new GeoPoint(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
        } else if (markerDrawable != null) {
            Marker marker = new Marker(mapPreview);
            marker.setPosition(selectedStation);
            marker.setTitle(stationName);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            marker.setIcon(markerDrawable);
            mapPreview.getOverlays().add(marker);
        }

        mapPreview.getController().setZoom(15.5);
        mapPreview.getController().setCenter(selectedStation);
        mapPreview.invalidate();
    }

    private void offsetPreviewPoint(GeoPoint point, String lineColor) {
        if ("linha1".equals(lineColor)) {
            point.setLongitude(point.getLongitude() + 0.0002);
        } else if ("linha2".equals(lineColor)) {
            point.setLatitude(point.getLatitude() - 0.0002);
            point.setLongitude(point.getLongitude() - 0.0002);
        } else if ("linha3".equals(lineColor)) {
            point.setLatitude(point.getLatitude() + 0.0002);
            point.setLongitude(point.getLongitude() - 0.0002);
        }
    }

    private int indexOfStation(String[] stations, String name) {
        String normalizedName = normalizeStation(name);
        for (int i = 0; i < stations.length; i++) {
            if (TextUtils.equals(normalizedName, normalizeStation(stations[i]))) return i;
        }
        return -1;
    }

    private String normalizeStation(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
        return switch (normalized) {
            case "stamaro" -> "santoamaro";
            case "sjoaobaptista" -> "saojoaobatista";
            case "montedecaparica" -> "montedacaparica";
            default -> normalized;
        };
    }

    private String imageSlug(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapPreview != null) mapPreview.onResume();
        if (ads != null) ads.resume();
    }

    @Override
    protected void onPause() {
        if (mapPreview != null) mapPreview.onPause();
        if (ads != null) ads.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mapPreview != null) mapPreview.onDetach();
        if (ads != null) ads.destroy();
        super.onDestroy();
    }
}
