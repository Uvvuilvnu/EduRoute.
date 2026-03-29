package com.eduroute.loginapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AlarmUtils {

    public static void scheduleAlarm(Context context, Schedule schedule) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        List<String> days = schedule.getDaysOfWeek();
        for (String day : days) {
            int dayOfWeek = getDayOfWeekInt(day);
            if (dayOfWeek == -1) continue;

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, schedule.getHour());
            calendar.set(Calendar.MINUTE, schedule.getMinute());
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek);

            // If the time has already passed today, schedule for next week
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 7);
            }

            Intent intent = new Intent(context, ScheduleReceiver.class);
            intent.putExtra("subjectName", schedule.getSubjectName());
            intent.putExtra("roomNumber", schedule.getRoomNumber());
            intent.putExtra("hour", schedule.getHour());
            intent.putExtra("minute", schedule.getMinute());
            intent.putExtra("day", day);
            
            int requestCode = (schedule.getSubjectName() + day).hashCode();
            
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, 
                    requestCode, 
                    intent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }
    }

    public static void cancelAlarm(Context context, Schedule schedule) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        List<String> days = schedule.getDaysOfWeek();
        for (String day : days) {
            Intent intent = new Intent(context, ScheduleReceiver.class);
            int requestCode = (schedule.getSubjectName() + day).hashCode();
            
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, 
                    requestCode, 
                    intent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    public static void rescheduleAllAlarms(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        String username = sharedPreferences.getString("username", null);
        if (username == null) return;

        String fileName = "schedules_" + username + ".json";
        List<Schedule> schedules = readSchedules(context, fileName);
        for (Schedule schedule : schedules) {
            scheduleAlarm(context, schedule);
        }
    }

    private static List<Schedule> readSchedules(Context context, String fileName) {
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
            List<Schedule> schedules = gson.fromJson(json, scheduleListType);

            return schedules != null ? schedules : new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private static int getDayOfWeekInt(String day) {
        switch (day) {
            case "Su": return Calendar.SUNDAY;
            case "Mo": return Calendar.MONDAY;
            case "Tu": return Calendar.TUESDAY;
            case "We": return Calendar.WEDNESDAY;
            case "Th": return Calendar.THURSDAY;
            case "Fr": return Calendar.FRIDAY;
            case "Sa": return Calendar.SATURDAY;
            // Fallback for full names or other variations
            case "Sun": case "Sunday": return Calendar.SUNDAY;
            case "Mon": case "Monday": return Calendar.MONDAY;
            case "Tue": case "Tuesday": return Calendar.TUESDAY;
            case "Wed": case "Wednesday": return Calendar.WEDNESDAY;
            case "Thu": case "Thursday": return Calendar.THURSDAY;
            case "Fri": case "Friday": return Calendar.FRIDAY;
            case "Sat": case "Saturday": return Calendar.SATURDAY;
            default: return -1;
        }
    }
}
