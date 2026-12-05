package com.win11.launcher

import android.graphics.drawable.Drawable

data class AppItem(
    val label: String,
    val pkg: String,
    val activity: String,
    val icon: Drawable
)
