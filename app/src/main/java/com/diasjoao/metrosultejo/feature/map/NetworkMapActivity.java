package com.diasjoao.metrosultejo.feature.map;

import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PointF;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.FilterChipStyler;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.data.map.MapDataManager;
import com.diasjoao.metrosultejo.feature.departures.DeparturesActivity;
import com.diasjoao.metrosultejo.feature.lines.StationDetailsActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.ShapeAppearanceModel;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.location.LocationComponent;
import org.maplibre.android.location.LocationComponentActivationOptions;
import org.maplibre.android.location.modes.CameraMode;
import org.maplibre.android.location.modes.RenderMode;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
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

public class NetworkMapActivity extends AppCompatActivity {

    public static final String EXTRA_STATION_NAME = "stationName";

    private static final String STYLE_LIGHT = "https://tiles.openfreemap.org/styles/bright";
    private static final String STYLE_DARK = "https://tiles.openfreemap.org/styles/fiord";
    private static final LatLng INITIAL_CENTER = new LatLng(38.6678100, -9.1647400);
    private static final int[] FORWARD_LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_21_stations, R.array.line_31_stations
    };
    private static final int[] ROUTE_LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations,
            R.array.line_21_stations, R.array.line_22_stations,
            R.array.line_31_stations, R.array.line_32_stations
    };
    private static final int[] ROUTE_LINE_LABELS = {
            R.string.line_1, R.string.line_1,
            R.string.line_2, R.string.line_2,
            R.string.line_3, R.string.line_3
    };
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
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private TextView mapStatus;
    private View stationCard;
    private TextView selectedStationName;
    private LinearLayout selectedStationLines;
    private GeoJsonSource stationSource;
    private GeoJsonSource selectedStationSource;
    private StationMarker selectedStation;
    private int selectedLineFilter = -1;
    private boolean locationRequested;
    private MapDataManager mapDataManager;
    private final Map<String, StationMarker> stationMarkers = new LinkedHashMap<>();
    private final Map<Integer, LineLayer> routeLayers = new LinkedHashMap<>();
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        MapLibre.getInstance(this);
        setContentView(R.layout.activity_network_map);

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                    if (hasLocationPermission()) {
                        locationRequested = true;
                        enableUserLocation();
                    } else {
                        Toast.makeText(this, R.string.map_v2_location_permission_denied,
                                Toast.LENGTH_SHORT).show();
                    }
                });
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
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.map_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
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

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    private void setupLineFilters() {
        for (int i = 0; i < FILTER_BUTTON_IDS.length; i++) {
            final int filterIndex = i - 1;
            MaterialButton button = findViewById(FILTER_BUTTON_IDS[i]);
            button.setOnClickListener(v -> selectLineFilter(filterIndex));
        }
        updateLineFilterChips();
    }

    private void updateLineFilterChips() {
        int selectedButton = selectedLineFilter + 1;
        for (int i = 0; i < FILTER_BUTTON_IDS.length; i++) {
            boolean selected = i == selectedButton;
            MaterialButton button = findViewById(FILTER_BUTTON_IDS[i]);
            int selectedColor = i == 0 ? R.color.colorPrimary : FILTER_LINE_COLORS[i];
            int iconColor = i == 0 ? R.color.colorPrimary : FILTER_LINE_COLORS[i];
            FilterChipStyler.apply(this, button, selected, selectedColor, iconColor);
        }
    }

    private void selectLineFilter(int lineIndex) {
        selectedLineFilter = lineIndex;
        updateLineFilterChips();
        applyLineFilter();
    }

    private void applyLineFilter() {
        if (mapLibreMap == null || mapLibreMap.getStyle() == null || stationSource == null) return;
        int lineIndex = selectedLineFilter;

        for (Map.Entry<Integer, LineLayer> entry : routeLayers.entrySet()) {
            boolean visible = lineIndex < 0 || entry.getKey() == lineIndex;
            entry.getValue().setProperties(PropertyFactory.visibility(
                    visible ? Property.VISIBLE : Property.NONE));
        }

        List<Feature> visibleStations = new ArrayList<>();
        for (Map.Entry<String, StationMarker> entry : stationMarkers.entrySet()) {
            StationMarker station = entry.getValue();
            if (lineIndex < 0 || station.lineIndexes.contains(lineIndex)) {
                Feature feature = stationFeature(entry.getKey(), station);
                visibleStations.add(feature);
            }
        }
        stationSource.setGeoJson(FeatureCollection.fromFeatures(visibleStations));

        if (selectedStation != null && lineIndex >= 0
                && !selectedStation.lineIndexes.contains(lineIndex)) {
            clearStationSelection();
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
                applyLineFilter();
                map.setCameraPosition(new org.maplibre.android.camera.CameraPosition.Builder()
                        .target(INITIAL_CENTER)
                        .zoom(13.5)
                        .build());
                map.addOnMapClickListener(point -> selectStationAt(point));
                mapStatus.setVisibility(View.GONE);
                String initialStation = getIntent().getStringExtra(EXTRA_STATION_NAME);
                if (initialStation != null) {
                    String stationKey = canonicalName(initialStation);
                    if (stationMarkers.containsKey(stationKey)) {
                        selectStation(stationKey);
                    }
                }
                if (locationRequested && hasLocationPermission()) enableUserLocation();
            });
        });
    }

    private void addRouteLayers(Style style) {
        List<MapDataManager.Line> lines = mapDataManager.getLines();
        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            MapDataManager.Line line = lines.get(lineIndex);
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
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            );
            style.addLayer(layer);
            routeLayers.put(lineIndex, layer);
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
            stationFeatures.add(stationFeature(entry.getKey(), entry.getValue()));
        }

        String stationSourceId = "stations-source";
        stationSource = new GeoJsonSource(stationSourceId, FeatureCollection.fromFeatures(stationFeatures));
        style.addSource(stationSource);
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
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_LEFT),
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

    private Feature stationFeature(String key, StationMarker station) {
        Feature feature = Feature.fromGeometry(Point.fromLngLat(station.longitude, station.latitude));
        feature.addStringProperty("name", station.name);
        feature.addStringProperty("station_key", key);
        return feature;
    }

    private boolean selectStationAt(LatLng point) {
        if (mapLibreMap == null) return false;
        PointF screenPoint = mapLibreMap.getProjection().toScreenLocation(point);
        List<Feature> features = mapLibreMap.queryRenderedFeatures(screenPoint, "stations-layer");
        if (features.isEmpty()) {
            clearStationSelection();
            return false;
        }

        String stationKey = features.get(0).getStringProperty("station_key");
        selectStation(stationKey);
        return true;
    }

    private void selectStation(String stationKey) {
        StationMarker station = stationMarkers.get(stationKey);
        if (station == null) return;

        selectedStation = station;
        if (selectedStationSource != null) {
            selectedStationSource.setGeoJson(stationFeature(stationKey, station));
        }

        selectedStationName.setText(station.name);
        bindStationLineChips(station);
        stationCard.setTranslationY(0);
        stationCard.setVisibility(View.VISIBLE);
        stationCard.post(() -> {
            if (selectedStation != station || mapLibreMap == null) return;
            mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngPadding(
                    new LatLng(station.latitude, station.longitude),
                    0, dp(140), 0, stationCard.getHeight()), 250);
        });
    }

    private void clearStationSelection() {
        selectedStation = null;
        stationCard.animate().cancel();
        stationCard.setTranslationY(0);
        stationCard.setVisibility(View.GONE);
        if (selectedStationSource != null) {
            selectedStationSource.setGeoJson(FeatureCollection.fromFeatures(new ArrayList<>()));
        }
    }

    private void bindStationLineChips(StationMarker station) {
        selectedStationLines.removeAllViews();
        int[] lineLabelResources = {R.string.line_1, R.string.line_2, R.string.line_3};
        for (int lineIndex : station.lineIndexes) {
            MaterialButton chip = new MaterialButton(this,
                    null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            chip.setText(lineLabelResources[lineIndex]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.app_caption_text_size));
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
            private final int touchSlop = ViewConfiguration.get(NetworkMapActivity.this).getScaledTouchSlop();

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
                    clearStationSelection();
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
        findViewById(R.id.center_map).setOnClickListener(v -> requestUserLocation());
        findViewById(R.id.open_station).setOnClickListener(v -> openSelectedStation());
        findViewById(R.id.open_departures).setOnClickListener(v -> openSelectedDepartures());
    }

    private void requestUserLocation() {
        if (hasLocationPermission()) {
            locationRequested = true;
            enableUserLocation();
            return;
        }
        locationPermissionLauncher.launch(new String[]{
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_FINE_LOCATION
        });
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void enableUserLocation() {
        if (mapLibreMap == null || mapLibreMap.getStyle() == null) return;
        LocationManager locationManager = getSystemService(LocationManager.class);
        boolean locationEnabled = locationManager != null && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? locationManager.isLocationEnabled()
                : locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
        if (!locationEnabled) {
            locationRequested = false;
            Toast.makeText(this, R.string.map_v2_location_services_disabled,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            LocationComponent locationComponent = mapLibreMap.getLocationComponent();
            if (!locationComponent.isLocationComponentActivated()) {
                locationComponent.activateLocationComponent(
                        LocationComponentActivationOptions.builder(this, mapLibreMap.getStyle())
                                .useDefaultLocationEngine(true)
                                .build());
            }
            locationComponent.setLocationComponentEnabled(true);
            locationComponent.setRenderMode(RenderMode.GPS);
            locationComponent.setCameraMode(CameraMode.TRACKING);
        } catch (SecurityException exception) {
            locationRequested = false;
            Toast.makeText(this, R.string.map_v2_location_permission_denied,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void openSelectedStation() {
        StationRouteSelection selection = getSelectedStationRoute();
        if (selection == null) {
            showStationUnavailable();
            return;
        }
        Intent intent = new Intent(this, StationDetailsActivity.class);
        intent.putExtra(StationDetailsActivity.EXTRA_LINE_ID, selection.lineId);
        intent.putExtra(StationDetailsActivity.EXTRA_STATION_ID, selection.stationIndex);
        startActivity(intent);
    }

    private void openSelectedDepartures() {
        List<StationRouteSelection> routes = getSelectedDepartureRoutes();
        if (routes.isEmpty()) {
            showStationUnavailable();
            return;
        }

        String[] routeLabels = new String[routes.size()];
        for (int i = 0; i < routes.size(); i++) {
            StationRouteSelection route = routes.get(i);
            routeLabels[i] = getString(R.string.station_departures_route,
                    getString(ROUTE_LINE_LABELS[route.lineId - 1]),
                    selectedStation.name,
                    route.destination);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.station_departures_choose_route)
                .setItems(routeLabels, (dialog, which) -> openDepartures(routes.get(which)))
                .show();
    }

    private List<StationRouteSelection> getSelectedDepartureRoutes() {
        List<StationRouteSelection> routes = new ArrayList<>();
        if (selectedStation == null) return routes;

        for (int lineIndex : selectedStation.lineIndexes) {
            if (lineIndex < 0 || lineIndex >= FORWARD_LINE_STATIONS.length) continue;
            for (int direction = 0; direction < 2; direction++) {
                int routeIndex = lineIndex * 2 + direction;
                String[] stations = getResources().getStringArray(ROUTE_LINE_STATIONS[routeIndex]);
                int stationIndex = -1;
                for (int i = 0; i < stations.length; i++) {
                    if (canonicalName(stations[i]).equals(canonicalName(selectedStation.name))) {
                        stationIndex = i;
                        break;
                    }
                }
                if (stationIndex < 0 || stationIndex == stations.length - 1) continue;
                routes.add(new StationRouteSelection(routeIndex + 1, stationIndex,
                        stations[stations.length - 1]));
            }
        }
        return routes;
    }

    private void openDepartures(StationRouteSelection selection) {
        Intent intent = new Intent(this, DeparturesActivity.class);
        intent.putExtra(StationDetailsActivity.EXTRA_LINE_ID, selection.lineId);
        intent.putExtra(StationDetailsActivity.EXTRA_STATION_ID, selection.stationIndex);
        startActivity(intent);
    }

    private StationRouteSelection getSelectedStationRoute() {
        if (selectedStation == null) return null;
        for (int lineIndex : selectedStation.lineIndexes) {
            if (lineIndex < 0 || lineIndex >= FORWARD_LINE_STATIONS.length) continue;
            String[] stations = getResources().getStringArray(FORWARD_LINE_STATIONS[lineIndex]);
            for (int stationIndex = 0; stationIndex < stations.length; stationIndex++) {
                if (canonicalName(stations[stationIndex]).equals(canonicalName(selectedStation.name))) {
                    return new StationRouteSelection(lineIndex * 2 + 1, stationIndex);
                }
            }
        }
        return null;
    }

    private void showStationUnavailable() {
        Toast.makeText(this, R.string.map_v2_station_not_available, Toast.LENGTH_SHORT).show();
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
        if (ads != null) ads.resume();
    }

    @Override
    protected void onPause() {
        mapView.onPause();
        if (ads != null) ads.pause();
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
        if (ads != null) ads.destroy();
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

    private static final class StationRouteSelection {
        final int lineId;
        final int stationIndex;
        final String destination;

        StationRouteSelection(int lineId, int stationIndex) {
            this(lineId, stationIndex, null);
        }

        StationRouteSelection(int lineId, int stationIndex, String destination) {
            this.lineId = lineId;
            this.stationIndex = stationIndex;
            this.destination = destination;
        }
    }
}
