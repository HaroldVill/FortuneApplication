package com.example.fortuneapplication;

import android.Manifest;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.RecyclerView;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PointF;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;


//import com.google.android.gms.maps.CameraUpdateFactory;
//import com.google.android.gms.maps.GoogleMap;
//import com.google.android.gms.maps.OnMapReadyCallback;
//import com.google.android.gms.maps.SupportMapFragment;
//import com.google.android.gms.maps.model.AdvancedMarkerOptions;
//import com.google.android.gms.maps.model.BitmapDescriptor;
//import com.google.android.gms.maps.model.BitmapDescriptorFactory;
//import com.google.android.gms.maps.model.LatLng;
//import com.google.android.gms.maps.model.LatLngBounds;
//import com.google.android.gms.maps.model.MapCapabilities;
//import com.google.android.gms.maps.model.Marker;
//import com.google.android.gms.maps.model.MarkerOptions;
//import com.google.android.gms.maps.model.PinConfig;
//import com.google.android.gms.maps.model.PinConfig.Glyph;

import com.android.volley.RequestQueue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicReference;


import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.location.LocationComponent;
import org.maplibre.android.location.LocationComponentActivationOptions;
import org.maplibre.android.location.LocationComponentOptions;
import org.maplibre.android.location.modes.CameraMode;
import org.maplibre.android.location.modes.RenderMode;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.OnMapReadyCallback;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.Point;


public class SFAMap extends AppCompatActivity implements LocationListener {
    RecyclerView trip_summary_recycler;
    ImageView settings_button,select_trip_summary,refresh_button,begin_delivery_button,logout_button,delete_button;
    LinearLayout popupContainer;
    TextView popupTitle;
    TextView popupDesc,popup_id,popup_contactperson,popup_mobile,popup_paymentterms;
    Spinner popup_seq;
    RequestQueue request_queue;
    TextView footer1,footer2,footer3;
    Button select_customer;

    private static final long MIN_TIME_BW_UPDATES = 1000;
    private static final int REQUEST_LOCATION = 1;
    private static final float MIN_DISTANCE_CHANGE_FOR_UPDATES = 1;
    String latitude, longitude;
    LocationManager locationManager;
    private MapView map;

    @Override
    protected void onCreate(Bundle savedInstaceState) {
        super.onCreate(savedInstaceState);
        MapLibre.getInstance(this);
        setContentView(R.layout.activity_sfa_map);

        popupContainer = findViewById(R.id.popup_container);
        popupTitle = findViewById(R.id.popup_title);
        popupDesc = findViewById(R.id.popup_desc);
        popup_id = findViewById(R.id.popup_id);
        popup_contactperson = findViewById(R.id.popup_contactperson);
        select_customer = findViewById(R.id.select_customer);
        popup_mobile = findViewById(R.id.popup_mobile);
        popup_paymentterms = findViewById(R.id.popup_paymentterms);

        Intent passed_intent = getIntent();
        Double passed_longitude = passed_intent.getDoubleExtra("longitude",0);
        Double passed_latitude = passed_intent.getDoubleExtra("latitude",0);
        Double passed_zoom = passed_intent.getDoubleExtra("zoom",0);
        PazDatabaseHelper db = new PazDatabaseHelper(this);


        ActivityCompat.requestPermissions(this, new String[]
                {Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
        {
            //Write Function To enable gps
            OnGPS();
            new Timer().schedule(new TimerTask(){
                @Override
                public void run(){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String get_coordinates=getLocation();
//                            coordinates.setText(get_coordinates);
                            Log.i("GPS", get_coordinates);
                        }
                    });
                }
            },0,20000);
        }
        else
        {
            //GPS is already On then
            new Timer().schedule(new TimerTask(){
                @Override
                public void run(){
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String get_coordinates=getLocation();
//                            coordinates.setText(get_coordinates);
                            Log.i("GPS", get_coordinates);
                        }
                    });
                }
            },0,20000);

        }


        map = findViewById(R.id.map);
        map.onCreate(savedInstaceState);

        map.getMapAsync(new OnMapReadyCallback() {
            @Override
            public void onMapReady(@NonNull MapLibreMap mapLibreMap) {
                // Set a free vector tile style (no API key required)

                mapLibreMap.setStyle("https://tiles.openfreemap.org/styles/liberty", new Style.OnStyleLoaded() {
                    @Override
                    public void onStyleLoaded(@NonNull Style style) {
                        // Style loaded; safe to add markers, sources, or layers here



                        // 2. Create GeoJSON points for your marker coordinates (Note: Longitude comes FIRST)
                        List<Feature> features = new ArrayList<>();




                        //get trip list
                        ArrayList<String[]> map_pin_data =  db.get_map_pin_from_releasing();
                        int arrlength = map_pin_data.size();
                        int outer_index = 0;

                        while(outer_index<arrlength){
                            //first create a string of the image name on drawable path, format of name is 'number_' then the sequence number.
                            LocalDateTime current_date = LocalDateTime.now();
                            DateTimeFormatter datenow = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                            String pin_name = "blue";
                            if(db.check_customer_skip(Integer.parseInt(map_pin_data.get(outer_index)[0]))>0){
                                pin_name = "red";
                            }
                            else if(db.check_customer_order(Integer.parseInt(map_pin_data.get(outer_index)[0]),current_date.format(datenow))>0){
                                pin_name = "green";
                            }
                            //after getting the image name convert the image name to drawable id
                            int drawable_id = getResources().getIdentifier(pin_name, "drawable", getPackageName());
                            //refactor with bitmap
                            Bitmap originalBitmap = BitmapFactory.decodeResource(getResources(), drawable_id);
                            Bitmap fixedBitmap = Bitmap.createScaledBitmap(originalBitmap, 48, 48, false);
                            //Add image to style, note the name of the style is unique using the 'icon_' plus sequence technique
                            style.addImage("icon_"+map_pin_data.get(outer_index)[0], fixedBitmap);

                            //get query values
                            String id = map_pin_data.get(outer_index)[0];
                            String seq = map_pin_data.get(outer_index)[0];
                            String customer_name = map_pin_data.get(outer_index)[1];
                            String address = map_pin_data.get(outer_index)[2];
                            double lat = Double.parseDouble(map_pin_data.get(outer_index)[3]);
                            double longitude = Double.parseDouble(map_pin_data.get(outer_index)[4]);
                            String contact_number = map_pin_data.get(outer_index)[5];
                            String price_level_id = map_pin_data.get(outer_index)[6];
                            String payment_terms = map_pin_data.get(outer_index)[7];
                            String contact_person = map_pin_data.get(outer_index)[8];
                            Log.d("logdlat", Double.toString(lat));
                            Log.d("logitude", Double.toString(longitude));


                            //create inner feature to be added to list features array above the while statement
                            Feature innerfeature = Feature.fromGeometry(Point.fromLngLat(longitude, lat));
                            innerfeature.addStringProperty("icon_type","icon_"+map_pin_data.get(outer_index)[0]);
                            innerfeature.addStringProperty("customer_name",customer_name);
                            innerfeature.addStringProperty("address",address);
                            innerfeature.addStringProperty("contact_number",contact_number);
                            innerfeature.addStringProperty("price_level_id",price_level_id);
                            innerfeature.addStringProperty("payment_terms",payment_terms);
                            innerfeature.addStringProperty("contact_person", contact_person);
                            innerfeature.addStringProperty("id",id);
                            features.add(innerfeature);

                            //increment the index
                            outer_index++;
                        }

                        // 3. Add the GeoJsonSource to the style
                        FeatureCollection featureCollection = FeatureCollection.fromFeatures(features);
                        GeoJsonSource geoJsonSource = new GeoJsonSource("marker-source-id", featureCollection);
                        style.addSource(geoJsonSource);

                        // 4. Create and add the SymbolLayer to render the icons
                        SymbolLayer symbolLayer = new SymbolLayer("marker-layer-id", "marker-source-id");
                        symbolLayer.setProperties(
                                PropertyFactory.iconImage(Expression.get("icon_type")),
                                PropertyFactory.iconAllowOverlap(true),   // Prevents markers from hiding when close together
                                PropertyFactory.iconIgnorePlacement(true)
                        );
                        style.addLayer(symbolLayer);

                        enableLocationComponent(mapLibreMap.getStyle(),mapLibreMap.getLocationComponent());
                    }
                });

                AtomicReference<LatLng> currentSelectedLatLng = new AtomicReference<>();

                mapLibreMap.addOnMapClickListener(point -> {
                    PointF screenPoint = mapLibreMap.getProjection().toScreenLocation(point);
                    List<Feature> features = mapLibreMap.queryRenderedFeatures(screenPoint, "marker-layer-id");

                    if (!features.isEmpty()) {
                        Feature selectedFeature = features.get(0);
                        Point geometry = (Point) selectedFeature.geometry();

                        if (geometry != null) {
                            LatLng markerLatLng = new LatLng(geometry.latitude(), geometry.longitude());
                            currentSelectedLatLng.set(markerLatLng);
                            PointF markerScreenPos = mapLibreMap.getProjection().toScreenLocation(markerLatLng);

                            // Set content from GeoJSON properties
                            popupTitle.setText(selectedFeature.getStringProperty("customer_name"));
                            popupDesc.setText(selectedFeature.getStringProperty("address"));
                            popup_id.setText(selectedFeature.getStringProperty("id"));
                            popup_contactperson.setText(selectedFeature.getStringProperty("contact_person"));
                            popup_mobile.setText(selectedFeature.getStringProperty("contact_number"));
                            popup_paymentterms.setText(selectedFeature.getStringProperty("payment_terms"));
//                                popup_seq.setText(selectedFeature.getStringProperty("seq"));

                            // Show and position the popup above the pin
                            popupContainer.setVisibility(View.VISIBLE);
                            popupContainer.post(() -> {
                                popupContainer.setX(markerScreenPos.x - (popupContainer.getWidth() / 2f));
                                popupContainer.setY(markerScreenPos.y - popupContainer.getHeight() - 20);

                                select_customer.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View view) {
                                        int customer_id = Integer.parseInt(selectedFeature.getStringProperty("id"));
                                        String customer_name = selectedFeature.getStringProperty("customer_name");
                                        String customer_address= selectedFeature.getStringProperty("address");
                                        String contact_person = selectedFeature.getStringProperty("contact_person");
                                        String mobile_num = selectedFeature.getStringProperty("contact_number");
                                        String payment_terms = selectedFeature.getStringProperty("payment_terms");
                                        String price_level_id = selectedFeature.getStringProperty("price_level_id");
                                        GetGPSLocation gps = new GetGPSLocation(SFAMap.this,SFAMap.this,locationManager);
                                        String longitude1 = gps.get_longitude();
                                        String latitude1 = gps.get_latitude();
                                        String longitude2 = db.get_customer_longitude(customer_id);
                                        String latitude2 = db.get_customer_latitude(customer_id);
                                        getDistance get_distance = new getDistance(Double.parseDouble(longitude1),Double.parseDouble(longitude2),Double.parseDouble(latitude1),Double.parseDouble(latitude2),0,0);
                                        String coverage_type = db.get_coverage_type();
                                        if(get_distance.get_distance()<100 || coverage_type.equals("Allow")) {
                                            db.deleOrderSample();
                                            Intent tra = new Intent(SFAMap.this, SOActivity.class);
                                            SharedPreferences preferences = SFAMap.this.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
                                            SharedPreferences.Editor editor = preferences.edit();
                                            editor.putString("CID", Integer.toString(customer_id));
                                            editor.putString("CNAME", customer_name);
                                            editor.putString("CCONTACT", mobile_num);
                                            editor.putString("CADD", customer_address);
                                            editor.putString("prlvl", price_level_id);
                                            editor.putString("DI", payment_terms);
                                            LocalDateTime date = LocalDateTime.now();
                                            DateTimeFormatter myFormatObj = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
                                            String formattedDate = date.format(myFormatObj);
                                            editor.putString("ORDER_BEGIN",formattedDate.toString());
                                            editor.apply();
                                            SFAMap.this.startActivity(tra);
                                            ((Activity) SFAMap.this).finish();
                                        }
                                        else{
                                            if(db.get_customer_verification(customer_id) != 1){
                                                android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(SFAMap.this);
                                                // Set the title and message for the dialog
                                                builder.setTitle("WARNING")
                                                        .setMessage("Wala pa na VERIFY ag location sa customer, balik sa previous page unya i verify ni nga customer ")
                                                        .setCancelable(true)
                                                        .setPositiveButton("Close", new DialogInterface.OnClickListener() {
                                                            @Override
                                                            public void onClick(DialogInterface dialogInterface, int i) {

                                                            }
                                                        })
                                                        .show();
                                                return;
                                            }
                                            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(SFAMap.this);
                                            // Set the title and message for the dialog
                                            builder.setTitle("WARNING")
                                                    .setMessage("You must be within 100 meters radius of customer coordinates.")
                                                    .setCancelable(true)
                                                    .setPositiveButton("Close", new DialogInterface.OnClickListener() {
                                                        @Override
                                                        public void onClick(DialogInterface dialogInterface, int i) {

                                                        }
                                                    })
                                                    .show();
                                        }

                                    }
                                });
                            });


                        }
                        return true;
                    } else {
                        // Hide popup when tapping empty map space
                        popupContainer.setVisibility(View.GONE);
                        return false;
                    }
                });

// Keep popup anchored to the pin while panning/zooming
                mapLibreMap.addOnCameraMoveListener(() -> {
                    if (popupContainer.getVisibility() == View.VISIBLE && currentSelectedLatLng.get() != null) {
                        PointF pos = mapLibreMap.getProjection().toScreenLocation(currentSelectedLatLng.get());
                        popupContainer.setX(pos.x - (popupContainer.getWidth() / 2f));
                        popupContainer.setY(pos.y - popupContainer.getHeight() - 20);
                    }
                });
                double default_latitude = 9.77919490104594;
                double default_longitude = 124.12941721263813;
                double default_zoom = 8.3;

                double final_latitude = default_latitude;
                double final_longitude = default_longitude;
                double final_zoom = default_zoom;

                if(passed_longitude != 0){
                    final_longitude = passed_longitude;
                }

                if(passed_latitude != 0){
                    final_latitude = passed_latitude;
                }

                if(passed_zoom != 0){
                    final_zoom = passed_zoom;
                }
                Log.d("check_final_intent", final_longitude+" "+final_latitude+" "+final_zoom);
                Log.d("check_passed_intent", passed_longitude+" "+passed_latitude+" "+passed_zoom);
                // Set initial camera position (e.g., Tokyo)
                CameraPosition position = new CameraPosition.Builder()
                        .target(new LatLng(final_latitude, final_longitude))
                        .zoom(final_zoom)
                        .build();
                mapLibreMap.setCameraPosition(position);
                mapLibreMap.getUiSettings().setCompassEnabled(false);
                mapLibreMap.getUiSettings().setRotateGesturesEnabled(false);

                Log.d("maplibre_style", "onMapReady: "+mapLibreMap.getStyle());
//
            }

            private void enableLocationComponent(Style loadedMapStyle, LocationComponent loadedComponent) {

                // Customize the location puck (optional)
                LocationComponentOptions customOptions = LocationComponentOptions.builder(SFAMap.this)
                        .pulseEnabled(true) // Adds a pulsing circle around the user dot
                        .build();

                // Build activation options
                LocationComponentActivationOptions activationOptions =
                        LocationComponentActivationOptions.builder(SFAMap.this, loadedMapStyle)
                                .locationComponentOptions(customOptions)
                                .build();

                // Get and activate the LocationComponent
                LocationComponent locationComponent =loadedComponent;
                locationComponent.activateLocationComponent(activationOptions);

                // Make the location puck visible
                if (ActivityCompat.checkSelfPermission(SFAMap.this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(SFAMap.this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    // TODO: Consider calling
                    //    ActivityCompat#requestPermissions
                    // here to request the missing permissions, and then overriding
                    //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                    //                                          int[] grantResults)
                    // to handle the case where the user grants the permission. See the documentation
                    // for ActivityCompat#requestPermissions for more details.
                    return;
                }
                locationComponent.setLocationComponentEnabled(true);

                // Set the camera to follow the user's live location
                locationComponent.setCameraMode(CameraMode.TRACKING);

                // Set the icon to show device compass direction (use RenderMode.NORMAL for a simple dot)
                locationComponent.setRenderMode(RenderMode.COMPASS);
            }
        });
    }
    @Override
    public void onLocationChanged(@NonNull Location location) {

    }

    @Override
    public void onLocationChanged(@NonNull List<Location> locations) {
        LocationListener.super.onLocationChanged(locations);
    }

    @Override
    public void onFlushComplete(int requestCode) {
        LocationListener.super.onFlushComplete(requestCode);
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        LocationListener.super.onProviderEnabled(provider);
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        LocationListener.super.onProviderDisabled(provider);
    }

    @Override
    public void onPointerCaptureChanged(boolean hasCapture) {
        super.onPointerCaptureChanged(hasCapture);
    }

    private String getLocation() {

        //Check Permissions again

        if (ActivityCompat.checkSelfPermission(SFAMap.this,Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(SFAMap.this,

                Manifest.permission.ACCESS_COARSE_LOCATION) !=PackageManager.PERMISSION_GRANTED)
        {
            ActivityCompat.requestPermissions(this,new String[]
                    {Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
        }
        else
        {
            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    MIN_TIME_BW_UPDATES,
                    MIN_DISTANCE_CHANGE_FOR_UPDATES, this);
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    MIN_TIME_BW_UPDATES,
                    MIN_DISTANCE_CHANGE_FOR_UPDATES, this);
            locationManager.requestLocationUpdates(
                    LocationManager.PASSIVE_PROVIDER,
                    MIN_TIME_BW_UPDATES,
                    MIN_DISTANCE_CHANGE_FOR_UPDATES, this);
            Location LocationGps= locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location LocationNetwork=locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location LocationPassive=locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);

            if (LocationGps !=null)
            {
                double lat=LocationGps.getLatitude();
                double longi=LocationGps.getLongitude();

                latitude=String.valueOf(lat);
                longitude=String.valueOf(longi);

                Log.d("LOCATION", "Your Location:"+"\n"+"Latitude= "+latitude+"\n"+"Longitude= "+longitude);
            }
            else
            if (LocationNetwork !=null)
            {
                double lat=LocationNetwork.getLatitude();
                double longi=LocationNetwork.getLongitude();

                latitude=String.valueOf(lat);
                longitude=String.valueOf(longi);

                Log.d("LOCATION", "Your Location:"+"\n"+"Latitude= "+latitude+"\n"+"Longitude= "+longitude);
            }
            else
            if (LocationPassive !=null)
            {
                double lat=LocationPassive.getLatitude();
                double longi=LocationPassive.getLongitude();

                latitude=String.valueOf(lat);
                longitude=String.valueOf(longi);

                Log.d("LOCATION", "Your Location:"+"\n"+"Latitude= "+latitude+"\n"+"Longitude= "+longitude);
            }
            else
            {
                Toast.makeText(this, "Can't Get Your Location", Toast.LENGTH_SHORT).show();
            }

            //Thats All Run Your App
        }
        return ("MY CURRENT LOCATION\n\n"+"Longitude: "+longitude+"\nLatitude: "+latitude);
    }

    private void OnGPS() {

        final AlertDialog.Builder builder= new AlertDialog.Builder(this);

        builder.setMessage("Enable GPS").setCancelable(false).setPositiveButton("YES", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            }
        }).setNegativeButton("NO", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                dialog.cancel();
            }
        });
        final AlertDialog alertDialog=builder.create();
        alertDialog.show();
    }
}
