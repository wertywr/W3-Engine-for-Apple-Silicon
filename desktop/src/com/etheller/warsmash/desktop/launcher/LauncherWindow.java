package com.etheller.warsmash.desktop.launcher;

import java.io.File;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics.DisplayMode;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3FileHandle;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;

/** The launcher's window: fullscreen or a window of the size and place the player left it at. */
public final class LauncherWindow {
	private LauncherWindow() {
	}

	/** The window the program opens with, from the launcher's preferences; before the application starts. */
	public static void configure(final Lwjgl3ApplicationConfiguration config, final boolean forceWindow,
			final String preferencesDirectory, final Files.FileType preferencesFileType) {
		final Preferences preferences = new Lwjgl3Preferences(new Lwjgl3FileHandle(
				new File(preferencesDirectory, LauncherScreen.PREFERENCES), preferencesFileType));
		final DisplayMode desktop = Lwjgl3ApplicationConfiguration.getDisplayMode();
		if (!forceWindow && preferences.getBoolean(LauncherScreen.KEY_FULLSCREEN, false)) {
			config.setFullscreenMode(desktop);
			return;
		}
		final int[] stored = stored(preferences);
		int width;
		int height;
		if (stored != null) {
			width = Math.min(desktop.width, Math.max(LauncherScreen.MIN_WIDTH, stored[2]));
			height = Math.min(desktop.height, Math.max(LauncherScreen.MIN_HEIGHT, stored[3]));
		}
		else {
			// A first start: most of the screen, in the 16:9 the pages are drawn for, and never below 1280x720.
			width = Math.max(LauncherScreen.MIN_WIDTH, Math.min(desktop.width - 160, ((desktop.height - 160) * 16) / 9));
			height = Math.max(LauncherScreen.MIN_HEIGHT, (width * 9) / 16);
			width = Math.min(width, desktop.width);
			height = Math.min(height, desktop.height);
		}
		config.setWindowedMode(width, height);
		if ((stored != null) && (stored[0] >= 0) && (stored[1] >= 0) && ((stored[0] + 100) < desktop.width)
				&& ((stored[1] + 100) < desktop.height)) {
			config.setWindowPosition(stored[0], stored[1]);
		}
	}

	private static int[] stored(final Preferences preferences) {
		final String[] parts = preferences.getString(LauncherScreen.KEY_WINDOW, "").split(",");
		if (parts.length != 4) {
			return null;
		}
		try {
			final int[] values = new int[4];
			for (int i = 0; i < 4; i++) {
				values[i] = Integer.parseInt(parts[i].trim());
			}
			return values;
		}
		catch (final NumberFormatException e) {
			return null;
		}
	}

	/** Keeps the window's place and size for the next start; a fullscreen window keeps the last window's. */
	static void remember(final Preferences preferences) {
		if ((Gdx.graphics == null) || Gdx.graphics.isFullscreen()) {
			return;
		}
		final Lwjgl3Graphics graphics = Gdx.graphics instanceof Lwjgl3Graphics ? (Lwjgl3Graphics) Gdx.graphics : null;
		if ((graphics == null) || (graphics.getWindow() == null)) {
			return;
		}
		final String value = graphics.getWindow().getPositionX() + "," + graphics.getWindow().getPositionY() + ","
				+ Gdx.graphics.getWidth() + "," + Gdx.graphics.getHeight();
		if (!value.equals(preferences.getString(LauncherScreen.KEY_WINDOW, ""))) {
			preferences.putString(LauncherScreen.KEY_WINDOW, value);
			preferences.flush();
		}
	}

	static void setFullscreen(final Preferences preferences, final boolean fullscreen) {
		preferences.putBoolean(LauncherScreen.KEY_FULLSCREEN, fullscreen);
		preferences.flush();
		if (fullscreen) {
			remember(preferences);
			Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
			return;
		}
		final int[] stored = stored(preferences);
		final DisplayMode desktop = Gdx.graphics.getDisplayMode();
		final int width = stored == null ? Math.max(LauncherScreen.MIN_WIDTH, (desktop.width * 3) / 4) : stored[2];
		final int height = stored == null ? Math.max(LauncherScreen.MIN_HEIGHT, (desktop.height * 3) / 4) : stored[3];
		Gdx.graphics.setWindowedMode(Math.min(desktop.width, width), Math.min(desktop.height, height));
		if ((stored != null) && (stored[0] >= 0) && (stored[1] >= 0)
				&& (Gdx.graphics instanceof Lwjgl3Graphics)) {
			((Lwjgl3Graphics) Gdx.graphics).getWindow().setPosition(stored[0], stored[1]);
		}
	}
}
