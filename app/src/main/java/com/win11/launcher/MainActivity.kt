package com.win11.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var root: FrameLayout
    private lateinit var taskbar: LinearLayout
    private lateinit var startMenu: LinearLayout
    private lateinit var searchBox: EditText
    private lateinit var listTitle: TextView
    private lateinit var btnAll: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var pinnedBar: LinearLayout
    private lateinit var adapter: AppAdapter

    private var allApps: List<AppItem> = emptyList()
    private var showAll = false
    private var menuOpen = false
    private var lastGrid: Boolean? = null
    private var sysBottom = 0
    private var imeBottom = 0

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            closeStartMenu()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        onBackPressedDispatcher.addCallback(this, backCallback)

        prefs = getSharedPreferences("launcher", Context.MODE_PRIVATE)
        root = findViewById(R.id.root)
        taskbar = findViewById(R.id.taskbar)
        startMenu = findViewById(R.id.startMenu)
        searchBox = findViewById(R.id.searchBox)
        listTitle = findViewById(R.id.listTitle)
        btnAll = findViewById(R.id.btnAll)
        recycler = findViewById(R.id.recycler)
        pinnedBar = findViewById(R.id.pinnedBar)

        adapter = AppAdapter(
            onClick = { launch(it) },
            onLong = { item, v -> showAppMenu(item, v) }
        )
        recycler.adapter = adapter

        startMenu.isClickable = true
        taskbar.isClickable = true

        findViewById<ImageButton>(R.id.btnStart).setOnClickListener {
            if (menuOpen) closeStartMenu() else openStartMenu(false)
        }
        findViewById<ImageButton>(R.id.btnSearch).setOnClickListener { openStartMenu(true) }
        btnAll.setOnClickListener {
            showAll = !showAll
            refresh()
        }
        findViewById<TextView>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            closeStartMenu()
        }

        root.setOnClickListener { closeStartMenu() }
        root.setOnLongClickListener {
            startActivity(
                Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Ganti wallpaper")
            )
            true
        }

        searchBox.doAfterTextChanged { refresh() }
        searchBox.setOnEditorActionListener { _, _, _ ->
            adapter.items.firstOrNull()?.let { launch(it) }
            true
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            sysBottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            taskbar.setPadding(0, 0, 0, sysBottom)
            updateMenuLayout()
            insets
        }
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        refresh()
        refreshTaskbar()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) closeStartMenu()
    }

    // ---------- Data ----------

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                AppItem(
                    it.loadLabel(pm).toString(),
                    it.activityInfo.packageName,
                    it.activityInfo.name,
                    it.loadIcon(pm)
                )
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    private fun pinnedPkgs(): MutableList<String> {
        val s = prefs.getString("pinned", null)
        if (s == null) {
            val d = allApps.take(8).map { it.pkg }
            if (d.isNotEmpty()) savePinned(d)
            return d.toMutableList()
        }
        return s.split(",").filter { it.isNotEmpty() }.toMutableList()
    }

    private fun savePinned(list: List<String>) {
        prefs.edit().putString("pinned", list.joinToString(",")).apply()
    }

    private fun pinnedApps(): List<AppItem> {
        val map = allApps.associateBy { it.pkg }
        return pinnedPkgs().mapNotNull { map[it] }
    }

    // ---------- UI ----------

    private fun refresh() {
        val q = searchBox.text.toString().trim().lowercase()
        val searching = q.isNotEmpty()
        val gridMode = !showAll && !searching
        val items = when {
            searching -> allApps.filter { it.label.lowercase().contains(q) }
            showAll -> allApps
            else -> pinnedApps()
        }
        if (lastGrid != gridMode) {
            recycler.layoutManager =
                if (gridMode) GridLayoutManager(this, 4) else LinearLayoutManager(this)
            lastGrid = gridMode
        }
        adapter.submit(items, gridMode)
        listTitle.text = when {
            searching -> "Hasil pencarian"
            showAll -> "All apps"
            else -> "Pinned"
        }
        btnAll.text = if (showAll) "‹ Back" else "All apps ›"
        btnAll.visibility = if (searching) View.GONE else View.VISIBLE
    }

    private fun refreshTaskbar() {
        pinnedBar.removeAllViews()
        pinnedApps().take(4).forEach { app ->
            val iv = ImageView(this).apply {
                setImageDrawable(app.icon)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setBackgroundResource(R.drawable.bg_ripple)
                setOnClickListener { launch(app) }
                setOnLongClickListener { showAppMenu(app, it); true }
            }
            pinnedBar.addView(iv, LinearLayout.LayoutParams(dp(40), dp(40)))
        }
    }

    private fun updateMenuLayout() {
        val lp = startMenu.layoutParams as FrameLayout.LayoutParams
        lp.height = minOf(dp(480), (resources.displayMetrics.heightPixels * 0.62).toInt())
        lp.bottomMargin =
            if (imeBottom > 0) imeBottom + dp(8) else dp(56) + sysBottom + dp(8)
        startMenu.layoutParams = lp
    }

    private fun openStartMenu(focusSearch: Boolean) {
        menuOpen = true
        backCallback.isEnabled = true
        startMenu.visibility = View.VISIBLE
        startMenu.alpha = 0f
        startMenu.translationY = dp(24).toFloat()
        startMenu.animate().alpha(1f).translationY(0f).setDuration(160).start()
        if (focusSearch) {
            searchBox.requestFocus()
            searchBox.post {
                getSystemService(InputMethodManager::class.java)
                    .showSoftInput(searchBox, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    private fun closeStartMenu() {
        getSystemService(InputMethodManager::class.java)
            .hideSoftInputFromWindow(searchBox.windowToken, 0)
        searchBox.clearFocus()
        val wasOpen = menuOpen
        menuOpen = false
        backCallback.isEnabled = false
        searchBox.setText("")
        showAll = false
        if (wasOpen) {
            startMenu.animate().alpha(0f).translationY(dp(24).toFloat()).setDuration(140)
                .withEndAction { if (!menuOpen) startMenu.visibility = View.GONE }
                .start()
        }
        refresh()
    }

    // ---------- Actions ----------

    private fun launch(app: AppItem) {
        val i = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.pkg, app.activity))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak bisa membuka ${app.label}", Toast.LENGTH_SHORT).show()
        }
        closeStartMenu()
    }

    private fun showAppMenu(app: AppItem, anchor: View) {
        val pinned = pinnedPkgs().contains(app.pkg)
        val pm = PopupMenu(this, anchor)
        pm.menu.add(0, 1, 0, if (pinned) "Unpin from Start" else "Pin to Start")
        pm.menu.add(0, 2, 1, "App info")
        pm.menu.add(0, 3, 2, "Uninstall")
        pm.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    val list = pinnedPkgs()
                    if (pinned) list.remove(app.pkg) else list.add(app.pkg)
                    savePinned(list)
                    refresh()
                    refreshTaskbar()
                }
                2 -> startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}"))
                )
                3 -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
            }
            true
        }
        pm.show()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
