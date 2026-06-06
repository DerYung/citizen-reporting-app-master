package com.example.reportly.citizen;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.reportly.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapPickerActivity extends AppCompatActivity {

    private MapView map;
    private MyLocationNewOverlay myLocationOverlay;
    private EditText etSearch;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Configure OSMDroid (Required to avoid Blue Screen)
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().load(getApplicationContext(), PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));

        setContentView(R.layout.activity_map_picker);

        // 2. Initialize Location Service
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 3. Setup Map View
        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);

        // Default Start: Petaling Jaya/KL (Fallback)
        GeoPoint startPoint = new GeoPoint(3.1390, 101.6869);
        map.getController().setZoom(12.0);
        map.getController().setCenter(startPoint);

        // 4. Bind UI Elements
        etSearch = findViewById(R.id.etSearchLocation);
        Button btnSearch = findViewById(R.id.btnSearch);
        Button btnConfirm = findViewById(R.id.btnConfirmLocation);
        FloatingActionButton btnMyLocation = findViewById(R.id.btnMyLocation);

        // 5. Check & Request Permissions
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
        } else {
            setupMapOverlays();
            zoomToCurrentLocation();
        }

        // 6. Setup Listeners
        btnSearch.setOnClickListener(v -> searchLocation(etSearch.getText().toString()));

        // Allow "Enter" key on keyboard to search
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchLocation(etSearch.getText().toString());
                return true;
            }
            return false;
        });

        // "My Location" FAB
        btnMyLocation.setOnClickListener(v -> zoomToCurrentLocation());

        // Confirm Button
        btnConfirm.setOnClickListener(v -> {
            GeoPoint center = (GeoPoint) map.getMapCenter();
            returnResult(center);
        });
    }

    // --- PERMISSION RESULT HANDLER ---
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            setupMapOverlays();
            zoomToCurrentLocation();
        } else {
            Toast.makeText(this, "Permission denied. Map functionality limited.", Toast.LENGTH_SHORT).show();
        }
    }

    // --- HELPER: Setup Blue Dot Overlay ---
    private void setupMapOverlays() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), map);
            myLocationOverlay.enableMyLocation();
            map.getOverlays().add(myLocationOverlay);
        }
    }

    // --- HELPER: Instant Zoom to GPS ---
    private void zoomToCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    GeoPoint userLoc = new GeoPoint(location.getLatitude(), location.getLongitude());
                    map.getController().setZoom(18.0);
                    map.getController().animateTo(userLoc);
                } else {
                    // If Last Known Location is null (common on fresh emulators)
                    Toast.makeText(this, "Searching for GPS signal...", Toast.LENGTH_SHORT).show();
                    // Fallback: Let the overlay handle it when it gets a fix
                    if (myLocationOverlay != null) {
                        myLocationOverlay.runOnFirstFix(() -> runOnUiThread(() -> {
                            map.getController().setZoom(18.0);
                            map.getController().animateTo(myLocationOverlay.getMyLocation());
                        }));
                    }
                }
            });
        }
    }

    // --- HELPER: Search Logic ---
    private void searchLocation(String locationName) {
        if (locationName == null || locationName.isEmpty()) return;

        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocationName(locationName, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                GeoPoint point = new GeoPoint(address.getLatitude(), address.getLongitude());

                map.getController().animateTo(point);
                map.getController().setZoom(16.0);
                Toast.makeText(this, "Found: " + address.getFeatureName(), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Search error (Check Internet)", Toast.LENGTH_SHORT).show();
        }
    }

    // --- HELPER: Return Result ---
    private void returnResult(GeoPoint point) {
        String resultString = String.format(Locale.getDefault(), "%.5f, %.5f", point.getLatitude(), point.getLongitude());

        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(point.getLatitude(), point.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                if (address.getAddressLine(0) != null) {
                    resultString = address.getAddressLine(0);
                }
            }
        } catch (IOException e) {
            // Network error, stick to coordinates
        }

        Intent resultIntent = new Intent();
        resultIntent.putExtra("picked_location", resultString);
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) map.onResume();
        if (myLocationOverlay != null) myLocationOverlay.enableMyLocation();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (map != null) map.onPause();
        if (myLocationOverlay != null) myLocationOverlay.disableMyLocation();
    }
}