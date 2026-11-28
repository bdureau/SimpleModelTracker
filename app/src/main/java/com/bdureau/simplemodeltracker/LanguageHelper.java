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
    public static final List<String> SUPPORTED_LANGUAGES = Arrays.asList(
            "en", "fr", "es", "it", "nl", "ru", "pl", "pt", "hu", "de");

    /*
     * Values of the "Application language" setting: 0 = phone language, then one forced
     * language per value. The order must never change (the value is saved in the settings,
     * 1 = English as in the previous versions); new languages are added at the end.
     */
    private static final String[] FORCED_LANGUAGES = {
            null, "en", "fr", "es", "it", "nl", "ru", "pl", "pt", "hu", "de"};
    /** Name of each language in its own language, as shown in the settings (same order). */
    private static final String[] LANGUAGE_NAMES = {
            null, "English", "Fran\u00e7ais", "Espa\u00f1ol", "Italiano", "Nederlands", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439",
            "Polski", "Portugu\u00eas", "Magyar", "Deutsch"};

    /**
     * @param phoneLanguageLabel translated text of the first choice ("Phone language")
     * @return the choices of the "Application language" setting, in the order of its values
     */
    public static String[] getLanguageChoices(String phoneLanguageLabel) {
        String[] items = LANGUAGE_NAMES.clone();
        items[0] = phoneLanguageLabel;
        return items;
    }

    /** @return the forced language of the setting ("fr" ...), or null for the phone language */
    private static String forcedLanguage(GlobalConfig cfg) {
        int v = cfg.getApplicationLanguage();
        return (v > 0 && v < FORCED_LANGUAGES.length) ? FORCED_LANGUAGES[v] : null;
    }

    private LanguageHelper() {
    }

    /**
     * Applies the "Application language" setting to every screen of the application.
     * "Phone language" uses the phone language, the other choices force their language.
     */
    public static void applyAppLanguage(GlobalConfig cfg) {
        String forced = forcedLanguage(cfg);
        LocaleListCompat wanted = (forced != null)
                ? LocaleListCompat.forLanguageTags(forced)
                : LocaleListCompat.getEmptyLocaleList();
        if (!wanted.equals(AppCompatDelegate.getApplicationLocales()))
            AppCompatDelegate.setApplicationLocales(wanted);
    }

    /**
     * @return the language of the texts shown and spoken by the application ("en", "fr" ...):
     * the forced language, else the phone language if it is translated, else English
     */
    public static String getLanguage(GlobalConfig cfg) {
        String forced = forcedLanguage(cfg);
        if (forced != null)
            return forced;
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
