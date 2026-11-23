package com.bdureau.simplemodeltracker;
/**
 * @description: This share a screen using Whats app, mail etc ...
 * @author: boris.dureau@neuf.fr
 **/

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ShareHandler {
    private static final String TAG = "ShareHandler";

    public static void takeScreenShot(View view, Context ctx) {
        if (view.getWidth() <= 0 || view.getHeight() <= 0)
            return;
        // no ":" in the name: it is not allowed on many file systems and in some apps
        String date = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());

        File mainDir = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "FileShare");
        if (!mainDir.exists() && !mainDir.mkdirs()) {
            Log.e(TAG, "cannot create " + mainDir);
            Toast.makeText(ctx, R.string.share_error, Toast.LENGTH_SHORT).show();
            return;
        }
        File imageFile = new File(mainDir, "SimpleTracker-" + date + ".png");

        // draws the view in a bitmap (the drawing cache is deprecated)
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));

        try (FileOutputStream fileOutputStream = new FileOutputStream(imageFile)) {
            // PNG file with a .png extension (it was a PNG named .jpeg)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream);
        } catch (IOException e) {
            Log.e(TAG, "cannot save the screenshot", e);
            Toast.makeText(ctx, R.string.share_error, Toast.LENGTH_SHORT).show();
            return;
        } finally {
            bitmap.recycle();
        }
        shareScreenShot(imageFile, ctx);
    }

    //Share ScreenShot
    public static void shareScreenShot(File imageFile, Context ctx) {
        Uri uri = FileProvider.getUriForFile(ctx, BuildConfig.APPLICATION_ID + ".provider", imageFile);

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.simpletracker_has_shared));
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        // the clip data and the flag give the read permission to the app chosen by the user
        intent.setClipData(ClipData.newRawUri("", uri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent chooser = Intent.createChooser(intent, ctx.getString(R.string.share_with));
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(chooser);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(ctx, R.string.no_app_available, Toast.LENGTH_SHORT).show();
        }
    }
}
