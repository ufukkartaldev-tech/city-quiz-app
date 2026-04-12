package com.example.oyun.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.oyun.databinding.ActivityDailyTasksBinding // KROKİYİ BURADA TANIYORUZ
import com.example.oyun.data.DailyTaskData
import com.example.oyun.data.DailyTask
import com.example.oyun.managers.DailyTaskManager

@dagger.hilt.android.AndroidEntryPoint
class DailyTasksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDailyTasksBinding
    private lateinit var taskAdapter: DailyTaskAdapter

    @javax.inject.Inject
    lateinit var dailyTaskManager: DailyTaskManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDailyTasksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        loadTasks()
    }

    override fun onResume() {
        super.onResume()
        loadTasks()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        taskAdapter = DailyTaskAdapter(emptyList())
        binding.tasksRecyclerView.adapter = taskAdapter
        binding.tasksRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun loadTasks() {
        val tasks = dailyTaskManager.getDailyTasks()
        taskAdapter.updateTasks(tasks)
    }
}
