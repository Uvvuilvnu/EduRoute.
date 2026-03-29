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
import java.io.Serializable;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class EditScheduleFragment extends Fragment {

    private static final String ARG_SCHEDULE = "schedule";

    private TextInputEditText subjectNameEditText;
    private TimePicker timePicker;
    private MaterialButtonToggleGroup toggleButtonGroup;
    private TextInputEditText roomNumberEditText;

    private Schedule scheduleToEdit;

    public static EditScheduleFragment newInstance(Schedule schedule) {
        EditScheduleFragment fragment = new EditScheduleFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_SCHEDULE, (Serializable) schedule);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            scheduleToEdit = (Schedule) getArguments().getSerializable(ARG_SCHEDULE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.edit_schedule, container, false);

        subjectNameEditText = view.findViewById(R.id.subject_name_edit_text);
        timePicker = view.findViewById(R.id.time_picker);
        toggleButtonGroup = view.findViewById(R.id.toggle_button_group);
        roomNumberEditText = view.findViewById(R.id.room_number_edit_text);

        if (scheduleToEdit != null) {
            subjectNameEditText.setText(scheduleToEdit.getSubjectName());
            timePicker.setHour(scheduleToEdit.getHour());
            timePicker.setMinute(scheduleToEdit.getMinute());
            roomNumberEditText.setText(scheduleToEdit.getRoomNumber());

            // Check buttons based on previously selected days
            for (String day : scheduleToEdit.getDaysOfWeek()) {
                if (day.equals("Mo")) toggleButtonGroup.check(R.id.monday_button);
                if (day.equals("Tu")) toggleButtonGroup.check(R.id.tuesday_button);
                if (day.equals("We")) toggleButtonGroup.check(R.id.wednesday_button);
                if (day.equals("Th")) toggleButtonGroup.check(R.id.thursday_button);
                if (day.equals("Fr")) toggleButtonGroup.check(R.id.friday_button);
                if (day.equals("Sa")) toggleButtonGroup.check(R.id.saturday_button);
                if (day.equals("Su")) toggleButtonGroup.check(R.id.sunday_button);
            }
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

        Schedule updatedSchedule = new Schedule(subjectName, hour, minute, daysOfWeek, roomNumber);

        try {
            SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
            String username = sharedPreferences.getString("username", null);

            if (username == null) {
                Toast.makeText(getContext(), "You must be logged in to save a schedule", Toast.LENGTH_SHORT).show();
                return;
            }

            String fileName = "schedules_" + username + ".json";
            List<Schedule> schedules = readSchedules(fileName);

            // Find and update the schedule
            for (int i = 0; i < schedules.size(); i++) {
                if (schedules.get(i).getSubjectName().equals(scheduleToEdit.getSubjectName())) {
                    // Cancel old alarm
                    AlarmUtils.cancelAlarm(requireContext(), schedules.get(i));
                    
                    schedules.set(i, updatedSchedule);
                    
                    // Schedule new alarm
                    AlarmUtils.scheduleAlarm(requireContext(), updatedSchedule);
                    break;
                }
            }

            saveSchedules(fileName, schedules);

            Toast.makeText(getContext(), "Schedule updated!", Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Failed to update schedule.", Toast.LENGTH_SHORT).show();
        }
    }

    private List<Schedule> readSchedules(String fileName) throws IOException {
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
    }

    private void saveSchedules(String fileName, List<Schedule> schedules) throws IOException {
        Gson gson = new Gson();
        String json = gson.toJson(schedules);

        FileOutputStream fos = requireContext().openFileOutput(fileName, Context.MODE_PRIVATE);
        fos.write(json.getBytes());
        fos.close();
    }
}
