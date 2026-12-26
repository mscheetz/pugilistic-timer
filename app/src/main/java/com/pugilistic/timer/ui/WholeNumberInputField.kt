package com.pugilistic.timer.ui

import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.isEditable
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Whole-number input backed by a plain Android EditText. Keeping the cursor
 * animation out of Compose also keeps dialogs from blocking Compose tests on
 * the never-ending cursor-blink frame loop.
 */
@Composable
internal fun WholeNumberInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var editText by remember { mutableStateOf<EditText?>(null) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.8f)),
    ) {
        AndroidView(
            factory = { context ->
                EditText(context).apply {
                    background = null
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_NUMBER
                    setPadding(0, 0, 0, 0)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    setTextColor(colors.onSurface.toArgb())
                    setHintTextColor(colors.onSurfaceVariant.toArgb())
                    hint = placeholder
                    addTextChangedListener(
                        object : TextWatcher {
                            override fun beforeTextChanged(
                                s: CharSequence?,
                                start: Int,
                                count: Int,
                                after: Int,
                            ) = Unit

                            override fun onTextChanged(
                                s: CharSequence?,
                                start: Int,
                                before: Int,
                                count: Int,
                            ) = Unit

                            override fun afterTextChanged(s: Editable?) {
                                val digits = s?.toString().orEmpty().filter(Char::isDigit)
                                if (digits != value) onValueChange(digits)
                            }
                        },
                    )
                    editText = this
                }
            },
            update = { view ->
                val digits = value.filter(Char::isDigit)
                if (view.text.toString() != digits) {
                    view.setText(digits)
                    view.setSelection(digits.length)
                }
                view.setTextColor(colors.onSurface.toArgb())
                view.setHintTextColor(colors.onSurfaceVariant.toArgb())
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .semantics {
                    contentDescription = description
                    editableText = AnnotatedString(value)
                    isEditable = true
                    setText { newText ->
                        val digits = newText.text.filter(Char::isDigit)
                        onValueChange(digits)
                        editText?.let {
                            it.setText(digits)
                            it.setSelection(digits.length)
                        }
                        true
                    }
                    insertTextAtCursor { newText ->
                        val digits = (value + newText.text).filter(Char::isDigit)
                        onValueChange(digits)
                        editText?.let {
                            it.setText(digits)
                            it.setSelection(digits.length)
                        }
                        true
                    }
                    requestFocus { editText?.requestFocus() ?: false }
                    focused = editText?.isFocused == true
                },
        )
    }
}
