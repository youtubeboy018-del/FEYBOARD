package com.example.ime

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeStatus(
    val isEnabled: Boolean,
    val isDefault: Boolean
)

object ImeStatusHelper {

    fun checkStatus(context: Context): ImeStatus {
        return try {
            val imm = context.getSystemService(InputMethodManager::class.java)
            val enabledList = imm?.enabledInputMethodList.orEmpty()
            val pkg = context.packageName
            val isEnabled = enabledList.any { it.packageName == pkg }
            val defaultId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
            val isDefault = defaultId.startsWith("$pkg/")
            ImeStatus(isEnabled = isEnabled, isDefault = isDefault)
        } catch (_: Throwable) {
            ImeStatus(isEnabled = false, isDefault = false)
        }
    }

    fun openInputMethodSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun showKeyboardPicker(context: Context) {
        try {
            val imm = context.getSystemService(InputMethodManager::class.java)
            imm?.showInputMethodPicker()
        } catch (_: Throwable) {
        }
    }
}
