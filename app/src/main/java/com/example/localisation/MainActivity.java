package com.example.localisation;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Activité principale gérant la capture de position GPS et l'envoi vers un serveur distant.
 */
public class MainActivity extends AppCompatActivity implements LocationListener {

    private TextView labelLat, labelLon, labelAlt, labelAcc, labelStatut;
    private Button boutonCarte;

    private LocationManager gestionnaireLocalisation;
    private static final int CODE_PERMISSION_GPS = 1001;

    private RequestQueue fileAttenteReseau;
    
    // REMARQUE : 10.0.2.2 est l'IP pour accéder au PC depuis l'émulateur Android.
    // Si vous utilisez un téléphone réel, utilisez l'IP de votre PC (ex: 192.168.x.x).
    private static final String URL_API_DISTANTE = "http://10.0.2.2/localisation/save_location.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initialiserInterface();
        fileAttenteReseau = Volley.newRequestQueue(this);
        gestionnaireLocalisation = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        verifierEtActiverGps();
    }

    private void initialiserInterface() {
        labelLat = findViewById(R.id.affichage_latitude);
        labelLon = findViewById(R.id.affichage_longitude);
        labelAlt = findViewById(R.id.affichage_altitude);
        labelAcc = findViewById(R.id.affichage_precision);
        labelStatut = findViewById(R.id.etat_synchronisation);
        boutonCarte = findViewById(R.id.bouton_lancer_carte);

        boutonCarte.setOnClickListener(v -> ouvrirCarte());
    }

    private void verifierEtActiverGps() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    CODE_PERMISSION_GPS);
        } else {
            demarrerSuiviPosition();
        }
    }

    @SuppressLint("MissingPermission")
    private void demarrerSuiviPosition() {
        try {
            // RÉDUIT POUR LES TESTS : 5 secondes et 0 mètre pour forcer l'envoi
            gestionnaireLocalisation.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    5000, 
                    0,    
                    this
            );
            labelStatut.setText("Attente du signal GPS...");
        } catch (Exception e) {
            Log.e("GPS_ERR", "Erreur : " + e.getMessage());
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location emplacement) {
        mettreAjourUi(emplacement);
        transmettreDonneesServeur(emplacement);
    }

    private void mettreAjourUi(Location loc) {
        labelLat.setText(String.format(Locale.getDefault(), "%.6f", loc.getLatitude()));
        labelLon.setText(String.format(Locale.getDefault(), "%.6f", loc.getLongitude()));
        labelAlt.setText(String.format(Locale.getDefault(), "%.1f m", loc.getAltitude()));
        labelAcc.setText(String.format(Locale.getDefault(), "± %.1f m", loc.getAccuracy()));
        labelStatut.setText("Dernière capture : " + new SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(new Date()));
    }

    private void transmettreDonneesServeur(Location loc) {
        StringRequest requetePost = new StringRequest(Request.Method.POST, URL_API_DISTANTE,
                reponse -> Log.d("SYNC", "Réponse serveur : " + reponse),
                erreur -> {
                    labelStatut.setText("Erreur : Problème de connexion serveur");
                    Log.e("SYNC_ERR", "Erreur réseau : " + erreur.toString());
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("latitude", String.valueOf(loc.getLatitude()));
                params.put("longitude", String.valueOf(loc.getLongitude()));
                params.put("date_heure", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
                params.put("identifiant_appareil", Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID));
                return params;
            }
        };
        fileAttenteReseau.add(requetePost);
    }

    private void ouvrirCarte() {
        if (!labelLat.getText().toString().equals("--")) {
            startActivity(new Intent(this, MapsActivity.class));
        } else {
            Toast.makeText(this, "Acquisition de la position en cours...", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, @NonNull String[] permissions, @NonNull int[] resultats) {
        super.onRequestPermissionsResult(code, permissions, resultats);
        if (code == CODE_PERMISSION_GPS && resultats.length > 0 && resultats[0] == PackageManager.PERMISSION_GRANTED) {
            demarrerSuiviPosition();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gestionnaireLocalisation != null) {
            gestionnaireLocalisation.removeUpdates(this);
        }
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(@NonNull String provider) {}
    @Override public void onProviderDisabled(@NonNull String provider) {
        labelStatut.setText("GPS désactivé sur l'appareil");
    }
}