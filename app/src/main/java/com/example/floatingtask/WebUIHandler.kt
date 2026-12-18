package com.example.floatingtask

import android.app.Activity
import android.view.LayoutInflater
import android.widget.EditText
import androidx.appcompat.app.AlertDialog

class WebUIHandler(
    private val activity: Activity,
    private val listener: UIActionListener
) {

    interface UIActionListener {
        fun onShowKeyboard()
        fun onOpenHistory()
        fun onDurationSelected(h: String, m: String, s: String)
        fun onDurationPickerDismissed()
        fun onPeriodSelected(y: String, m: String, w: String, d: String)
        fun onPeriodPickerDismissed()
        fun onManualResetSelected(y: String, m: String, w: String, d: String, h: String, min: String, s: String)
        fun onManualResetPickerDismissed()
        fun onMelodySettingsSelected(melody: String, melodyMode: String, melodyCount: String, audioAttribute: String)
        fun onMelodySettingsPickerDismissed()
        fun onTestMelodyClicked(melody: String, melodyMode: String, melodyCount: String, audioAttribute: String)
        fun onNativeConfirmResult(callbackId: String, result: Boolean)
    }

    fun showKeyboard() {
        listener.onShowKeyboard()
    }

    fun openHistory() {
        listener.onOpenHistory()
    }

    fun showDurationPicker(h: String, m: String, s: String) {
        activity.runOnUiThread {
            val inflater = LayoutInflater.from(activity)
            val view = inflater.inflate(R.layout.dialog_duration_picker, null)
            val editH = view.findViewById<EditText>(R.id.editHours)
            val editM = view.findViewById<EditText>(R.id.editMinutes)
            val editS = view.findViewById<EditText>(R.id.editSeconds)

            editH.setText(if (h == "0") "" else h)
            editM.setText(if (m == "0") "" else m)
            editS.setText(if (s == "0") "" else s)

            AlertDialog.Builder(activity)
                .setTitle(R.string.timer_duration_title)
                .setView(view)
                .setPositiveButton(R.string.btn_done) { _, _ ->
                    listener.onDurationSelected(
                        editH.text.toString().ifEmpty { "0" },
                        editM.text.toString().ifEmpty { "0" },
                        editS.text.toString().ifEmpty { "0" }
                    )
                }
                .setNegativeButton(R.string.cancel, null)
                .setOnDismissListener {
                    listener.onDurationPickerDismissed()
                }
                .show()
        }
    }

    fun showPeriodPicker(y: String, m: String, w: String, d: String) {
        activity.runOnUiThread {
            val inflater = LayoutInflater.from(activity)
            val view = inflater.inflate(R.layout.dialog_period_picker, null)
            val editY = view.findViewById<EditText>(R.id.editYears)
            val editM = view.findViewById<EditText>(R.id.editMonths)
            val editW = view.findViewById<EditText>(R.id.editWeeks)
            val editD = view.findViewById<EditText>(R.id.editDays)

            editY.setText(if (y == "0") "" else y)
            editM.setText(if (m == "0") "" else m)
            editW.setText(if (w == "0") "" else w)
            editD.setText(if (d == "0") "" else d)

            AlertDialog.Builder(activity)
                .setTitle(R.string.timer_period_title)
                .setView(view)
                .setPositiveButton(R.string.btn_done) { _, _ ->
                    listener.onPeriodSelected(
                        editY.text.toString().ifEmpty { "0" },
                        editM.text.toString().ifEmpty { "0" },
                        editW.text.toString().ifEmpty { "0" },
                        editD.text.toString().ifEmpty { "0" }
                    )
                }
                .setNegativeButton(R.string.cancel, null)
                .setOnDismissListener {
                    listener.onPeriodPickerDismissed()
                }
                .show()
        }
    }

    fun showManualResetPicker(y: String, m: String, w: String, d: String, h: String, min: String, s: String) {
        activity.runOnUiThread {
            val inflater = LayoutInflater.from(activity)
            val view = inflater.inflate(R.layout.dialog_manual_reset_picker, null)
            val editY = view.findViewById<EditText>(R.id.editYears)
            val editM = view.findViewById<EditText>(R.id.editMonths)
            val editW = view.findViewById<EditText>(R.id.editWeeks)
            val editD = view.findViewById<EditText>(R.id.editDays)
            val editH = view.findViewById<EditText>(R.id.editHours)
            val editMin = view.findViewById<EditText>(R.id.editMinutes)
            val editS = view.findViewById<EditText>(R.id.editSeconds)

            editY.setText(if (y == "0") "" else y)
            editM.setText(if (m == "0") "" else m)
            editW.setText(if (w == "0") "" else w)
            editD.setText(if (d == "0") "" else d)
            editH.setText(if (h == "0") "" else h)
            editMin.setText(if (min == "0") "" else min)
            editS.setText(if (s == "0") "" else s)

            AlertDialog.Builder(activity)
                .setTitle(R.string.timer_manual_reset_title)
                .setView(view)
                .setPositiveButton(R.string.btn_done) { _, _ ->
                    listener.onManualResetSelected(
                        editY.text.toString().ifEmpty { "0" },
                        editM.text.toString().ifEmpty { "0" },
                        editW.text.toString().ifEmpty { "0" },
                        editD.text.toString().ifEmpty { "0" },
                        editH.text.toString().ifEmpty { "0" },
                        editMin.text.toString().ifEmpty { "0" },
                        editS.text.toString().ifEmpty { "0" }
                    )
                }
                .setNegativeButton(R.string.cancel, null)
                .setOnDismissListener {
                    listener.onManualResetPickerDismissed()
                }
                .show()
        }
    }

    fun showMelodySettingsDialog(melody: String, melodyMode: String, melodyCount: String, audioAttribute: String) {
        activity.runOnUiThread {
            val inflater = LayoutInflater.from(activity)
            val view = inflater.inflate(R.layout.dialog_melody_settings, null)
            val spinnerMelody = view.findViewById<android.widget.Spinner>(R.id.spinnerMelody)
            val spinnerMelodyMode = view.findViewById<android.widget.Spinner>(R.id.spinnerMelodyMode)
            val editMelodyCount = view.findViewById<EditText>(R.id.editMelodyCount)
            val spinnerAudioAttribute = view.findViewById<android.widget.Spinner>(R.id.spinnerAudioAttribute)

            val melodyValues = arrayOf("default", "alarm", "chime", "none")
            val melodyLabels = arrayOf("デフォルト", "アラーム音", "チャイム", "なし")
            val melodyAdapter = android.widget.ArrayAdapter(activity, android.R.layout.simple_spinner_item, melodyLabels)
            melodyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerMelody.adapter = melodyAdapter
            val mIdx = melodyValues.indexOf(melody)
            if (mIdx >= 0) spinnerMelody.setSelection(mIdx)

            val modeValues = arrayOf("count", "time")
            val modeLabels = arrayOf("回数", "時間")
            val modeAdapter = android.widget.ArrayAdapter(activity, android.R.layout.simple_spinner_item, modeLabels)
            modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerMelodyMode.adapter = modeAdapter
            val mdIdx = modeValues.indexOf(melodyMode)
            if (mdIdx >= 0) spinnerMelodyMode.setSelection(mdIdx)

            editMelodyCount.setText(if (melodyCount.isEmpty()) "1" else melodyCount)

            val attrValues = arrayOf("default", "alarm", "notification", "media")
            val attrLabels = arrayOf("デフォルト (設定に従う)", "アラーム", "通知", "メディア")
            val attrAdapter = android.widget.ArrayAdapter(activity, android.R.layout.simple_spinner_item, attrLabels)
            attrAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerAudioAttribute.adapter = attrAdapter
            val aIdx = attrValues.indexOf(audioAttribute)
            if (aIdx >= 0) spinnerAudioAttribute.setSelection(aIdx)

            val btnTestMelody = view.findViewById<android.widget.Button>(R.id.btnTestMelody)
            btnTestMelody.setOnClickListener {
                val selMelody = melodyValues[spinnerMelody.selectedItemPosition]
                val selMode = modeValues[spinnerMelodyMode.selectedItemPosition]
                val count = editMelodyCount.text.toString().ifEmpty { "1" }
                val selAttr = attrValues[spinnerAudioAttribute.selectedItemPosition]
                listener.onTestMelodyClicked(selMelody, selMode, count, selAttr)
            }

            AlertDialog.Builder(activity)
                .setTitle("メロディを設定")
                .setView(view)
                .setPositiveButton(R.string.btn_done) { _, _ ->
                    val selMelody = melodyValues[spinnerMelody.selectedItemPosition]
                    val selMode = modeValues[spinnerMelodyMode.selectedItemPosition]
                    val count = editMelodyCount.text.toString().ifEmpty { "1" }
                    val selAttr = attrValues[spinnerAudioAttribute.selectedItemPosition]
                    listener.onMelodySettingsSelected(selMelody, selMode, count, selAttr)
                }
                .setNegativeButton(R.string.cancel, null)
                .setOnDismissListener {
                    listener.onMelodySettingsPickerDismissed()
                }
                .show()
        }
    }

    fun showConfirmDialog(title: String, message: String, callbackId: String) {
        activity.runOnUiThread {
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    listener.onNativeConfirmResult(callbackId, true)
                }
                .setNegativeButton(android.R.string.cancel) { _, _ ->
                    listener.onNativeConfirmResult(callbackId, false)
                }
                .setOnCancelListener {
                    listener.onNativeConfirmResult(callbackId, false)
                }
                .show()
        }
    }
}
