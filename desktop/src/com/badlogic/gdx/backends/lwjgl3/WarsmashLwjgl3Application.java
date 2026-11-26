package com.badlogic.gdx.backends.lwjgl3;

import java.util.function.BooleanSupplier;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.lwjgl3.audio.Lwjgl3Audio;
import com.etheller.warsmash.audio.OpenALAudio;

/**
 * The LWJGL 3 counterpart of the old LWJGL 2 fork: it keeps Warsmash's 3D-capable
 * OpenAL audio implementation and adds the close-request hook the launcher uses.
 */
public class WarsmashLwjgl3Application extends Lwjgl3Application {
	private static volatile WarsmashLwjgl3Application INSTANCE;
	private static volatile BooleanSupplier closeRequestListener;

	public WarsmashLwjgl3Application(final ApplicationListener listener, final Lwjgl3ApplicationConfiguration config) {
		super(listener, config);
	}

	@Override
	public Lwjgl3Audio createAudio(final Lwjgl3ApplicationConfiguration config) {
		// createAudio runs before the window loop and is the earliest safe point at which
		// the launcher's show() can ask this instance for its window.
		INSTANCE = this;
		try {
			return new OpenALAudio(config.audioDeviceSimultaneousSources, config.audioDeviceBufferCount,
					config.audioDeviceBufferSize);
		}
		catch (final Throwable t) {
			log("WarsmashLwjgl3Application", "Couldn't initialize Warsmash audio, using the backend audio", t);
			return super.createAudio(config);
		}
	}

	/** Asked when the window's close button is pressed; false keeps the program running. */
	public static void setCloseRequestListener(final BooleanSupplier listener) {
		closeRequestListener = listener;
		final WarsmashLwjgl3Application application = INSTANCE;
		if ((application == null) || (application.windows.size == 0)) {
			return;
		}
		application.windows.first().setWindowListener(listener == null ? null : new Lwjgl3WindowListener() {
			@Override
			public void created(final Lwjgl3Window window) {
			}

			@Override
			public void iconified(final boolean isIconified) {
			}

			@Override
			public void maximized(final boolean isMaximized) {
			}

			@Override
			public void focusLost() {
			}

			@Override
			public void focusGained() {
			}

			@Override
			public boolean closeRequested() {
				final BooleanSupplier current = closeRequestListener;
				return (current == null) || current.getAsBoolean();
			}

			@Override
			public void filesDropped(final String[] files) {
			}

			@Override
			public void refreshRequested() {
			}
		});
	}
}
