package dev.hephaestus.glowcase.client.undo.action;

import dev.hephaestus.glowcase.client.gui.widget.ingame.text.FormattableMultilineTextField;

/**
 * Main {@link TextUndoAction} for inserting text, normally a single character but includes various other situations.<br><br>
 * One such situation is actually deleting text, as deleting text is simply inserting an empty string with a selection.<br>
 * So, backspacing one character simply selects the previous character and inserts an empty string.
 *
 * @param input The String input being added (usually only a single character, but pasting can make it multiple)
 * @param selected The selected String as this input happened
 * @param cursor The cursor position as this input happened (usually greater than the select cursor, but not always)
 * @param selectCursor The select cursor's position as this input happened (usually less than the normal cursor, but not always)
 * @author Superkat32
 */
public record InsertTextUndoAction(String input, String selected, int cursor, int selectCursor) implements TextUndoAction {
	@Override
	public void undo(FormattableMultilineTextField textField) {
		int targetPos = Math.min(this.cursor, this.selectCursor);
		textField.deleteTextAt(this.input.length(), targetPos);
		if (!this.selected.isEmpty()) textField.insertTextAt(this.selected, targetPos);
	}

	@Override
	public void redo(FormattableMultilineTextField textField) {
		int targetPos = Math.min(this.cursor, this.selectCursor);
		if (!this.selected.isEmpty()) textField.deleteTextAt(this.selected.length(), targetPos);
		textField.insertTextAt(this.input, targetPos);
	}
}
