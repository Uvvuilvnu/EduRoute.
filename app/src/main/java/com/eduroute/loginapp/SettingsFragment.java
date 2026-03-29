package com.eduroute.loginapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.slider.Slider;

import java.util.Locale;

public class SettingsFragment extends Fragment {

    private DatabaseHelper db;
    private TextView userNameTextView, userIdTextView, tvDurationValue;
    private Button logoutButton, testVibrationButton;
    private CheckBox cb24Hour, cbVibration;
    private Slider sliderDuration;
    private String username;
    private SharedPreferences sharedPreferences;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        db = new DatabaseHelper(getActivity());
        sharedPreferences = getActivity().getSharedPreferences("EduRoute", Context.MODE_PRIVATE);
        username = sharedPreferences.getString("username", null);

        userNameTextView = view.findViewById(R.id.user_name);
        userIdTextView = view.findViewById(R.id.user_id);
        logoutButton = view.findViewById(R.id.btnLogout);
        cb24Hour = view.findViewById(R.id.cb_24hour);
        
        cbVibration = view.findViewById(R.id.cb_vibration);
        sliderDuration = view.findViewById(R.id.slider_duration);
        tvDurationValue = view.findViewById(R.id.tv_duration_value);
        testVibrationButton = view.findViewById(R.id.btn_test_vibration);

        // Load saved preferences
        boolean is24Hour = sharedPreferences.getBoolean("is24Hour", true);
        cb24Hour.setChecked(is24Hour);

        boolean isVibrationEnabled = sharedPreferences.getBoolean("vibration_enabled", false);
        cbVibration.setChecked(isVibrationEnabled);
        
        float savedDuration = sharedPreferences.getFloat("vibration_duration", 500f);
        // Ensure savedDuration is within the new range [1, 5000]
        if (savedDuration < 1.0f) {
            savedDuration = 1.0f;
        }
        sliderDuration.setValue(savedDuration);
        tvDurationValue.setText(String.format(Locale.getDefault(), "%.0f", savedDuration));

        // Listeners
        cb24Hour.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("is24Hour", isChecked).apply();
        });

        cbVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("vibration_enabled", isChecked).apply();
        });

        sliderDuration.addOnChangeListener((slider, value, fromUser) -> {
            tvDurationValue.setText(String.format(Locale.getDefault(), "%.0f", value));
            sharedPreferences.edit().putFloat("vibration_duration", value).apply();
        });

        testVibrationButton.setOnClickListener(v -> {
            if (cbVibration.isChecked()) {
                testVibration((long) sliderDuration.getValue());
            } else {
                Toast.makeText(getContext(), "Vibration is disabled", Toast.LENGTH_SHORT).show();
            }
        });

        logoutButton.setOnClickListener(v -> {
            sharedPreferences.edit().clear().apply();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }

    private void testVibration(long duration) {
        Vibrator vibrator = (Vibrator) getActivity().getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(duration);
            }
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (username != null) {
            Cursor cursor = db.getUser(username);
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL2));
                String userId = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL4));

                userNameTextView.setText(name);
                userIdTextView.setText(userId);
                cursor.close();
            }
        }
    }
}
