package com.eduroute.loginapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder> {

    private List<Schedule> schedules;
    private final OnScheduleInteractionListener listener;
    private boolean is24Hour;

    public interface OnScheduleInteractionListener {
        void onEditClick(Schedule schedule);
        void onDeleteClick(Schedule schedule);
    }

    public ScheduleAdapter(List<Schedule> schedules, OnScheduleInteractionListener listener, boolean is24Hour) {
        this.schedules = schedules;
        this.listener = listener;
        this.is24Hour = is24Hour;
    }

    @NonNull
    @Override
    public ScheduleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.schedule_item, parent, false);
        return new ScheduleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ScheduleViewHolder holder, int position) {
        Schedule schedule = schedules.get(position);
        holder.subjectNameTextView.setText(schedule.getSubjectName());

        String timeStr;
        if (is24Hour) {
            timeStr = String.format(Locale.getDefault(), "%02d:%02d", schedule.getHour(), schedule.getMinute());
        } else {
            int hour = schedule.getHour();
            String amPm = hour >= 12 ? "PM" : "AM";
            int displayHour = hour % 12;
            if (displayHour == 0) displayHour = 12;
            timeStr = String.format(Locale.getDefault(), "%d:%02d %s", displayHour, schedule.getMinute(), amPm);
        }
        holder.timeTextView.setText(timeStr);

        holder.daysOfWeekTextView.setText(String.join(", ", schedule.getDaysOfWeek()));
        holder.roomNumberTextView.setText(schedule.getRoomNumber());

        holder.editButton.setOnClickListener(v -> listener.onEditClick(schedule));
        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClick(schedule));
    }

    @Override
    public int getItemCount() {
        return schedules.size();
    }

    public void updateSchedules(List<Schedule> newSchedules) {
        this.schedules = newSchedules;
        notifyDataSetChanged();
    }
    
    public void setIs24Hour(boolean is24Hour) {
        this.is24Hour = is24Hour;
        notifyDataSetChanged();
    }

    static class ScheduleViewHolder extends RecyclerView.ViewHolder {
        TextView subjectNameTextView;
        TextView timeTextView;
        TextView daysOfWeekTextView;
        TextView roomNumberTextView;
        ImageButton editButton;
        ImageButton deleteButton;

        public ScheduleViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectNameTextView = itemView.findViewById(R.id.subject_name_text_view);
            timeTextView = itemView.findViewById(R.id.time_text_view);
            daysOfWeekTextView = itemView.findViewById(R.id.days_of_week_text_view);
            roomNumberTextView = itemView.findViewById(R.id.room_number_text_view);
            editButton = itemView.findViewById(R.id.edit_button);
            deleteButton = itemView.findViewById(R.id.delete_button);
        }
    }
}
