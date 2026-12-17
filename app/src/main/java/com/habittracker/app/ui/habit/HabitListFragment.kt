package com.habittracker.app.ui.habit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.habittracker.app.R
import com.habittracker.app.data.model.Habit
import com.habittracker.app.ui.addhabit.AddHabitActivity
import com.habittracker.app.ui.detail.HabitDetailActivity
import com.habittracker.app.ui.library.LibraryActivity
import com.habittracker.app.util.Extras
import kotlinx.coroutines.launch

class HabitListFragment : Fragment(R.layout.fragment_habit_list) {

    private val vm: HabitListViewModel by viewModels()
    private lateinit var adapter: HabitListAdapter
    private var isGrid = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnToggleLayout = view.findViewById<ImageButton>(R.id.btnToggleLayout)
        val btnAddHabit = view.findViewById<ImageButton>(R.id.btnAddHabit)
        val searchView = view.findViewById<SearchView>(R.id.searchView)
        val tvHabitCount = view.findViewById<TextView>(R.id.tvHabitCount)
        val rvHabits = view.findViewById<RecyclerView>(R.id.rvHabits)
        val progress = view.findViewById<ProgressBar>(R.id.progress)
        val layoutEmpty = view.findViewById<View>(R.id.layoutEmpty)
        val tvEmptyTitle = view.findViewById<TextView>(R.id.tvEmptyTitle)
        val tvEmptyDesc = view.findViewById<TextView>(R.id.tvEmptyDesc)
        val btnEmptyAdd = view.findViewById<Button>(R.id.btnEmptyAdd)
        val btnEmptyLibrary = view.findViewById<TextView>(R.id.btnEmptyLibrary)

        val prefs = requireContext().getSharedPreferences("habit_list_prefs", Context.MODE_PRIVATE)
        isGrid = prefs.getBoolean("is_grid", false)

        adapter = HabitListAdapter(
            onEditClick = { habit ->
                val intent = Intent(requireContext(), AddHabitActivity::class.java)
                    .putExtra(Extras.HABIT_ID, habit.id)
                startActivity(intent)
            },
            onDeleteClick = { habit ->
                confirmDelete(habit, view)
            },
            onItemClick = { habit ->
                val intent = Intent(requireContext(), HabitDetailActivity::class.java)
                    .putExtra(Extras.HABIT_ID, habit.id)
                startActivity(intent)
            }
        )

        rvHabits.adapter = adapter
        applyLayoutManager(rvHabits, btnToggleLayout)

        btnToggleLayout.setOnClickListener {
            isGrid = !isGrid
            prefs.edit().putBoolean("is_grid", isGrid).apply()
            applyLayoutManager(rvHabits, btnToggleLayout)
        }

        val openAddHabit = View.OnClickListener {
            startActivity(Intent(requireContext(), AddHabitActivity::class.java))
        }
        btnAddHabit.setOnClickListener(openAddHabit)
        btnEmptyAdd.setOnClickListener(openAddHabit)
        btnEmptyLibrary.setOnClickListener {
            startActivity(Intent(requireContext(), LibraryActivity::class.java))
        }

        // Giữ từ khóa khi xoay màn hình (A10 SearchView)
        searchView.setQuery(vm.query.value, false)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                vm.setQuery(newText ?: "")
                return true
            }
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.habits.collect { list ->
                        adapter.submitList(list)
                        val q = vm.query.value.trim()
                        tvHabitCount.text = if (q.isEmpty()) {
                            "${list.size} thói quen"
                        } else {
                            "${list.size} thói quen khớp “$q”"
                        }

                        val showEmpty = list.isEmpty() && !vm.loading.value
                        layoutEmpty.visibility = if (showEmpty) View.VISIBLE else View.GONE
                        if (showEmpty) {
                            if (vm.totalCount.value == 0) {
                                tvEmptyTitle.text = "Chưa có thói quen nào"
                                tvEmptyDesc.text = "Bắt đầu bằng một việc nhỏ, làm được mỗi ngày."
                                btnEmptyAdd.visibility = View.VISIBLE
                                btnEmptyLibrary.visibility = View.VISIBLE
                            } else {
                                tvEmptyTitle.text = "Không tìm thấy “$q”"
                                tvEmptyDesc.text = "Thử từ khóa khác, hoặc tạo mới luôn."
                                btnEmptyAdd.visibility = View.VISIBLE
                                btnEmptyLibrary.visibility = View.GONE
                            }
                        }
                    }
                }
                launch {
                    vm.loading.collect { loading ->
                        progress.visibility = if (loading) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    vm.error.collect { msg ->
                        if (msg.isNotEmpty()) {
                            Snackbar.make(view, msg, Snackbar.LENGTH_LONG).show()
                            vm.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun applyLayoutManager(rv: RecyclerView, btnToggle: ImageButton) {
        adapter.setGridMode(isGrid)
        rv.layoutManager = if (isGrid) {
            GridLayoutManager(requireContext(), 2)
        } else {
            LinearLayoutManager(requireContext())
        }
        btnToggle.setImageResource(if (isGrid) R.drawable.ic_list else R.drawable.ic_grid)
    }

    private fun confirmDelete(habit: Habit, rootView: View) {
        AlertDialog.Builder(requireContext())
            .setTitle("Xóa thói quen?")
            .setMessage("“${habit.name}” và toàn bộ lịch sử hoàn thành của nó sẽ bị xóa. Không thể hoàn tác.")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa") { _, _ ->
                vm.deleteHabit(habit.id) { err ->
                    val msg = if (err == null) "Đã xóa “${habit.name}”" else "Không xóa được: $err"
                    Snackbar.make(rootView, msg, Snackbar.LENGTH_LONG).show()
                }
            }
            .show()
    }
}
