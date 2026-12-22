package dev.hephaestus.glowcase.client.undo.action;

import dev.hephaestus.glowcase.client.gui.widget.ingame.text.FormattableMultilineTextField;

/**
 * Main {@link TextUndoAction} for setting the *entire* text value.
 *
 * @param newValue The new text value that's being used
 * @param oldValue The previous text value to undo to
 * @author Superkat32
 */
public record SetValueUndoAction(String newValue, String oldValue) implements TextUndoAction {
	@Override
	public void undo(FormattableMultilineTextField textField) {
		textField.setTrackingInputs(false);
		textField.setValue(this.oldValue);
		textField.setTrackingInputs(true);
	}

	@Override
	public void redo(FormattableMultilineTextField textField) {
		textField.setTrackingInputs(false);
		textField.setValue(this.newValue);
		textField.setTrackingInputs(true);
	}
}
