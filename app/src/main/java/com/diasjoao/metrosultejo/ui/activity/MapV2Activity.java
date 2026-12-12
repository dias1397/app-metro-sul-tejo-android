package com.diasjoao.metrosultejo.ui.activity;

import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PointF;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.data.MapDataManager;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.ShapeAppearanceModel;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.LineString;
import org.maplibre.geojson.Point;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MapV2Activity extends AppCompatActivity {

    private static final String STYLE_LIGHT = "https://tiles.openfreemap.org/styles/bright";
    private static final String STYLE_DARK = "https://tiles.openfreemap.org/styles/dark";
    private static final LatLng INITIAL_CENTER = new LatLng(38.6678100, -9.1647400);
    private static final Map<String, Integer> LINE_COLORS = Map.of(
            "linha1", R.color.linha1,
            "linha2", R.color.linha2,
            "linha3", R.color.linha3
    );
    private static final int[] FILTER_BUTTON_IDS = {
            R.id.filter_all, R.id.filter_line_one, R.id.filter_line_two, R.id.filter_line_three
    };
    private static final int[] FILTER_LINE_COLORS = {
            0, R.color.linha1, R.color.linha2, R.color.linha3
    };

    private MapView mapView;
    private MapLibreMap mapLibreMap;
    private TextView mapStatus;
    private View stationCard;
    private TextView selectedStationName;
    private LinearLayout selectedStationLines;
    private GeoJsonSource selectedStationSource;
    private StationMarker selectedStation;
    private MapDataManager mapDataManager;
    private final Map<String, StationMarker> stationMarkers = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        MapLibre.getInstance(this);
        setContentView(R.layout.activity_map_v2);

        mapView = findViewById(R.id.map_view);
        mapStatus = findViewById(R.id.map_status);
        stationCard = findViewById(R.id.selected_station_card);
        selectedStationName = findViewById(R.id.selected_station_name);
        selectedStationLines = findViewById(R.id.selected_station_lines);
        mapDataManager = new MapDataManager(this);

        setupWindow();
        setupToolbar();
        setupLineFilters();
        setupMap(savedInstanceState);
        setupMapControls();
        setupStationCardDrag();
        ((AdView) findViewById(R.id.ad_view)).loadAd(new AdRequest.Builder().build());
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
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupLineFilters() {
        for (int i = 0; i < FILTER_BUTTON_IDS.length; i++) {
            MaterialButton button = findViewById(FILTER_BUTTON_IDS[i]);
            boolean selected = i == 0;
            button.setInsetTop(0);
            button.setInsetBottom(0);
            button.setBackgroundTintList(ColorStateList.valueOf(getColor(
                    selected ? R.color.colorPrimary : R.color.colorSurface)));
            button.setTextColor(getColor(
                    selected ? R.color.colorOnPrimary : R.color.line_chip_text));
            button.setStrokeColor(ColorStateList.valueOf(getColor(R.color.line_chip_border)));
            if (i > 0) {
                button.setIconTint(ColorStateList.valueOf(getColor(FILTER_LINE_COLORS[i])));
            }
        }
    }

    private void setupMap(Bundle savedInstanceState) {
        mapView.onCreate(savedInstanceState);
        mapView.addOnDidFailLoadingMapListener(error -> showMapError());
        mapView.getMapAsync(map -> {
            mapLibreMap = map;
            map.getUiSettings().setAttributionEnabled(false);
            map.getUiSettings().setLogoEnabled(false);
            map.setStyle(isNightMode() ? STYLE_DARK : STYLE_LIGHT, style -> {
                if (mapDataManager.getLines().isEmpty()) {
                    showMapError();
                    return;
                }
                addRouteLayers(style);
                addStationLayers(style);
                map.setCameraPosition(new org.maplibre.android.camera.CameraPosition.Builder()
                        .target(INITIAL_CENTER)
                        .zoom(13.5)
                        .build());
                map.addOnMapClickListener(point -> selectStationAt(point));
                mapStatus.setVisibility(View.GONE);
            });
        });
    }

    private void addRouteLayers(Style style) {
        for (MapDataManager.Line line : mapDataManager.getLines()) {
            Integer colorResource = LINE_COLORS.get(line.getColor());
            if (colorResource == null || line.getStations().size() < 2) continue;

            List<Point> points = new ArrayList<>();
            for (MapDataManager.Station station : line.getStations()) {
                points.add(routePoint(station.getGeoPoint().getLongitude(),
                        station.getGeoPoint().getLatitude(), line.getColor()));
            }

            String sourceId = "route-source-" + line.getColor();
            GeoJsonSource source = new GeoJsonSource(sourceId,
                    LineString.fromLngLats(points));
            style.addSource(source);

            LineLayer layer = new LineLayer("route-layer-" + line.getColor(), sourceId);
            layer.setProperties(
                    PropertyFactory.lineColor(colorHex(getColor(colorResource))),
                    PropertyFactory.lineWidth(4.0f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
            );
            style.addLayer(layer);
        }
    }

    private void addStationLayers(Style style) {
        stationMarkers.clear();
        List<MapDataManager.Line> lines = mapDataManager.getLines();
        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            MapDataManager.Line line = lines.get(lineIndex);
            for (MapDataManager.Station station : line.getStations()) {
                String key = canonicalName(station.getName());
                StationMarker marker = stationMarkers.get(key);
                if (marker == null) {
                    marker = new StationMarker(station.getName(),
                            station.getGeoPoint().getLongitude(),
                            station.getGeoPoint().getLatitude());
                    stationMarkers.put(key, marker);
                }
                marker.lineIndexes.add(lineIndex);
            }
        }

        List<Feature> stationFeatures = new ArrayList<>();
        for (Map.Entry<String, StationMarker> entry : stationMarkers.entrySet()) {
            StationMarker marker = entry.getValue();
            Feature feature = Feature.fromGeometry(Point.fromLngLat(marker.longitude, marker.latitude));
            feature.addStringProperty("name", marker.name);
            feature.addStringProperty("station_key", entry.getKey());
            stationFeatures.add(feature);
        }

        String stationSourceId = "stations-source";
        style.addSource(new GeoJsonSource(stationSourceId,
                FeatureCollection.fromFeatures(stationFeatures)));
        CircleLayer stationLayer = new CircleLayer("stations-layer", stationSourceId);
        stationLayer.setProperties(
                PropertyFactory.circleRadius(4.5f),
                PropertyFactory.circleColor("#FFFFFF"),
                PropertyFactory.circleStrokeColor("#000000"),
                PropertyFactory.circleStrokeWidth(1.5f)
        );
        style.addLayer(stationLayer);

        SymbolLayer labelLayer = new SymbolLayer("station-labels-layer", stationSourceId);
        labelLayer.setProperties(
                PropertyFactory.textField("{name}"),
                PropertyFactory.textSize(10.0f),
                PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textHaloColor("#17212B"),
                PropertyFactory.textHaloWidth(1.5f),
                PropertyFactory.textAnchor("left"),
                PropertyFactory.textOffset(new Float[]{0.8f, 0.0f}),
                PropertyFactory.textAllowOverlap(false)
        );
        style.addLayer(labelLayer);

        String selectedSourceId = "selected-station-source";
        selectedStationSource = new GeoJsonSource(selectedSourceId,
                FeatureCollection.fromFeatures(new ArrayList<>()));
        style.addSource(selectedStationSource);
        CircleLayer selectedLayer = new CircleLayer("selected-station-layer", selectedSourceId);
        selectedLayer.setProperties(
                PropertyFactory.circleRadius(8.0f),
                PropertyFactory.circleColor("#FFFFFF"),
                PropertyFactory.circleStrokeColor("#000000"),
                PropertyFactory.circleStrokeWidth(3.0f)
        );
        style.addLayer(selectedLayer);
    }

    private boolean selectStationAt(LatLng point) {
        if (mapLibreMap == null) return false;
        PointF screenPoint = mapLibreMap.getProjection().toScreenLocation(point);
        List<Feature> features = mapLibreMap.queryRenderedFeatures(screenPoint, "stations-layer");
        if (features.isEmpty()) return false;

        String stationKey = features.get(0).getStringProperty("station_key");
        for (MapDataManager.Line line : mapDataManager.getLines()) {
            for (MapDataManager.Station station : line.getStations()) {
                if (stationKey.equals(canonicalName(station.getName()))) {
                    selectStation(stationKey);
                    return true;
                }
            }
        }
        return false;
    }

    private void selectStation(String stationKey) {
        StationMarker station = null;
        for (MapDataManager.Line line : mapDataManager.getLines()) {
            for (MapDataManager.Station lineStation : line.getStations()) {
                String key = canonicalName(lineStation.getName());
                StationMarker marker = stationMarkers.get(key);
                if (marker != null && key.equals(stationKey)) {
                    station = marker;
                }
            }
        }
        if (station == null) return;

        selectedStation = station;
        Feature feature = Feature.fromGeometry(Point.fromLngLat(station.longitude, station.latitude));
        feature.addStringProperty("name", station.name);
        feature.addStringProperty("station_key", stationKey);
        if (selectedStationSource != null) selectedStationSource.setGeoJson(feature);

        selectedStationName.setText(station.name);
        bindStationLineChips(station);
        stationCard.setTranslationY(0);
        stationCard.setVisibility(View.VISIBLE);
    }

    private void bindStationLineChips(StationMarker station) {
        selectedStationLines.removeAllViews();
        int[] lineLabelResources = {R.string.line_1, R.string.line_2, R.string.line_3};
        for (int lineIndex : station.lineIndexes) {
            MaterialButton chip = new MaterialButton(this,
                    null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            chip.setText(lineLabelResources[lineIndex]);
            chip.setTextSize(11);
            chip.setTextColor(Color.WHITE);
            chip.setBackgroundTintList(ColorStateList.valueOf(getColor(FILTER_LINE_COLORS[lineIndex + 1])));
            chip.setStrokeWidth(0);
            chip.setCornerRadius(dp(18));
            chip.setInsetTop(0);
            chip.setInsetBottom(0);
            chip.setMinimumHeight(dp(30));
            chip.setMinHeight(dp(30));
            chip.setPadding(dp(10), 0, dp(10), 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            params.setMarginEnd(dp(6));
            selectedStationLines.addView(chip, params);
        }
    }

    private void setupStationCardDrag() {
        MaterialCardView card = (MaterialCardView) stationCard;
        card.setShapeAppearanceModel(ShapeAppearanceModel.builder()
                .setTopLeftCorner(CornerFamily.ROUNDED, dp(16))
                .setTopRightCorner(CornerFamily.ROUNDED, dp(16))
                .setBottomLeftCorner(CornerFamily.ROUNDED, 0)
                .setBottomRightCorner(CornerFamily.ROUNDED, 0)
                .build());

        View handle = findViewById(R.id.station_card_handle);
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float downY;
            private boolean dragging;
            private final int touchSlop = ViewConfiguration.get(MapV2Activity.this).getScaledTouchSlop();

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        stationCard.animate().cancel();
                        downY = event.getRawY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float delta = event.getRawY() - downY;
                        if (!dragging && delta > touchSlop) dragging = true;
                        if (dragging) {
                            stationCard.setTranslationY(Math.max(0, delta));
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        float distance = event.getRawY() - downY;
                        if (dragging && distance > dp(48)) {
                            dismissStationCard();
                        } else {
                            stationCard.animate().translationY(0).setDuration(160).start();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        stationCard.animate().translationY(0).setDuration(160).start();
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    private void dismissStationCard() {
        stationCard.animate()
                .translationY(stationCard.getHeight())
                .setDuration(160)
                .withEndAction(() -> {
                    stationCard.setVisibility(View.GONE);
                    stationCard.setTranslationY(0);
                    selectedStation = null;
                    if (selectedStationSource != null) {
                        selectedStationSource.setGeoJson(
                                FeatureCollection.fromFeatures(new ArrayList<>()));
                    }
                })
                .start();
    }

    private Point routePoint(double longitude, double latitude, String lineColor) {
        switch (lineColor) {
            case "linha1":
                longitude += 0.00012;
                break;
            case "linha2":
                latitude -= 0.00012;
                longitude -= 0.00012;
                break;
            case "linha3":
                latitude += 0.00012;
                longitude -= 0.00012;
                break;
            default:
                break;
        }
        return Point.fromLngLat(longitude, latitude);
    }

    private void setupMapControls() {
        findViewById(R.id.zoom_in).setOnClickListener(v -> {
            if (mapLibreMap != null) mapLibreMap.animateCamera(CameraUpdateFactory.zoomIn());
        });
        findViewById(R.id.zoom_out).setOnClickListener(v -> {
            if (mapLibreMap != null) mapLibreMap.animateCamera(CameraUpdateFactory.zoomOut());
        });
        findViewById(R.id.center_map).setOnClickListener(v -> {
            if (mapLibreMap != null) {
                mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngZoom(INITIAL_CENTER, 13.5));
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean isNightMode() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private void showMapError() {
        mapStatus.setText(R.string.map_v2_error);
        mapStatus.setVisibility(View.VISIBLE);
    }

    private String canonicalName(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    @NonNull
    private String colorHex(int color) {
        return String.format(Locale.ROOT, "#%06X", Color.red(color) << 16
                | Color.green(color) << 8 | Color.blue(color));
    }

    @Override
    protected void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        mapView.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        mapView.onStop();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        mapView.onDestroy();
        super.onDestroy();
    }

    private static final class StationMarker {
        final String name;
        final double longitude;
        final double latitude;
        final List<Integer> lineIndexes = new ArrayList<>();

        StationMarker(String name, double longitude, double latitude) {
            this.name = name;
            this.longitude = longitude;
            this.latitude = latitude;
        }
    }
}
