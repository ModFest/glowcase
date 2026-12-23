package dev.hephaestus.glowcase.client.undo.action;

import dev.hephaestus.glowcase.client.gui.widget.ingame.text.FormattableMultilineTextField;

/**
 * The main abstract interface for all text undo actions to implement.<br><br>
 * Any individual action must be able to undo and redo itself, but can assume all preformed actions (including beyond said individual action) are undone and redone in the same order they initially happened.
 *
 * @see InsertTextUndoAction
 * @see GroupInsertTextUndoAction
 * @see dev.hephaestus.glowcase.client.undo.TextUndoHistory
 * @author Superkat32
 */
public interface TextUndoAction {
	void undo(FormattableMultilineTextField textField);
	void redo(FormattableMultilineTextField textField);
}
