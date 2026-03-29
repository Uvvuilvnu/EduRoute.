package com.eduroute.loginapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.fragment.app.Fragment;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private TextView tvDay, tvTime;
    private final Handler handler = new Handler();
    private Runnable updateTimeRunnable;
    private SharedPreferences sharedPreferences;
    private List<Schedule> schedules = new ArrayList<>();
    private String lastNotifiedKey = ""; // Format: "day_hour_minute"

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createNotificationChannel();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        tvDay = view.findViewById(R.id.tv_day);
        tvTime = view.findViewById(R.id.tv_time);

        sharedPreferences = requireActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);

        updateTimeRunnable = new Runnable() {
            @Override
            public void run() {
                updateDateTime();
                handler.postDelayed(this, 1000); // Update every second
            }
        };

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSchedules();
        handler.post(updateTimeRunnable);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(updateTimeRunnable);
    }

    private void loadSchedules() {
        String username = sharedPreferences.getString("username", null);
        if (username != null) {
            schedules = readSchedules("schedules_" + username + ".json");
        }
    }

    private void updateDateTime() {
        Calendar calendar = Calendar.getInstance();
        
        // Day of the week for display
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
        String dayOfWeek = dayFormat.format(calendar.getTime());

        // Day of the week for comparison (matching "Su", "Mo", "Tu", etc. from AddScheduleFragment)
        String[] shortDays = {"", "Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
        String compareDay = shortDays[calendar.get(Calendar.DAY_OF_WEEK)];

        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
        int currentMinute = calendar.get(Calendar.MINUTE);
        
        // Time format preference
        boolean is24Hour = sharedPreferences.getBoolean("is24Hour", true);
        String pattern = is24Hour ? "HH:mm:ss" : "hh:mm:ss a";
        
        // Time
        SimpleDateFormat timeFormat = new SimpleDateFormat(pattern, Locale.getDefault());
        String currentTime = timeFormat.format(calendar.getTime());

        tvDay.setText(dayOfWeek);
        tvTime.setText(currentTime);

        checkSchedules(compareDay, currentHour, currentMinute);
    }

    private void checkSchedules(String day, int hour, int minute) {
        String key = day + "_" + hour + "_" + minute;
        if (key.equals(lastNotifiedKey)) {
            return;
        }

        for (Schedule schedule : schedules) {
            if (schedule.getDaysOfWeek().contains(day) && 
                schedule.getHour() == hour && 
                schedule.getMinute() == minute) {
                
                sendNotification(schedule);
                vibrate();
                lastNotifiedKey = key;
                break; // Notify once per minute if multiple match
            }
        }
    }

    private void sendNotification(Schedule schedule) {
        if (getContext() == null) return;
        
        NotificationManager notificationManager = (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "edu_route_schedule_channel";

        Intent intent = new Intent(requireContext(), HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(requireContext(), 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d", schedule.getHour(), schedule.getMinute());
        String contentText = "It's time for " + schedule.getSubjectName() + " at " + timeStr;
        if (schedule.getRoomNumber() != null && !schedule.getRoomNumber().isEmpty()) {
            contentText += " in Room " + schedule.getRoomNumber();
        }
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(requireContext(), channelId)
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

    private void vibrate() {
        if (getContext() == null) return;

        // Check if vibration is enabled in settings
        boolean isVibrationEnabled = sharedPreferences.getBoolean("vibration_enabled", false);
        if (!isVibrationEnabled) return;

        // Get vibration duration from settings
        long duration = (long) sharedPreferences.getFloat("vibration_duration", 500f);

        Vibrator vibrator = (Vibrator) requireContext().getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(duration);
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Schedule Notifications";
            String description = "Notifications for matching schedules";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel("edu_route_schedule_channel", name, importance);
            channel.setDescription(description);
            channel.enableVibration(true);
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            NotificationManager notificationManager = requireActivity().getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private List<Schedule> readSchedules(String fileName) {
        if (getContext() == null) return new ArrayList<>();
        try {
            FileInputStream fis = requireContext().openFileInput(fileName);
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
            List<Schedule> schedules = gson.fromJson(json, scheduleListType);

            return schedules != null ? schedules : new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }
}
