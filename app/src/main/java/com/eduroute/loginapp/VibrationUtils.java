package com.eduroute.loginapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

public class VibrationUtils {

    public static void vibrate(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        
        // Check if vibration is enabled in settings
        boolean isVibrationEnabled = sharedPreferences.getBoolean("vibration_enabled", false);
        if (!isVibrationEnabled) return;

        // Get vibration duration from settings (default to 500ms)
        long duration = (long) sharedPreferences.getFloat("vibration_duration", 500f);

        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(duration);
            }
        }
    }
}
