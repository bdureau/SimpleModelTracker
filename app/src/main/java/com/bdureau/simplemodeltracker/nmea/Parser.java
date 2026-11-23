package com.bdureau.simplemodeltracker.nmea;

import android.location.Location;
import android.os.Bundle;
import android.util.Log;

/**
 * Parses the NMEA sentences sent by the tracker.
 * <p>
 * Any talker id is accepted: $GPGGA (GPS only) but also $GNGGA (multi constellation,
 * most recent u-blox / ATGM modules), $GLGGA, $GAGGA, $BDGGA ...
 * <ul>
 * <li>GGA gives the position, altitude, number of satellites and HDOP</li>
 * <li>RMC and VTG give the speed (GGA does not contain any speed)</li>
 * </ul>
 */
public class Parser {
    private static final String TAG = "parser";

    public static final String TYPE_GGA = "GGA";
    public static final String TYPE_RMC = "RMC";
    public static final String TYPE_VTG = "VTG";

    public static final String EXTRA_SATELLITES = "satellites";
    public static final String EXTRA_HDOP = "hdop";

    private static final double KNOTS_TO_METERS_PER_SECOND = 0.514444;
    private static final double KMH_TO_METERS_PER_SECOND = 1.0 / 3.6;

    /**
     * Returns the sentence type without the talker id ("GGA" for "$GNGGA,..."),
     * or null if this is not a standard NMEA sentence.
     */
    public static String sentenceType(String sentence) {
        if (sentence == null || sentence.length() < 6 || sentence.charAt(0) != '$')
            return null;
        // proprietary sentences ($Pxxxx) do not follow the talker + type layout
        if (sentence.charAt(1) == 'P')
            return null;
        return sentence.substring(3, 6);
    }

    /**
     * Parses a GGA sentence.
     *
     * @return the location, or null if the sentence is not a valid GGA sentence or if the
     * receiver has no fix. The extras contain the number of satellites and the HDOP.
     */
    public Location parse(String sentence) {
        if (!TYPE_GGA.equals(sentenceType(sentence)))
            return null;
        if (!validateChecksum(sentence)) {
            Log.d(TAG, "bad sentence");
            return null;
        }
        String[] p = fields(sentence);
        // $xxGGA,time,lat,N/S,lon,E/W,fix,sats,hdop,alt,M,...
        if (p.length < 10)
            return null;

        String latString = p[2];
        String latHemString = p[3];
        String lonString = p[4];
        String lonHemString = p[5];
        String fixString = p[6];
        String satString = p[7];
        String hdopString = p[8];
        String altString = p[9];
        String altUnitString = (p.length > 10) ? p[10] : "M";

        // Check sanity. If we haven't received a fix, don't use it.
        if ("".equals(fixString) || "0".equals(fixString))
            return null;

        Double latitude = toDecimalDegrees(latString, latHemString);
        Double longitude = toDecimalDegrees(lonString, lonHemString);
        if (latitude == null || longitude == null)
            return null;

        Location l = new Location("RocketTrack");
        l.setLatitude(latitude);
        l.setLongitude(longitude);

        Double altitude = toDoubleMeters(altString, altUnitString);
        if (altitude != null)
            l.setAltitude(altitude);

        Bundle extras = new Bundle();
        // Accuracy is an estimation: HDOP x 10 m, 30 m when the HDOP is unknown
        // Read: http://www.edu-observatory.org/gps/gps_accuracy.html
        l.setAccuracy(30f);
        Float hdop = toFloat(hdopString);
        if (hdop != null) {
            l.setAccuracy(hdop * 10f);
            extras.putFloat(EXTRA_HDOP, hdop);
        }

        Integer sat = toInt(satString);
        extras.putInt(EXTRA_SATELLITES, (sat != null) ? sat : 0);
        l.setExtras(extras);
        return l;
    }

    /**
     * Parses the speed of an RMC or VTG sentence.
     *
     * @return the speed in meters per second, or null if the sentence does not contain a
     * valid speed
     */
    public Float parseSpeed(String sentence) {
        String type = sentenceType(sentence);
        if (!TYPE_RMC.equals(type) && !TYPE_VTG.equals(type))
            return null;
        if (!validateChecksum(sentence))
            return null;
        String[] p = fields(sentence);

        if (TYPE_RMC.equals(type)) {
            // $xxRMC,time,status(A/V),lat,N/S,lon,E/W,speed(knots),course,date,...
            if (p.length < 8 || !"A".equals(p[2]))
                return null;
            Float knots = toFloat(p[7]);
            return (knots != null) ? (float) (knots * KNOTS_TO_METERS_PER_SECOND) : null;
        }

        // $xxVTG,course,T,course,M,speed(knots),N,speed(km/h),K,mode
        if (p.length > 9 && "N".equals(p[9]))
            return null; // mode "N" = data not valid
        if (p.length > 7) {
            Float kmh = toFloat(p[7]);
            if (kmh != null)
                return (float) (kmh * KMH_TO_METERS_PER_SECOND);
        }
        if (p.length > 5) {
            Float knots = toFloat(p[5]);
            if (knots != null)
                return (float) (knots * KNOTS_TO_METERS_PER_SECOND);
        }
        return null;
    }

    /**
     * Splits the sentence in fields, empty fields included, without the checksum
     */
    private static String[] fields(String sentence) {
        int star = sentence.indexOf('*');
        String body = (star >= 0) ? sentence.substring(0, star) : sentence;
        return body.split(",", -1);
    }

    private static Integer toInt(String strValue) {
        try {
            return Integer.parseInt(strValue.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Float toFloat(String strValue) {
        try {
            return Float.parseFloat(strValue.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Double toDoubleMeters(String dimension, String unit) {
        try {
            double value = Double.parseDouble(dimension);
            // NMEA altitudes are always in meters ("M"); anything else is ignored
            return ("M".equals(unit) || "".equals(unit)) ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Double toDecimalDegrees(String ddmm, String dir) {
        try {
            double value = Double.parseDouble(ddmm);
            double deg = Math.floor(value / 100);
            double min = value - deg * 100;
            double decimalDegrees = deg + min / 60.0;
            if ("W".equals(dir) || "S".equals(dir)) {
                decimalDegrees *= -1.0;
            }
            return decimalDegrees;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static boolean validateChecksum(final String sentence) {
        int star = sentence.indexOf('*');
        if (star < 1 || star + 3 > sentence.length())
            return false;
        int xorSum = 0;
        for (int i = 1; i < star; i++) {
            xorSum ^= sentence.charAt(i);
        }
        try {
            int checkSum = Integer.parseInt(sentence.substring(star + 1, star + 3), 16);
            return (xorSum & 0xFF) == checkSum;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
