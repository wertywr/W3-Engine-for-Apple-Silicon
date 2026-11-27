package com.etheller.warsmash.util;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;

public class WarsmashUtils {
	private static final Vector2 windowSize = new Vector2(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

	public static void toggleFullScreen() {
		if (!Gdx.graphics.isFullscreen()) {
			windowSize.set(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
			Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
		}
		else {
			Gdx.graphics.setWindowedMode((int) windowSize.x, (int) windowSize.y);
		}
	}

	/** On macOS a game started from the menus takes the whole screen; the launcher itself stays a window. */
	public static void enterFullscreenForGame() {
		if (!onMacDesktop() || Gdx.graphics.isFullscreen()) {
			return;
		}
		windowSize.set(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
	}

	/** Back in the launcher menus on macOS, the window returns to the size it had before the game. */
	public static void restoreWindowForMenus() {
		if (!onMacDesktop() || !Gdx.graphics.isFullscreen()) {
			return;
		}
		Gdx.graphics.setWindowedMode((int) windowSize.x, (int) windowSize.y);
	}

	private static boolean onMacDesktop() {
		return (Gdx.app != null) && (Gdx.app.getType() == Application.ApplicationType.Desktop)
				&& System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac");
	}
}
