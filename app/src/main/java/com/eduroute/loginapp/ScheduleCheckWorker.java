package com.eduroute.loginapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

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

public class ScheduleCheckWorker extends Worker {

    public ScheduleCheckWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SharedPreferences sharedPreferences = context.getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        String username = sharedPreferences.getString("username", null);
        if (username == null) return Result.success();

        String fileName = "schedules_" + username + ".json";
        List<Schedule> schedules = readSchedules(context, fileName);

        Calendar now = Calendar.getInstance();
        String currentDay = getShortDay(now.get(Calendar.DAY_OF_WEEK));
        int currentHour = now.get(Calendar.HOUR_OF_DAY);
        int currentMinute = now.get(Calendar.MINUTE);

        for (Schedule schedule : schedules) {
            if (schedule.getDaysOfWeek().contains(currentDay) &&
                schedule.getHour() == currentHour &&
                schedule.getMinute() == currentMinute) {

                // Open the app
                Intent intent = new Intent(context, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(intent);
                break;
            }
        }

        return Result.success();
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
}
