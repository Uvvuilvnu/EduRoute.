package com.eduroute.loginapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ScheduleForegroundService extends Service {

    private static final String CHANNEL_ID = "ScheduleForegroundServiceChannel";
    private static final String NOTIFICATION_CHANNEL_ID = "edu_route_schedule_channel";
    private final Handler handler = new Handler();
    private Runnable checkRunnable;
    private static final long CHECK_INTERVAL = 30 * 60 * 1000; // 30 minutes
    private final Set<String> notifiedSchedules = new HashSet<>();

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("EduRoute Background Service")
                .setContentText("Monitoring your schedule...")
                .setSmallIcon(R.drawable.ic_settings)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
        startForeground(1, notification);

        checkRunnable = new Runnable() {
            @Override
            public void run() {
                checkSchedules();
                handler.postDelayed(this, CHECK_INTERVAL);
            }
        };
        handler.post(checkRunnable);
    }

    private void checkSchedules() {
        SharedPreferences sharedPreferences = getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        String username = sharedPreferences.getString("username", null);
        if (username == null) return;

        String fileName = "schedules_" + username + ".json";
        List<Schedule> schedules = readSchedules(this, fileName);

        Calendar now = Calendar.getInstance();
        String currentDay = getShortDay(now.get(Calendar.DAY_OF_WEEK));
        long nowMillis = now.getTimeInMillis();

        for (Schedule schedule : schedules) {
            if (schedule.getDaysOfWeek().contains(currentDay)) {
                Calendar scheduleTime = (Calendar) now.clone();
                scheduleTime.set(Calendar.HOUR_OF_DAY, schedule.getHour());
                scheduleTime.set(Calendar.MINUTE, schedule.getMinute());
                scheduleTime.set(Calendar.SECOND, 0);
                scheduleTime.set(Calendar.MILLISECOND, 0);

                long diffMillis = scheduleTime.getTimeInMillis() - nowMillis;
                long diffMinutes = diffMillis / (60 * 1000);

                // If schedule is happening now or within the next 30 minutes
                if (diffMinutes >= -1 && diffMinutes <= 30) {
                    String scheduleKey = schedule.getSubjectName() + "_" + schedule.getHour() + "_" + schedule.getMinute() + "_" + currentDay;
                    
                    if (!notifiedSchedules.contains(scheduleKey)) {
                        sendNotification(schedule);
                        VibrationUtils.vibrate(this);
                        notifiedSchedules.add(scheduleKey);
                    }
                }
            }
        }
        
        // Cleanup old notifications from the set to prevent memory growth (e.g., daily cleanup)
        if (now.get(Calendar.HOUR_OF_DAY) == 0 && now.get(Calendar.MINUTE) < 30) {
            notifiedSchedules.clear();
        }
    }

    private void sendNotification(Schedule schedule) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d", schedule.getHour(), schedule.getMinute());
        String contentText = "It's time for " + schedule.getSubjectName() + " at " + timeStr;
        if (schedule.getRoomNumber() != null && !schedule.getRoomNumber().isEmpty()) {
            contentText += " in Room " + schedule.getRoomNumber();
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_settings)
                .setContentTitle("Schedule Match: " + schedule.getSubjectName())
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setSound(defaultSoundUri)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private List<Schedule> readSchedules(Context context, String fileName) {
        try {
            FileInputStream fis = context.openFileInput(fileName);
            InputStreamReader isr = new InputStreamReader(fis);
            BufferedReader bufferedReader = new BufferedReader(isr);
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                sb.append(line);
            }
            String json = sb.toString();
            Gson gson = new Gson();
            Type scheduleListType = new TypeToken<ArrayList<Schedule>>(){}.getType();
            return gson.fromJson(json, scheduleListType);
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private String getShortDay(int dayOfWeek) {
        switch (dayOfWeek) {
            case Calendar.SUNDAY: return "Su";
            case Calendar.MONDAY: return "Mo";
            case Calendar.TUESDAY: return "Tu";
            case Calendar.WEDNESDAY: return "We";
            case Calendar.THURSDAY: return "Th";
            case Calendar.FRIDAY: return "Fr";
            case Calendar.SATURDAY: return "Sa";
            default: return "";
        }
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Schedule Foreground Service Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            manager.createNotificationChannel(serviceChannel);

            NotificationChannel scheduleChannel = new NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Schedule Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            scheduleChannel.enableVibration(true);
            scheduleChannel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            manager.createNotificationChannel(scheduleChannel);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkRunnable);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
