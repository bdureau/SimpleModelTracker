package com.bdureau.simplemodeltracker.config;
/*
 * @description: In this activity you should be able to choose the application languages and looks and feel.
 * "Save" stores the settings, "Default" puts the default values in the fields after a warning
 * (they are stored only by "Save"). Leaving the screen ("Dismiss" or back) with unsaved
 * changes asks whether to save them, leave without saving or stay (ConfigChangeTracker).
 * @author: boris.dureau@neuf.fr
 */

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.viewpager.widget.ViewPager;

import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.text.Html;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;


import com.bdureau.simplemodeltracker.ConsoleApplication;
import com.bdureau.simplemodeltracker.Help.AboutActivity;
import com.bdureau.simplemodeltracker.Help.HelpActivity;
import com.bdureau.simplemodeltracker.LanguageHelper;
import com.bdureau.simplemodeltracker.R;
import com.bdureau.simplemodeltracker.ShareHandler;
import com.bdureau.simplemodeltracker.config.AppConfig.AppConfig1Fragment;
import com.bdureau.simplemodeltracker.config.AppConfig.AppConfig2Fragment;

import java.util.ArrayList;
import java.util.List;


public class AppTabConfigActivity extends AppCompatActivity {
    Button btnDismiss, btnSave, bdtDefault;
    private ViewPager mViewPager;
    private SectionsPageAdapter adapter;
    private TextToSpeech mTTS;

    private AppConfig1Fragment appConfigPage1 = null;
    private AppConfig2Fragment appConfigPage2 = null;

    private AppConfigData appConfigData = null;

    private ConsoleApplication myBT;

    private TextView[] dotsSlide;
    private LinearLayout linearDots;
    // unsaved changes of the fields, checked before leaving the screen
    private final ConfigChangeTracker changeTracker = new ConfigChangeTracker();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        // before the tabs are created (or re-created by the system): their fields are tracked
        changeTracker.attach(this);

        //get the Connection Application pointer
        myBT = (ConsoleApplication) getApplication();

        myBT.getAppConf().ReadConfig();
        //Check the local and force it if needed
        //getApplicationContext().getResources().updateConfiguration(myBT.getAppLocal(), null);
        // get the data for all the drop down
        appConfigData = new AppConfigData(this);
        setContentView(R.layout.activity_app_tab_config);

        mViewPager = (ViewPager) findViewById(R.id.container_config);
        setupViewPager(mViewPager);

        btnDismiss = (Button) findViewById(R.id.butDismiss);
        btnDismiss.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //exit the application configuration activity, after a confirmation if needed
                confirmLeave();
            }
        });
        // the back key and the back gesture ask the same confirmation as "Dismiss"
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmLeave();
            }
        });

        btnSave = (Button) findViewById(R.id.butSave);
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //save the application configuration
                SaveConfig();
            }
        });

        bdtDefault = (Button) findViewById(R.id.butDefault);
        bdtDefault.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //restore the application default configuration, after a warning
                confirmRestoreToDefault();
            }
        });

        // same engine, language and voice order as the main screen (see LanguageHelper)
        mTTS = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) {
                    Log.e("TTS", "Init failed");
                    return;
                }
                int result = mTTS.setLanguage(LanguageHelper.getTtsLocale(myBT.getAppConf()));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                    Log.e("TTS", "Language not supported");
                List<Voice> voices = LanguageHelper.getVoices(mTTS, myBT.getAppConf());
                String[] itemsVoices = new String[voices.size()];
                for (int k = 0; k < voices.size(); k++) {
                    itemsVoices[k] = voices.get(k).getName();
                    Log.d("Voice", itemsVoices[k]);
                }
                if (appConfigPage2 != null) {
                    appConfigPage2.setVoices(itemsVoices);
                    // the voice selected by the program is not a change of the user
                    changeTracker.resetReference(appConfigPage2);
                }
            }
        });
    }

    private void SaveConfig() {
        if (appConfigPage1 != null && appConfigPage1.isViewCreated()) {
            myBT.getAppConf().setApplicationLanguage(appConfigPage1.getAppLanguage());
            myBT.getAppConf().setUnits(appConfigPage1.getAppUnit());
            myBT.getAppConf().setBaudRate(appConfigPage1.getBaudRate());
            myBT.getAppConf().setConnectionType(appConfigPage1.getConnectionType());
            myBT.getAppConf().setModelType(appConfigPage1.getModelType());
            myBT.getAppConf().setMapColor(appConfigPage1.getMapColor());
        }
        if (appConfigPage2 != null && appConfigPage2.isViewCreated()) {
            myBT.getAppConf().setAcquisition_satellite_event(appConfigPage2.getAcquisitionSatelliteEvent());
            myBT.getAppConf().setConnectedDisconnected_event(appConfigPage2.getConnectedDisconnectedEvent());
            myBT.getAppConf().setDistance_event(appConfigPage2.getDistanceEvent());
            myBT.getAppConf().setNotConnected_event(appConfigPage2.getNotConnectedEvent());
            myBT.getAppConf().setTelemetryVoice(appConfigPage2.getTelemetryVoice());
            myBT.getAppConf().setAnnounceInterval(appConfigPage2.getAnnounceInterval());
            myBT.getAppConf().setDistanceMinChange(appConfigPage2.getDistanceMinChange());
        }
        myBT.getAppConf().SaveConfig();
        // the screens are recreated in the chosen language if it changed
        LanguageHelper.applyAppLanguage(myBT.getAppConf());
        changeTracker.resetReference();
        invalidateOptionsMenu();
        finish();
    }

    /**
     * Leaves the screen: at once if nothing was changed, otherwise after asking whether the
     * changes must be saved, discarded, or the user stays on the screen.
     */
    private void confirmLeave() {
        if (!changeTracker.isModified()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.config_unsaved_title)
                .setMessage(R.string.config_unsaved_msg)
                .setPositiveButton(R.string.config_unsaved_save, (d, w) -> SaveConfig())
                .setNegativeButton(R.string.config_unsaved_discard, (d, w) -> {
                    // "Default" changes the settings in memory: reload the stored ones
                    myBT.getAppConf().ReadConfig();
                    finish();
                })
                .setNeutralButton(R.string.config_unsaved_stay, (d, w) -> d.dismiss())
                .show();
    }

    /** Warns that every setting is replaced by its default value, then restores them. */
    private void confirmRestoreToDefault() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.config_default_title)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setMessage(R.string.config_default_msg)
                .setPositiveButton(R.string.config_default_confirm, (d, w) -> {
                    RestoreToDefault();
                    // not stored yet: leaving the screen now asks for a confirmation
                    changeTracker.markModified();
                })
                .setNegativeButton(R.string.Cancel, (d, w) -> d.dismiss())
                .show();
    }

    private void RestoreToDefault() {
        // the last known position of the model is not a setting: it is kept for the recovery
        float lastLat = myBT.getAppConf().getRocketLatitude();
        float lastLon = myBT.getAppConf().getRocketLongitude();
        myBT.getAppConf().ResetDefaultConfig();
        myBT.getAppConf().setRocketLatitude(lastLat);
        myBT.getAppConf().setRocketLongitude(lastLon);
        if (appConfigPage1 != null && appConfigPage1.isViewCreated()) {
            appConfigPage1.setAppLanguage(myBT.getAppConf().getApplicationLanguage());
            appConfigPage1.setAppUnit(myBT.getAppConf().getUnits());
            appConfigPage1.setBaudRate(myBT.getAppConf().getBaudRate());
            appConfigPage1.setConnectionType(myBT.getAppConf().getConnectionType());
            appConfigPage1.setModelType(myBT.getAppConf().getModelType());
            appConfigPage1.setMapColor(myBT.getAppConf().getMapColor());

        }
        if (appConfigPage2 != null && appConfigPage2.isViewCreated()) {
            appConfigPage2.setNotConnectedEvent(myBT.getAppConf().getNotConnected_event());
            appConfigPage2.setAcquisitionSatelliteEvent(myBT.getAppConf().getAcquisition_satellite_event());
            appConfigPage2.setConnectedDisconnectedEvent(myBT.getAppConf().getConnectedDisconnected_event());
            appConfigPage2.setDistanceEvent(myBT.getAppConf().getDistance_event());
            appConfigPage2.setTelemetryVoice(myBT.getAppConf().getTelemetryVoice());
            appConfigPage2.setAnnounceInterval(myBT.getAppConf().getAnnounceInterval());
            appConfigPage2.setDistanceMinChange(myBT.getAppConf().getDistanceMinChange());
        }
    }


    private void setupViewPager(ViewPager viewPager) {
        adapter = new AppTabConfigActivity.SectionsPageAdapter(getSupportFragmentManager());

        appConfigPage1 = new AppConfig1Fragment();
        appConfigPage2 = new AppConfig2Fragment();

        adapter.addFragment(appConfigPage1, "TAB1");
        adapter.addFragment(appConfigPage2, "TAB2");


        linearDots = findViewById(R.id.idAppConfigLinearDots);
        agregaIndicateDots(0, adapter.getCount());
        // both tabs keep their view: their fields are read by "Save" and by the unsaved check
        viewPager.setOffscreenPageLimit(adapter.getCount() - 1);
        viewPager.setAdapter(adapter);

        viewPager.addOnPageChangeListener(viewListener);
    }

    public void agregaIndicateDots(int pos, int nbr) {
        dotsSlide = new TextView[nbr];
        linearDots.removeAllViews();

        for (int i = 0; i < dotsSlide.length; i++) {
            dotsSlide[i] = new TextView(this);
            dotsSlide[i].setText(Html.fromHtml("&#8226;"));
            dotsSlide[i].setTextSize(35);
            dotsSlide[i].setTextColor(getResources().getColor(R.color.colorWhiteTransparent));
            linearDots.addView(dotsSlide[i]);
        }

        if (dotsSlide.length > 0) {
            dotsSlide[pos].setTextColor(getResources().getColor(R.color.colorWhite));
        }

    }

    ViewPager.OnPageChangeListener viewListener = new ViewPager.OnPageChangeListener() {
        @Override
        public void onPageScrolled(int i, float v, int i1) {
        }

        @Override
        public void onPageSelected(int i) {
            agregaIndicateDots(i, adapter.getCount());
        }

        @Override
        public void onPageScrollStateChanged(int i) {
        }
    };

    public class SectionsPageAdapter extends FragmentPagerAdapter {
        private final List<Fragment> mFragmentList = new ArrayList();
        private final List<String> mFragmentTitleList = new ArrayList();

        public void addFragment(Fragment fragment, String title) {
            mFragmentList.add(fragment);
            mFragmentTitleList.add(title);
        }

        public SectionsPageAdapter(FragmentManager fm) {
            super(fm);
        }


        @Nullable
        @Override
        public CharSequence getPageTitle(int position) {
            return super.getPageTitle(position);
        }

        @Override
        public Fragment getItem(int position) {
            return mFragmentList.get(position);
        }

        // When Android recreates the activity, keep a reference to the fragments really shown
        @Override
        public Object instantiateItem(ViewGroup container, int position) {
            Object f = super.instantiateItem(container, position);
            if (f instanceof AppConfig1Fragment)
                appConfigPage1 = (AppConfig1Fragment) f;
            else if (f instanceof AppConfig2Fragment)
                appConfigPage2 = (AppConfig2Fragment) f;
            return f;
        }

        @Override
        public int getCount() {
            return mFragmentList.size();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mTTS != null)
            mTTS.shutdown();
    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_application_config, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //share screen
        if (id == R.id.action_share) {
            ShareHandler.takeScreenShot(findViewById(android.R.id.content).getRootView(), this);
            return true;
        }
        //open help screen
        if (id == R.id.action_help) {
            Intent i = new Intent(AppTabConfigActivity.this, HelpActivity.class);
            i.putExtra("help_file", "help_config");
            startActivity(i);
            return true;
        }

        if (id == R.id.action_about) {
            Intent i = new Intent(AppTabConfigActivity.this, AboutActivity.class);
            startActivity(i);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
