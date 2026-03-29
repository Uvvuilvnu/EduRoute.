package com.eduroute.loginapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.core.app.NotificationCompat;

import java.util.Collections;
import java.util.Locale;

public class ScheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String subjectName = intent.getStringExtra("subjectName");
        String roomNumber = intent.getStringExtra("roomNumber");
        int hour = intent.getIntExtra("hour", 0);
        int minute = intent.getIntExtra("minute", 0);
        String day = intent.getStringExtra("day");

        sendNotification(context, subjectName, roomNumber, hour, minute);
        vibrate(context);

        // To make it "work in the background" for the next week's occurrence
        if (subjectName != null && day != null) {
            Schedule schedule = new Schedule(subjectName, hour, minute, Collections.singletonList(day), roomNumber != null ? roomNumber : "");
            AlarmUtils.scheduleAlarm(context, schedule);
        }
    }

    private void sendNotification(Context context, String subjectName, String roomNumber, int hour, int minute) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "edu_route_schedule_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Schedule Notifications", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            notificationManager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
        String contentText = "It's time for " + subjectName + " at " + timeStr;
        if (roomNumber != null && !roomNumber.isEmpty()) {
            contentText += " in Room " + roomNumber;
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_settings)
                .setContentTitle("Schedule Match: " + subjectName)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_MAX) // Use MAX for heads-up
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setSound(defaultSoundUri)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void vibrate(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        boolean isVibrationEnabled = sharedPreferences.getBoolean("vibration_enabled", false);
        if (!isVibrationEnabled) return;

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
