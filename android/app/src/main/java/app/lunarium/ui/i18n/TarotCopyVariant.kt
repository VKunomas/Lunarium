package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyTags

internal data class TarotCopyVariant(
    val id: String,
    val tags: CopyTags,
    val text: String,
) {
    constructor(id: String, formKey: String, text: String) : this(
        id = id,
        tags = CopyTags(form = CopySpeechForm.fromLegacyKey(formKey)),
        text = text,
    )

    val form: CopySpeechForm get() = tags.form

    /** Transitional legacy key so existing callers keep compiling during Stage 2.7 migration. */
    val formKey: String
        get() = when (tags.form) {
            CopySpeechForm.MICRO_ACTION -> "CONCRETE_STEP"
            else -> tags.form.name
        }
}
