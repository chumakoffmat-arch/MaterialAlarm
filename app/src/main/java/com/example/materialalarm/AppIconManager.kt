package com.example.materialalarm

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast

object AppIconManager {
    private val ALIASES = mapOf(
        "default" to "IconDefault",
        "minimal" to "IconMinimal",
        "neon" to "IconNeon",
        "dark" to "IconDark",
        "ocean" to "IconOcean",
        "sunset" to "IconSunset"
    )

    fun applyIcon(context: Context, selectedId: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        ALIASES.forEach { (id, aliasName) ->
            val component = ComponentName(pkg, "$pkg.$aliasName")
            val newState = if (id == selectedId) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    component,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        Toast.makeText(
            context,
            "Иконка изменена (может потребоваться пара секунд для обновления рабочего стола)",
            Toast.LENGTH_LONG
        ).show()
    }
}
