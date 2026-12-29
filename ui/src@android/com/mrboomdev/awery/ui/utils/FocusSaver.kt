package com.mrboomdev.awery.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * A simple way of restoring focus after changing navigation destination.
 */
@Composable
fun Modifier.saveFocus(): Modifier {
	var requestFocus by rememberSaveable { mutableStateOf(false) }
	var isFocused by remember { mutableStateOf(false) }
	val focusRequester = remember { FocusRequester() }

	LaunchedEffect(Unit) {
		if(requestFocus) {
			focusRequester.requestFocus()
			requestFocus = false
		}
	}

	DisposableEffect(Unit) {
		onDispose {
			if(isFocused) {
				requestFocus = true
			}
		}
	}

	return focusRequester(focusRequester)
		.onFocusChanged { state ->
			isFocused = state.isFocused
		}
}
