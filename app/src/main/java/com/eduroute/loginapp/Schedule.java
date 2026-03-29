package com.eduroute.loginapp;

import java.io.Serializable;
import java.util.List;

public class Schedule implements Serializable {
    private String subjectName;
    private int hour;
    private int minute;
    private List<String> daysOfWeek;
    private String roomNumber;

    public Schedule(String subjectName, int hour, int minute, List<String> daysOfWeek, String roomNumber) {
        this.subjectName = subjectName;
        this.hour = hour;
        this.minute = minute;
        this.daysOfWeek = daysOfWeek;
        this.roomNumber = roomNumber;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public List<String> getDaysOfWeek() {
        return daysOfWeek;
    }

    public String getRoomNumber() {
        return roomNumber;
    }
}
