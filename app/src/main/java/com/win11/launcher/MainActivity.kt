package com.example.win2laucher // GANTI sesuai package kamu

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class AppItem(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val startPanel = findViewById<View>(R.id.startPanel)
        val btnStart = findViewById<ImageView>(R.id.btnStart)
        val rv = findViewById<RecyclerView>(R.id.rvPinned)

        // Muat daftar aplikasi terpasang
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .map {
                AppItem(
                    it.loadLabel(packageManager).toString(),
                    it.activityInfo.packageName,
                    it.loadIcon(packageManager)
                )
            }
            .filter { it.pkg != packageName }
            .sortedBy { it.label.lowercase() }

        rv.layoutManager = GridLayoutManager(this, 4)
        rv.adapter = AppAdapter(apps) { app ->
            packageManager.getLaunchIntentForPackage(app.pkg)?.let { startActivity(it) }
            startPanel.visibility = View.GONE
        }

        // Tombol Start: buka/tutup panel
        btnStart.setOnClickListener {
            startPanel.visibility =
                if (startPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        // Tap wallpaper: tutup panel
        findViewById<View>(R.id.root).setOnClickListener {
            startPanel.visibility = View.GONE
        }
    }

    override fun onBackPressed() {
        // Launcher tidak keluar saat Back
        findViewById<View>(R.id.startPanel).visibility = View.GONE
    }
}

class AppAdapter(
    private val items: List<AppItem>,
    private val onClick: (AppItem) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.appIcon)
        val name: TextView = v.findViewById(R.id.appName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        holder.icon.setImageDrawable(app.icon)
        holder.name.text = app.label
        holder.itemView.setOnClickListener { onClick(app) }
    }

    override fun getItemCount() = items.size
}
