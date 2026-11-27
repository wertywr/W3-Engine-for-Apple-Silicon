package com.etheller.warsmash.viewer5.handlers.w3x.ui.command;

public interface MultiSelectionIconListener {
	void multiSelectIconClicked(int index);

	void multiSelectIconPress(int index);

	void multiSelectIconRelease(int index);

	/** Right click on the icon. In Warcraft III a right click on a unit icon while a
	 * producing building is selected sets that building's rally point to the unit.
	 * The default keeps the old behaviour for listeners that do not handle it. */
	default void multiSelectIconRightClicked(int index) {
		multiSelectIconClicked(index);
	}
}
