package com.exteragram.messenger

import android.content.Context
import android.content.SharedPreferences
import com.exteragram.messenger.export.ExportSettings
import org.telegram.messenger.ApplicationLoader

private val exportPrefs: SharedPreferences
    get() = ApplicationLoader.applicationContext.getSharedPreferences("exteraconfig", Context.MODE_PRIVATE)

var exportTypes: Int
    get() = exportPrefs.getInt("exportTypes", ExportSettings.DefaultTypes)
    set(value) = exportPrefs.edit().putInt("exportTypes", value).apply()

var exportFullChats: Int
    get() = exportPrefs.getInt("exportFullChats", ExportSettings.DefaultFullChats)
    set(value) = exportPrefs.edit().putInt("exportFullChats", value).apply()

var exportMediaTypes: Int
    get() = exportPrefs.getInt("exportMediaTypes", ExportSettings.MediaSettings.Photo)
    set(value) = exportPrefs.edit().putInt("exportMediaTypes", value).apply()

var exportSizeLimit: Long
    get() = exportPrefs.getLong("exportSizeLimit", 8L * 1024 * 1024)
    set(value) = exportPrefs.edit().putLong("exportSizeLimit", value).apply()

var exportFormat: ExportSettings.Format
    get() {
        val v = exportPrefs.getInt("exportFormat", ExportSettings.Format.Html.getPrefId())
        return ExportSettings.Format.values().firstOrNull { it.getPrefId() == v } ?: ExportSettings.Format.Html
    }
    set(value) = exportPrefs.edit().putInt("exportFormat", value.getPrefId()).apply()

var exportFolder: String
    get() = exportPrefs.getString("exportFolder", "") ?: ""
    set(value) = exportPrefs.edit().putString("exportFolder", value).apply()
