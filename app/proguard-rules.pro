# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   https://developer.android.com/build/shrink-code

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# =====================================================================
#  Règles R8 pour SimpleModelTracker (com.bdureau.simplemodeltracker)
# =====================================================================

# --- Stack traces lisibles dans Play Console (avec mapping.txt) ---
# (lignes de ton modèle, maintenant décommentées)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# ---------------------------------------------------------------------
#  Bibliothèques locales (.aar dans libs/)
#  Elles n'apportent pas leurs propres règles R8 et utilisent
#  la réflexion : on les garde entières pour éviter les crashs.
# ---------------------------------------------------------------------

# USB serial (felHR85, version locale Android 12)
-keep class com.felhr.** { *; }
-dontwarn com.felhr.**

# Physicaloid (USB / Arduino)
-keep class com.physicaloid.** { *; }
-dontwarn com.physicaloid.**

# ---------------------------------------------------------------------
#  Bibliothèques Maven
# ---------------------------------------------------------------------

# osmdroid
-dontwarn org.osmdroid.**

# Okio
-dontwarn okio.**

# ---------------------------------------------------------------------
#  Code de l'application
# ---------------------------------------------------------------------

# Classes Serializable (sauvegarde / passage entre activités)
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Méthodes appelées depuis le XML (android:onClick="...")
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}

# Méthodes natives (JNI)
-keepclasseswithmembernames class * {
    native <methods>;
}

# Si un crash apparaît sur une classe de l'appli en release, décommente :
# -keep class com.bdureau.simplemodeltracker.** { *; }
