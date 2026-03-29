package com.eduroute.loginapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eduroute.loginapp.data.Schedule
import com.eduroute.loginapp.data.ScheduleDao
import kotlinx.coroutines.launch

class AddScheduleViewModel(private val scheduleDao: ScheduleDao) : ViewModel() {

    fun insert(schedule: Schedule) {
        viewModelScope.launch {
            scheduleDao.insert(schedule)
        }
    }
}

class AddScheduleViewModelFactory(private val scheduleDao: ScheduleDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AddScheduleViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AddScheduleViewModel(scheduleDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
