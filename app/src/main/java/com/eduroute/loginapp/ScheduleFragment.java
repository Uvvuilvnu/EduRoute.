package com.eduroute.loginapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScheduleFragment extends Fragment implements ScheduleAdapter.OnScheduleInteractionListener {

    private RecyclerView schedulesRecyclerView;
    private FloatingActionButton addScheduleFab;
    private ScheduleAdapter scheduleAdapter;
    private List<Schedule> schedules = new ArrayList<>();
    private String username;

    private final Map<String, Integer> dayOrder = new HashMap<String, Integer>() {{
        put("monday", 1);
        put("tuesday", 2);
        put("wednesday", 3);
        put("thursday", 4);
        put("friday", 5);
        put("saturday", 6);
        put("sunday", 7);
        put("mon", 1);
        put("tue", 2);
        put("wed", 3);
        put("thu", 4);
        put("fri", 5);
        put("sat", 6);
        put("sun", 7);
    }};

    private int getDayOrder(String day) {
        return dayOrder.getOrDefault(day.toLowerCase(), 8);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);

        schedulesRecyclerView = view.findViewById(R.id.schedules_recycler_view);
        addScheduleFab = view.findViewById(R.id.add_schedule_fab);

        SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        username = sharedPreferences.getString("username", null);
        boolean is24Hour = sharedPreferences.getBoolean("is24Hour", true);

        loadAndSortSchedules();

        scheduleAdapter = new ScheduleAdapter(schedules, this, is24Hour);
        schedulesRecyclerView.setAdapter(scheduleAdapter);

        addScheduleFab.setOnClickListener(v -> {
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new AddScheduleFragment())
                    .addToBackStack(null)
                    .commit();
        });

        return view;
    }

    private void loadAndSortSchedules() {
        if (username != null) {
            schedules = readSchedules("schedules_" + username + ".json");
        } else {
            schedules = new ArrayList<>();
        }

        Collections.sort(schedules, (s1, s2) -> {
            int s1EarliestDay = s1.getDaysOfWeek().stream()
                    .mapToInt(this::getDayOrder)
                    .min()
                    .orElse(8);

            int s2EarliestDay = s2.getDaysOfWeek().stream()
                    .mapToInt(this::getDayOrder)
                    .min()
                    .orElse(8);

            if (s1EarliestDay != s2EarliestDay) {
                return Integer.compare(s1EarliestDay, s2EarliestDay);
            }

            if (s1.getHour() != s2.getHour()) {
                return Integer.compare(s1.getHour(), s2.getHour());
            }

            return Integer.compare(s1.getMinute(), s2.getMinute());
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (scheduleAdapter != null) {
            SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
            boolean is24Hour = sharedPreferences.getBoolean("is24Hour", true);
            scheduleAdapter.setIs24Hour(is24Hour);
        }
    }

    @Override
    public void onEditClick(Schedule schedule) {
        EditScheduleFragment editScheduleFragment = EditScheduleFragment.newInstance(schedule);
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, editScheduleFragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onDeleteClick(Schedule schedule) {
        // Cancel the alarm before deleting
        AlarmUtils.cancelAlarm(requireContext(), schedule);

        schedules.remove(schedule);
        saveSchedules("schedules_" + username + ".json", schedules);
        loadAndSortSchedules();
        scheduleAdapter.updateSchedules(schedules);
        Toast.makeText(getContext(), "Schedule deleted", Toast.LENGTH_SHORT).show();
    }

    private List<Schedule> readSchedules(String fileName) {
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

    private void saveSchedules(String fileName, List<Schedule> schedules) {
        try {
            Gson gson = new Gson();
            String json = gson.toJson(schedules);

            FileOutputStream fos = requireContext().openFileOutput(fileName, Context.MODE_PRIVATE);
            fos.write(json.getBytes());
            fos.close();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Failed to save schedules.", Toast.LENGTH_SHORT).show();
        }
    }
}
