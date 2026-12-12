package com.xerox3025.printplugin;
import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;
public class PrintoraApplication extends Application {
 @Override public void onCreate(){super.onCreate();AppCompatDelegate.setDefaultNightMode(PreferenceManager.getDefaultSharedPreferences(this).getInt("printora_theme",AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));}
}