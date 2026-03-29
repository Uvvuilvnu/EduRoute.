package com.eduroute.loginapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AddScheduleFragment extends Fragment {

    private TextInputEditText subjectNameEditText;
    private TimePicker timePicker;
    private MaterialButtonToggleGroup toggleButtonGroup;
    private TextInputEditText roomNumberEditText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.add_schedule, container, false);

        subjectNameEditText = view.findViewById(R.id.subject_name_edit_text);
        timePicker = view.findViewById(R.id.time_picker);
        toggleButtonGroup = view.findViewById(R.id.toggle_button_group);
        roomNumberEditText = view.findViewById(R.id.room_number_edit_text);

        // Detect current time and day of the week to set as defaults
        Calendar calendar = Calendar.getInstance();
        timePicker.setHour(calendar.get(Calendar.HOUR_OF_DAY));
        timePicker.setMinute(calendar.get(Calendar.MINUTE));

        int currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
        switch (currentDayOfWeek) {
            case Calendar.SUNDAY: toggleButtonGroup.check(R.id.sunday_button); break;
            case Calendar.MONDAY: toggleButtonGroup.check(R.id.monday_button); break;
            case Calendar.TUESDAY: toggleButtonGroup.check(R.id.tuesday_button); break;
            case Calendar.WEDNESDAY: toggleButtonGroup.check(R.id.wednesday_button); break;
            case Calendar.THURSDAY: toggleButtonGroup.check(R.id.thursday_button); break;
            case Calendar.FRIDAY: toggleButtonGroup.check(R.id.friday_button); break;
            case Calendar.SATURDAY: toggleButtonGroup.check(R.id.saturday_button); break;
        }

        Button saveButton = view.findViewById(R.id.save_button);
        saveButton.setOnClickListener(v -> saveSchedule());

        Button cancelButton = view.findViewById(R.id.cancel_button);
        cancelButton.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        return view;
    }

    private void saveSchedule() {
        String subjectName = subjectNameEditText.getText().toString().trim();
        int hour = timePicker.getHour();
        int minute = timePicker.getMinute();
        List<String> daysOfWeek = new ArrayList<>();
        for (int id : toggleButtonGroup.getCheckedButtonIds()) {
            Button button = toggleButtonGroup.findViewById(id);
            daysOfWeek.add(button.getText().toString());
        }
        String roomNumber = roomNumberEditText.getText().toString().trim();

        if (subjectName.isEmpty()) {
            subjectNameEditText.setError("Subject name is required");
            return;
        }

        if (daysOfWeek.isEmpty()) {
            Toast.makeText(getContext(), "Please select at least one day", Toast.LENGTH_SHORT).show();
            return;
        }

        Schedule newSchedule = new Schedule(subjectName, hour, minute, daysOfWeek, roomNumber);

        try {
            SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
            String username = sharedPreferences.getString("username", null);

            if (username == null) {
                Toast.makeText(getContext(), "You must be logged in to save a schedule", Toast.LENGTH_SHORT).show();
                return;
            }

            String fileName = "schedules_" + username + ".json";
            List<Schedule> schedules = readSchedules(fileName);
            schedules.add(newSchedule);

            Gson gson = new Gson();
            String json = gson.toJson(schedules);

            FileOutputStream fos = requireContext().openFileOutput(fileName, Context.MODE_PRIVATE);
            fos.write(json.getBytes());
            fos.close();

            // Schedule the alarm
            AlarmUtils.scheduleAlarm(requireContext(), newSchedule);

            Toast.makeText(getContext(), "Schedule saved!", Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Failed to save schedule.", Toast.LENGTH_SHORT).show();
        }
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
}
