package com.bdureau.simplemodeltracker.config;

import android.content.Context;

import com.bdureau.simplemodeltracker.LanguageHelper;
import com.bdureau.simplemodeltracker.R;

/*
 *   @description: This class define all the values for the application conf drop down
 *
 *   @author: boris.dureau@neuf.fr
 *
 */
public class AppConfigData {

    private Context context;

    // cannot initialize those that require translations
    //"English", "French", "Phone language"
    private String[] itemsLanguages = null;

    private String[] itemsColor = null;
    private String[] itemsModel = null;

    //"Meters", "Feet"
    private String[] itemsUnits = null;
    private String[] itemsFontSize = new String[]{"8","9", "10", "11", "12","13",
            "14", "15", "16", "17", "18", "19", "20", "25", "30", "40"};

    private String[] itemsBaudRate = new String[]{ "300",
            "1200",
            "2400",
            "4800",
            "9600",
            "14400",
            "19200",
            "28800",
            "38400",
            "57600",
            "115200",
            "230400"};
    private String[] itemsConnectionType = new String[]{ "bluetooth",
            "usb"};



    // voice announcements: interval in seconds and minimum distance change (application units)
    public static final int[] ANNOUNCE_INTERVALS_S = {5, 10, 15, 30, 60};
    public static final int[] DISTANCE_MIN_CHANGES = {0, 5, 10, 25, 50, 100};

    // model types: same order as itemsModel
    public static final int MODEL_ROCKET = 0;
    public static final int MODEL_BOAT = 1;
    public static final int MODEL_CAR = 2;
    public static final int MODEL_BALLOON = 3;
    public static final int MODEL_PLANE = 4;
    public static final int MODEL_DRONE = 5;

    private String[] itemsAnnounceInterval = null;
    private String[] itemsDistanceMinChange = null;

    private String rocketLatitude = "0.0";
    private String rocketLongitude = "0.0";


    public AppConfigData(Context current)
    {
        context = current;

        // "Phone language", then every translated language, written in its own language
        itemsLanguages = LanguageHelper.getLanguageChoices(
                context.getResources().getString(R.string.phone_language));
        itemsUnits = new String[]{
                context.getResources().getString(R.string.config_unit_meters),//"Meters",
                context.getResources().getString(R.string.config_unit_feet)  //"Feet"
        };

        itemsColor = new String[]{
                context.getResources().getString(R.string.color_black), //"BLACK",
                context.getResources().getString(R.string.color_white), //"WHITE",
                context.getResources().getString(R.string.color_magenta), //"MAGENTA",
                context.getResources().getString(R.string.color_blue), //"BLUE",
                context.getResources().getString(R.string.color_yellow), //"YELLOW",
                context.getResources().getString(R.string.color_green), //"GREEN",
                context.getResources().getString(R.string.color_gray), //"GRAY",
                context.getResources().getString(R.string.color_cyan), //"CYAN",
                context.getResources().getString(R.string.color_dkgray), //"DKGRAY",
                context.getResources().getString(R.string.color_ltgray), //"LTGRAY",
                context.getResources().getString(R.string.color_red) //"RED"
        };

        itemsModel = new String[] {context.getResources().getString(R.string.model_rocket), //rocket
                context.getResources().getString(R.string.model_boat), //boat
                context.getResources().getString(R.string.model_car), //car
                context.getResources().getString(R.string.model_ballon), //ballon
                context.getResources().getString(R.string.model_plane), //plane
                context.getResources().getString(R.string.model_drone) //drone
        };

        itemsAnnounceInterval = new String[ANNOUNCE_INTERVALS_S.length];
        for (int i = 0; i < ANNOUNCE_INTERVALS_S.length; i++)
            itemsAnnounceInterval[i] = context.getResources().getString(R.string.seconds_value, ANNOUNCE_INTERVALS_S[i]);

        itemsDistanceMinChange = new String[DISTANCE_MIN_CHANGES.length];
        itemsDistanceMinChange[0] = context.getResources().getString(R.string.announce_always);
        for (int i = 1; i < DISTANCE_MIN_CHANGES.length; i++)
            itemsDistanceMinChange[i] = String.valueOf(DISTANCE_MIN_CHANGES[i]);
    }

    // icon of the model on the map and in the configuration screen
    public static int getModelIcon(int modelType) {
        switch (modelType) {
            case MODEL_BOAT:
                return R.drawable.ic_boat_map;
            case MODEL_CAR:
                return R.drawable.ic_car_map;
            case MODEL_BALLOON:
                return R.drawable.ic_hot_air_balloon_map;
            case MODEL_PLANE:
                return R.drawable.ic_plane_map;
            case MODEL_DRONE:
                return R.drawable.ic_drone_map;
            case MODEL_ROCKET:
            default:
                return R.drawable.ic_rocket_map;
        }
    }

    public String[] getItemsAnnounceInterval() {
        return itemsAnnounceInterval;
    }

    public String[] getItemsDistanceMinChange() {
        return itemsDistanceMinChange;
    }
    public String [] getItemsLanguages() {
        return itemsLanguages;
    }
    public String getLanguageByNbr(int langNbr) {
        return itemsLanguages [langNbr];
    }

    public String [] getItemsColor() {
        return itemsColor;
    }

    public String  getColorByNbr(int colorNbr) {
        return itemsColor[colorNbr];
    }

    public String[] getItemsUnits() {
        return itemsUnits;
    }
    public String getUnitsByNbr(int unitNbr) {
        return (unitNbr >= 0 && unitNbr < itemsUnits.length) ? itemsUnits[unitNbr] : itemsUnits[0];
    }

    public String[] getItemsFontSize() {
        return itemsFontSize;
    }
    public String getFontSizeByNbr(int fontSize) {
        return itemsFontSize[fontSize];
    }
    public String[] getItemsBaudRate () {
        return itemsBaudRate;
    }

    public String getBaudRateByNbr(int baudRateNbr) {
        return itemsBaudRate[baudRateNbr];
    }

    public String[] getItemsConnectionType () {
        return itemsConnectionType;
    }

    public String getConnectionTypeByNbr (int connectionTypeNbr) {
        return itemsConnectionType[connectionTypeNbr];
    }
    public String[] getItemsModelType() {return itemsModel;}
    public String getModelTypeByNbr(int modelType) {
        return (modelType >= 0 && modelType < itemsModel.length) ? itemsModel[modelType] : itemsModel[0];
    }

    public String [] getItemsColorMap() {
        return itemsColor;
    }
    public String  getColorMapByNbr(int colorNbr) {
        return itemsColor[colorNbr];
    }


}
