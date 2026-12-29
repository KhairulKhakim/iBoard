package com.iboard.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeActivationStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean
)

object ImeStatusHelper {

    private const val IME_SERVICE_CLASS = "com.iboard.keyboard.IBoardInputMethodService"

    fun checkStatus(context: Context): ImeActivationStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val targetComponent = ComponentName(context.packageName, IME_SERVICE_CLASS)

        val enabledList = imm.enabledInputMethodList
        val isEnabled = enabledList.any { info ->
            info.packageName == context.packageName ||
                info.component == targetComponent
        }

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        val isSelected = defaultIme != null && (
            defaultIme == targetComponent.flattenToShortString() ||
                defaultIme == targetComponent.flattenToString() ||
                defaultIme.startsWith("${context.packageName}/")
            )

        return ImeActivationStatus(isEnabled = isEnabled, isSelected = isSelected)
    }

    fun openSystemImeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }
}
