package com.bdureau.simplemodeltracker;
/**
 * @description: This provides location from the phone.
 * It is a foreground service (with a notification) so that Android does not stop the location
 * updates when the application goes to the background or when the screen is switched off,
 * which is exactly what happens while walking to the model.
 * @author: boris.dureau@neuf.fr
 **/

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class LocationService extends Service {
    private static final String TAG = "LocationService";
    public static final String ACTION_LOCATION = "ACT_LOC";
    private static final String CHANNEL_ID = "tracking";
    private static final int NOTIFICATION_ID = 1;
    private static final long INTERVAL_MS = 5000;
    // the wake lock is released at the latest after 12 hours
    private static final long WAKE_LOCK_TIMEOUT_MS = 12 * 60 * 60 * 1000L;

    private FusedLocationProviderClient fusedLocationProviderClient;
    private LocationCallback locationCallback;
    private boolean requestingUpdates = false;
    // keeps the CPU running while the screen is off, so that the USB / Bluetooth reading
    // and the voice announcements continue
    private PowerManager.WakeLock wakeLock;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                super.onLocationResult(locationResult);
                Location last = locationResult.getLastLocation();
                if (last == null)
                    return;
                Intent intent = new Intent(ACTION_LOCATION);
                intent.setPackage(getPackageName());
                intent.putExtra("latitude", last.getLatitude());
                intent.putExtra("longitude", last.getLongitude());
                sendBroadcast(intent);
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!hasLocationPermission()) {
            // a location foreground service cannot run without the permission
            Log.d(TAG, "no location permission");
            stopSelf();
            return START_NOT_STICKY;
        }
        startInForeground();
        acquireWakeLock();
        requestLocation();
        return START_NOT_STICKY;
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void startInForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.notification_channel_tracking), NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null)
                nm.createNotificationChannel(channel);
        }

        Intent openApp = new Intent(this, MainScreenActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openApp,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.notification_tracking_text))
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();

        int type = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION : 0;
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type);
        } catch (RuntimeException e) {
            // e.g. ForegroundServiceStartNotAllowedException if started from the background:
            // the location updates still work while the application is visible
            Log.e(TAG, "cannot start in foreground", e);
        }
    }

    private void acquireWakeLock() {
        if (wakeLock != null && wakeLock.isHeld())
            return;
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm == null)
            return;
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SimpleModelTracker:tracking");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
    }

    private void requestLocation() {
        if (requestingUpdates)
            return;
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVAL_MS)
                .build();
        try {
            fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
            requestingUpdates = true;
        } catch (SecurityException e) {
            Log.e(TAG, "location permission removed", e);
        }
    }

    @Override
    public void onDestroy() {
        if (requestingUpdates) {
            fusedLocationProviderClient.removeLocationUpdates(locationCallback);
            requestingUpdates = false;
        }
        if (wakeLock != null && wakeLock.isHeld())
            wakeLock.release();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
