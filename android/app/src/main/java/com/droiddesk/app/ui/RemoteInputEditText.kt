package com.droiddesk.app.ui

import android.content.Context
import android.text.InputType
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import androidx.appcompat.widget.AppCompatEditText

/**
 * 一个不可见的输入捕获框：输入法上屏的文字、退格、回车、方向键都被转成回调，
 * 由会话页发成 RDP 键盘事件。自身不保存文本，避免输入法组词状态干扰。
 */
class RemoteInputEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatEditText(context, attrs) {

    interface Listener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onDeleteForward()
        fun onEnter()
        fun onEscape()
        fun onTab()
        /** direction: -1 左, -2 上, -3 右, -4 下 */
        fun onArrow(direction: Int)
    }

    var listener: Listener? = null

    init {
        setSingleLine(true)
        filters = emptyArray() // 不限制长度，反正会立刻清空
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        outAttrs.imeOptions = EditorInfo.IME_ACTION_NONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        val base = super.onCreateInputConnection(outAttrs) ?: return null
        return object : InputConnectionWrapper(base, true) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                val s = text?.toString().orEmpty()
                if (s.isNotEmpty()) {
                    listener?.onCommitText(s)
                }
                // 清空自身内容（含输入法组词区）
                super.commitText("", 1)
                return true
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                var handled = false
                if (beforeLength > 0) {
                    repeat(beforeLength.coerceAtMost(32)) { listener?.onBackspace() }
                    handled = true
                }
                if (afterLength > 0) {
                    repeat(afterLength.coerceAtMost(32)) { listener?.onDeleteForward() }
                    handled = true
                }
                if (handled) {
                    base.deleteSurroundingText(10000, 10000)
                    return true
                }
                return super.deleteSurroundingText(beforeLength, afterLength)
            }

            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
                return deleteSurroundingText(beforeLength, afterLength)
            }

            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (event.action != KeyEvent.ACTION_DOWN) return true
                if (handleHardwareKey(event)) return true
                val uc = event.unicodeChar
                if (uc != 0) {
                    listener?.onCommitText(String(Character.toChars(uc)))
                    return true
                }
                return super.sendKeyEvent(event)
            }

            override fun performEditorAction(actionId: Int): Boolean {
                listener?.onEnter()
                return true
            }
        }
    }

    /** 处理输入法或硬件键盘直接送来的按键事件。 */
    fun handleHardwareKey(event: KeyEvent): Boolean {
        val l = listener ?: return false
        when (event.keyCode) {
            KeyEvent.KEYCODE_DEL -> { l.onBackspace(); return true }
            KeyEvent.KEYCODE_FORWARD_DEL -> { l.onDeleteForward(); return true }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> { l.onEnter(); return true }
            KeyEvent.KEYCODE_ESCAPE -> { l.onEscape(); return true }
            KeyEvent.KEYCODE_TAB -> { l.onTab(); return true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { l.onArrow(-1); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { l.onArrow(-2); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { l.onArrow(-3); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { l.onArrow(-4); return true }
            else -> {
                val uc = event.unicodeChar
                if (event.hasNoModifiers() && uc != 0 && !Character.isISOControl(uc)) {
                    l.onCommitText(String(Character.toChars(uc)))
                    return true
                }
            }
        }
        return false
    }
}