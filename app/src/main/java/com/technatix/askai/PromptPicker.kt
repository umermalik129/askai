package com.technatix.askai

import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Lets the user pick one of the saved prompts by its label. With zero or one prompt there is
 * nothing to choose, so [onPick] is called straight away, unless [onSave] adds
 * "Save to Lead Tracker" as the last choice (only when Lead Tracker is installed).
 */
fun AppCompatActivity.pickPrompt(
    prompts: List<Prompt>,
    onCancel: () -> Unit,
    onSave: (() -> Unit)? = null,
    onPick: (Prompt?) -> Unit
) {
    if (onSave == null && prompts.size <= 1) {
        onPick(prompts.firstOrNull())
        return
    }
    val labels = (if (prompts.isEmpty()) listOf("Ask without a prompt") else prompts.map { it.label }) +
        listOfNotNull(onSave?.let { LeadTracker.LABEL })
    MaterialAlertDialogBuilder(this)
        .setTitle("Choose a prompt")
        .setItems(labels.toTypedArray()) { _, i ->
            when {
                onSave != null && i == labels.lastIndex -> onSave()
                prompts.isEmpty() -> onPick(null)
                else -> onPick(prompts[i])
            }
        }
        .setNegativeButton("Cancel") { _, _ -> onCancel() }
        .setOnCancelListener { onCancel() }
        .show()
}
