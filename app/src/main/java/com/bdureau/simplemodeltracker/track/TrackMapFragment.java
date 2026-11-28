package com.bdureau.simplemodeltracker.track;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.bdureau.simplemodeltracker.BuildConfig;
import com.bdureau.simplemodeltracker.ConsoleApplication;
import com.bdureau.simplemodeltracker.R;
import com.bdureau.simplemodeltracker.config.AppConfigData;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.compass.CompassOverlay;

import java.util.ArrayList;


public class TrackMapFragment extends Fragment {
    private static final String TAG = "TrackMapFragment";
    private boolean ViewCreated = false;

    private MapView mMap = null;
    private ConsoleApplication myBT;
    private Marker marker, markerDest;
    private Polyline polyline = null;
    private IMapController mapController = null;
    private TextView textViewdistance;

    public void setDistance(String value) {
        if (textViewdistance != null)
            textViewdistance.setText(value);
    }

    // Android recreates fragments with the empty constructor: no parameter here
    public TrackMapFragment() {
    }

    // icon of the tracked model, chosen in the application settings
    private void updateModelIcon() {
        if (markerDest != null && myBT != null && getContext() != null)
            markerDest.setIcon(ContextCompat.getDrawable(getContext(),
                    AppConfigData.getModelIcon(myBT.getAppConf().getModelType())));
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        myBT = (ConsoleApplication) requireActivity().getApplication();
        Configuration.getInstance().load(this.getContext(),
                PreferenceManager.getDefaultSharedPreferences(this.getContext()));
        Configuration.getInstance().setUserAgentValue(BuildConfig.APPLICATION_ID);
        View view = inflater.inflate(R.layout.fragment_track_open_map, container, false);

        textViewdistance = (TextView) view.findViewById(R.id.textViewdistance);

        mMap = (MapView) view.findViewById(R.id.mapOpenMap);
        // Map or satellite view (IGN in France, Esri elsewhere), attribution of the sources.
        // The button is the one of the main screen, at the bottom between "Dismiss" and the
        // sound button; the attribution is written just above these buttons.
        SatelliteMap.setup(mMap, requireActivity().findViewById(R.id.butMapType), 40);
        mMap.setBuiltInZoomControls(true);
        mMap.setMultiTouchControls(true);

        marker = new Marker(mMap);
        marker.setIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_person_map));
        mMap.getOverlays().add(marker);


        markerDest = new Marker(mMap);
        updateModelIcon();
        mMap.getOverlays().add(markerDest);

        polyline = new Polyline();
        polyline.setColor(myBT.getAppConf().ConvertColor(myBT.getAppConf().getMapColor()));
        polyline.setWidth(10);
        mMap.getOverlays().add(polyline);


        mapController = mMap.getController();
        mapController.setZoom(18.0);

        CompassOverlay compassOverlay = new CompassOverlay(this.getContext(), mMap);
        compassOverlay.enableCompass();
        mMap.getOverlays().add(compassOverlay);

        ViewCreated = true;
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        ViewCreated = false;
        if (mMap != null)
            mMap.onDetach();
        mMap = null;
        mapController = null;
        marker = null;
        markerDest = null;
        polyline = null;
        textViewdistance = null;
    }

    public void updateMap(double latitude, double longitude, double rocketLatitude, double rocketLongitude) {
        GeoPoint dest = new GeoPoint(rocketLatitude, rocketLongitude);
        if (mMap != null && mapController != null) {
            //tabPage1
            GeoPoint latLng = new GeoPoint(latitude, longitude);
            mapController.setCenter(latLng);
            if (marker != null) {
                marker.setPosition(latLng);
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            }
            if (markerDest != null) {
                markerDest.setPosition(dest);
            }
            try {
                if (polyline != null) {
                    ArrayList<GeoPoint> pathPoints = new ArrayList();
                    pathPoints.add(latLng);
                    pathPoints.add(dest);
                    if (pathPoints != null) {
                        polyline.setPoints(pathPoints);
                        if (mMap.getZoomLevelDouble() > 10.0) {
                            mapController.animateTo(latLng);
                        } else {
                            mapController.animateTo(latLng, 15.0, 10L);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Configuration.getInstance().load(requireContext(),
                PreferenceManager.getDefaultSharedPreferences(requireContext()));
        // the model type may have been changed in the settings
        updateModelIcon();
        if (mMap != null) {
            mMap.onResume();
        } else {
            Log.d(TAG, "mMap is null");
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Configuration.getInstance().save(requireContext(),
                PreferenceManager.getDefaultSharedPreferences(requireContext()));
        if (mMap != null) {
            mMap.onPause();
        }
    }
}