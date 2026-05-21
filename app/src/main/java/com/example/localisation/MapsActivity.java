package com.example.localisation;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Activité de cartographie interne optimisée pour éviter les redirections externes.
 */
public class MapsActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap trackingMap;
    private RequestQueue networkQueue;

    // Endpoint PHP (IP locale de test)
    private final String endpointUrl = "http://10.0.2.2/localisation/showPositions.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        // Initialisation de la file d'attente réseau
        networkQueue = Volley.newRequestQueue(this);

        // Récupération du fragment de carte
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        trackingMap = googleMap;

        // --- CORRECTIFS SENIOR POUR ÉVITER LA FUITE VERS L'APP EXTERNE ---
        
        // 1. Désactivation de la MapToolbar (les boutons de navigation qui lancent Google Maps)
        trackingMap.getUiSettings().setMapToolbarEnabled(false);
        
        // 2. Activation du zoom interne pour compenser l'absence de toolbar
        trackingMap.getUiSettings().setZoomControlsEnabled(true);

        // Chargement des données
        fetchAndDisplayPositions();
    }

    /**
     * Récupère les marqueurs via l'API et les positionne sur la carte.
     */
    private void fetchAndDisplayPositions() {
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                endpointUrl,
                null,
                response -> {
                    try {
                        JSONArray positionsArray = response.getJSONArray("positions");

                        if (positionsArray.length() == 0) {
                            Toast.makeText(this, "Aucun historique disponible", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        for (int i = 0; i < positionsArray.length(); i++) {
                            JSONObject obj = positionsArray.getJSONObject(i);
                            LatLng point = new LatLng(obj.getDouble("latitude"), obj.getDouble("longitude"));

                            trackingMap.addMarker(new MarkerOptions()
                                    .position(point)
                                    .title("Position " + (i + 1)));

                            // Centrage sur le point le plus récent
                            if (i == positionsArray.length() - 1) {
                                trackingMap.animateCamera(CameraUpdateFactory.newLatLngZoom(point, 15f));
                            }
                        }
                    } catch (JSONException e) {
                        Log.e("MapsError", "Erreur JSON", e);
                    }
                },
                error -> {
                    Log.e("MapsError", "Erreur Réseau", error);
                    Toast.makeText(this, "Erreur de connexion au serveur", Toast.LENGTH_SHORT).show();
                }
        );

        networkQueue.add(request);
    }
}