package com.bdureau.simplemodeltracker;
/**
 * @description: Single place that decides which language is used by the screens, the help
 * files and the text to speech, so that they are always consistent.
 **/

import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.bdureau.simplemodeltracker.config.GlobalConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LanguageHelper {

    // Languages for which the application has translated texts (res/values-xx) and help files
    public static final List<String> SUPPORTED_LANGUAGES = Arrays.asList("en", "fr", "es", "it", "nl", "ru");

    // Value of the "Application language" setting that forces English
    private static final int LANGUAGE_ENGLISH = 1;

    private LanguageHelper() {
    }

    /**
     * Applies the "Application language" setting to every screen of the application.
     * "Phone language" uses the phone language, "English" forces English.
     */
    public static void applyAppLanguage(GlobalConfig cfg) {
        LocaleListCompat wanted = (cfg.getApplicationLanguage() == LANGUAGE_ENGLISH)
                ? LocaleListCompat.forLanguageTags("en")
                : LocaleListCompat.getEmptyLocaleList();
        if (!wanted.equals(AppCompatDelegate.getApplicationLocales()))
            AppCompatDelegate.setApplicationLocales(wanted);
    }

    /**
     * @return the language of the texts shown and spoken by the application ("en", "fr" ...):
     * English if forced, else the phone language if it is translated, else English
     */
    public static String getLanguage(GlobalConfig cfg) {
        if (cfg.getApplicationLanguage() == LANGUAGE_ENGLISH)
            return "en";
        String phone = Locale.getDefault().getLanguage();
        return SUPPORTED_LANGUAGES.contains(phone) ? phone : "en";
    }

    /**
     * @return the locale of the text to speech: the phone locale (keeps the country, e.g. fr_CA)
     * when its language is used, English otherwise
     */
    public static Locale getTtsLocale(GlobalConfig cfg) {
        String lang = getLanguage(cfg);
        if (lang.equals(Locale.getDefault().getLanguage()))
            return Locale.getDefault();
        return new Locale(lang);
    }

    /**
     * @return the voices of the text to speech language, sorted by name so that the index
     * saved in the settings always designates the same voice
     */
    public static List<Voice> getVoices(TextToSpeech tts, GlobalConfig cfg) {
        List<Voice> result = new ArrayList<>();
        if (tts == null)
            return result;
        String lang = getLanguage(cfg);
        Set<Voice> voices;
        try {
            voices = tts.getVoices();
        } catch (Exception e) {
            return result;
        }
        if (voices == null)
            return result;
        for (Voice v : voices) {
            if (v.getLocale() != null && lang.equals(v.getLocale().getLanguage()))
                result.add(v);
        }
        Collections.sort(result, new Comparator<Voice>() {
            @Override
            public int compare(Voice a, Voice b) {
                return a.getName().compareTo(b.getName());
            }
        });
        return result;
    }

    /**
     * Sets the language and the voice chosen in the settings on a text to speech engine.
     *
     * @return the result of TextToSpeech.setLanguage
     */
    public static int setupTts(TextToSpeech tts, GlobalConfig cfg, int voiceIndex) {
        int result = tts.setLanguage(getTtsLocale(cfg));
        List<Voice> voices = getVoices(tts, cfg);
        if (voiceIndex >= 0 && voiceIndex < voices.size()) {
            try {
                tts.setVoice(voices.get(voiceIndex));
            } catch (Exception e) {
                // keep the default voice of the language
            }
        }
        return result;
    }

    /**
     * @return the asset url of a help file in the application language
     * (help files: name.html for English, name_xx.html for the other languages)
     */
    public static String getHelpUrl(GlobalConfig cfg, String fileName) {
        String lang = getLanguage(cfg);
        String suffix = "en".equals(lang) ? "" : "_" + lang;
        return "file:///android_asset/help/" + fileName + suffix + ".html";
    }
}
