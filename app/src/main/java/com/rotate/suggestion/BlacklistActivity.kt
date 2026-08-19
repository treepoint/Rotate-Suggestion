package com.rotate.suggestion

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.text.Editable
import android.text.TextWatcher
import android.content.Context
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class BlacklistActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var searchInput: EditText
    private lateinit var adapter: AppAdapter

    private val allApps = mutableListOf<AppEntry>()
    private val selected = mutableSetOf<String>()
    private val originalSelected = mutableSetOf<String>()
    private var displayList = mutableListOf<AppEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        applyThemeFromPrefs()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_blacklist)

        findViewById<TextView>(R.id.tvBlacklistTitle).text = getString(R.string.blacklist_title)
        findViewById<TextView>(R.id.tvBlacklistHint).text = getString(R.string.blacklist_hint)

        recyclerView = findViewById(R.id.recyclerViewApps)
        searchInput = findViewById(R.id.etSearch)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = AppAdapter()
        recyclerView.adapter = adapter

        selected.clear()
        selected.addAll(BlacklistManager.getBlacklist(this))
        originalSelected.clear()
        originalSelected.addAll(selected)

        loadInstalledApps()
        displayList = allApps.toMutableList()
        adapter.submitList(displayList)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim()?.lowercase(Locale.getDefault()) ?: ""
                if (query.isNotEmpty()) {
                    displayList = allApps.filter {
                        it.label.lowercase(Locale.getDefault()).contains(query) ||
                                it.packageName.lowercase(Locale.getDefault()).contains(query)
                    }.toMutableList()
                } else {
                    displayList = allApps.toMutableList()
                }
                adapter.submitList(displayList)
            }
        })

        findViewById<TextView>(R.id.btnDone).setOnClickListener {
            val current = BlacklistManager.getBlacklist(this).toMutableSet()
            current.clear()
            current.addAll(selected)
            getSharedPreferences("settings", MODE_PRIVATE).edit().putStringSet("blacklist_packages", current).apply()
            finish()
        }

        findViewById<TextView>(R.id.btnCancel).setOnClickListener {
            selected.clear()
            selected.addAll(originalSelected)
            adapter.notifyDataSetChanged()
            finish()
        }
    }

    private fun applyThemeFromPrefs() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val themeVal = prefs.getInt(MainActivity.PREF_THEME, -1)
        when (themeVal) {
            0 -> setTheme(R.style.Theme_RotateSuggestion_Light)
            1 -> setTheme(R.style.Theme_RotateSuggestion_Dark)
            else -> setTheme(R.style.Theme_RotateSuggestion_System)
        }
    }
  private fun loadInstalledApps() {
        val pm = packageManager

        val appInfos = pm.getInstalledApplications(0)

        allApps.clear()

        for (appInfo in appInfos) {
            val packageName = appInfo.packageName
            if (packageName == "com.rotate.suggestion") continue
            try {
                val label = appInfo.loadLabel(pm).toString()
                val icon = appInfo.loadIcon(pm)
                if (label.isEmpty()) continue

                val flags = appInfo.flags
                if (flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0) {
                    val hasLaunchIntent = pm.getLaunchIntentForPackage(packageName) != null
                    if (!hasLaunchIntent) continue
                }
                allApps.add(AppEntry(packageName, label, icon))
            } catch (e: Exception) {
                // skip
            }
        }

        allApps.sortBy { it.label.lowercase(Locale.getDefault()) }
    }

    data class AppEntry(
        val packageName: String,
        val label: String,
        val icon: android.graphics.drawable.Drawable
    )

    inner class AppAdapter : ListAdapter<AppEntry, AppAdapter.ViewHolder>(object : DiffUtil.ItemCallback<AppEntry>() {
        override fun areItemsTheSame(oldItem: AppEntry, newItem: AppEntry) =
            oldItem.packageName == newItem.packageName

        override fun areContentsTheSame(oldItem: AppEntry, newItem: AppEntry) =
            oldItem == newItem
    }) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_blacklist_app, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val entry = getItem(position)
            holder.bind(entry)
        }

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivIcon: ImageView = itemView.findViewById(R.id.ivAppIcon)
            private val tvName: TextView = itemView.findViewById(R.id.tvAppName)
            private val tvPackage: TextView = itemView.findViewById(R.id.tvAppPackage)
            private val cbSelected: CheckBox = itemView.findViewById(R.id.cbSelected)

            fun bind(entry: AppEntry) {
                ivIcon.setImageDrawable(entry.icon)
                tvName.text = entry.label
                tvPackage.text = entry.packageName
                cbSelected.isChecked = selected.contains(entry.packageName)

                itemView.setOnClickListener {
                    val packageName = entry.packageName
                    if (selected.contains(packageName)) {
                        selected.remove(packageName)
                    } else {
                        selected.add(packageName)
                    }
                    cbSelected.isChecked = selected.contains(packageName)
                }
            }
        }
    }
}
