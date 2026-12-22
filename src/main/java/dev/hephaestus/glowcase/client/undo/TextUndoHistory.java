package dev.hephaestus.glowcase.client.undo;

import dev.hephaestus.glowcase.client.gui.widget.ingame.text.FormattableMultilineTextField;
import dev.hephaestus.glowcase.client.undo.action.TextUndoAction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

/**
 * Manages text undo history specifically for {@link FormattableMultilineTextField}.
 *
 * @see TextUndoAction
 * @see dev.hephaestus.glowcase.client.undo.action.InsertTextUndoAction
 * @see dev.hephaestus.glowcase.client.gui.widget.ingame.text.UndoRedoButtonsWidget
 * @see dev.hephaestus.glowcase.client.gui.screen.ingame.TextBlockEditScreen
 * @author Superkat32
 */
public class TextUndoHistory {
	private static final int MAX_UNDO_HISTORY = 32; // Arbitrarily chosen

	public ArrayList<TextUndoAction> past = new ArrayList<>(); // Actions beyond the previous action that can be undone
	@Nullable
	public TextUndoAction present = null; // The previous action that can be undone
	public ArrayList<TextUndoAction> future = new ArrayList<>(); // Actions that have been undone and can be redone
	public int editorHash = 0; // Used for checking if undo history needs to be reset after closing an editor screen

	public void addAction(TextUndoAction action) {
		if (this.present != null) {
			this.past.add(this.present);
			if (this.past.size() >= MAX_UNDO_HISTORY) this.past.removeFirst();
		}

		this.present = action;
		this.future.clear();
	}

	public void undo(FormattableMultilineTextField textField) {
		if (this.present == null) return;

		this.present.undo(textField);

		this.future.addFirst(this.present);
		if (!this.past.isEmpty()) {
			this.present = this.past.getLast();
			this.past.removeLast();
		} else {
			this.present = null;
		}
	}

	public void redo(FormattableMultilineTextField textField) {
		if (this.future.isEmpty()) return;

		if (this.present != null) this.past.add(this.present);
		this.present = this.future.getFirst();
		this.future.removeFirst();

		if (this.present != null) {
			this.present.redo(textField);
		}
	}

	public boolean hasUndo() {
		return this.present != null || !this.past.isEmpty();
	}

	public boolean hasRedo() {
		return !this.future.isEmpty();
	}

	public void setEditorHash(int hash) {
		this.editorHash = hash;
	}
}
