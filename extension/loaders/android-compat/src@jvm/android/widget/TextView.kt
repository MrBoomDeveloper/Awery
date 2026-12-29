package android.widget

import android.content.Context
import android.text.TextWatcher
import android.view.View
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class TextView(context: Context) : View(context) {
	private var text: CharSequence? = null
	private var hint: CharSequence? = null
	private var error: CharSequence? = null
	private var inputType: Int = 0
	private val textWatchers = mutableListOf<TextWatcher>()

	@PlatformSdk
	open fun setText(text: CharSequence?) {
		this.text = text
	}

	@PlatformSdk
	open fun getText(): CharSequence? = text

	@PlatformSdk
	open fun setHint(hint: CharSequence?) {
		this.hint = hint
	}

	@PlatformSdk
	open fun getHint(): CharSequence? = hint

	@PlatformSdk
	open fun setError(error: CharSequence?) {
		this.error = error
	}

	@PlatformSdk
	open fun getError(): CharSequence? = error

	@PlatformSdk
	open fun setHorizontallyScrolling(singleLine: Boolean) {}

	@PlatformSdk
	open fun setInputType(type: Int) {
		this.inputType = type
	}

	@PlatformSdk
	open fun getInputType(): Int = inputType

	@PlatformSdk
	open fun addTextChangedListener(watcher: TextWatcher?) {
		if(watcher != null) textWatchers += watcher
	}

	@PlatformSdk
	open fun removeTextChangedListener(watcher: TextWatcher?) {
		textWatchers -= watcher ?: return
	}
}
