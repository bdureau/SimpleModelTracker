package com.bdureau.simplemodeltracker.Help;

import androidx.appcompat.app.AppCompatActivity;
//import androidx.appcompat.app.AppCompatDelegate;

import android.content.Intent;
//import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;

import com.bdureau.simplemodeltracker.ConsoleApplication;
import com.bdureau.simplemodeltracker.LanguageHelper;
import com.bdureau.simplemodeltracker.R;

import java.util.Locale;

/**
 * @description: This read and display the html help file
 * @author: boris.dureau@neuf.fr
 **/

public class HelpActivity extends AppCompatActivity {
    Button btnDismiss;
    WebView webView;
    ConsoleApplication myBT;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        //get the bluetooth Application pointer
        myBT = (ConsoleApplication) getApplication();
        //Check the local and force it if needed
        //getApplicationContext().getResources().updateConfiguration(myBT.getAppLocal(), null);
        Log.d("language", "Help file");
        setContentView(R.layout.activity_help);
        webView = (WebView) findViewById(R.id.webView);

        WebSettings webSetting = webView.getSettings();

        webSetting.setBuiltInZoomControls(true);
        webSetting.setJavaScriptEnabled(true);

        webView.setWebViewClient(new WebViewClient());
        //if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
        //webView.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        //webView.getSettings().setAllowFileAccess(true);

        Intent newint = getIntent();
        String FileName = newint.getStringExtra("help_file");

        // help file in the application language (fr, es, it, nl, ru), English otherwise
        String url = LanguageHelper.getHelpUrl(myBT.getAppConf(), FileName);
        Log.d("language", url);
        webView.loadUrl(url);

        btnDismiss = (Button) findViewById(R.id.butClose);
        btnDismiss.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();      //exit the help activity
            }
        });
    }

    private class WebViewClient extends android.webkit.WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return super.shouldOverrideUrlLoading(view, url);
        }
    }
}
