package dev.hephaestus.glowcase.client.undo.action;

import dev.hephaestus.glowcase.client.gui.widget.ingame.text.FormattableMultilineTextField;

import java.util.List;

/**
 * Main {@link TextUndoAction} for multiple {@link InsertTextUndoAction} grouped together. This ensures they are undone and redone in the exact order needed.
 *
 * @param actions The list of insert text actions to group
 * @author Superkat32
 */
public record GroupInsertTextUndoAction(List<InsertTextUndoAction> actions) implements TextUndoAction {
	@Override
	public void undo(FormattableMultilineTextField textField) {
		for (InsertTextUndoAction action : this.actions.reversed()) {
			action.undo(textField);
		}
	}

	@Override
	public void redo(FormattableMultilineTextField textField) {
		for (InsertTextUndoAction action : this.actions) {
			action.redo(textField);
		}
	}
}
