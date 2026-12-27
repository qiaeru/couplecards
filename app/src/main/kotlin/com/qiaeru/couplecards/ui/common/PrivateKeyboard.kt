package com.qiaeru.couplecards.ui.common

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest

// One instance: a new one would restart the keyboard session.
private val NoLearning = PlatformTextInputInterceptor { request, nextHandler ->
  nextHandler.startInputMethod(
    object : PlatformTextInputMethodRequest {
      override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
        val connection = request.createInputConnection(outAttributes)
        outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        return connection
      }
    }
  )
}

/** Asks the keyboard not to learn, or sync, what is typed in the fields of [content]. */
@Composable
internal fun PrivateKeyboard(content: @Composable () -> Unit) = InterceptPlatformTextInput(NoLearning, content)
