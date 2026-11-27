package com.etheller.warsmash.desktop.launcher;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Classic Warcraft III (1.27 and similar) keeps its data in MPQ archives in one folder. The shared launcher only
 * knows CASC installs and extracted folders, so this desktop-only helper recognises the archive layout and writes
 * the engine's {@code TypeNN=MPQ} data sources for it. Android is untouched; the engine already reads MPQ sources.
 */
public final class ClassicMpqFolders {
	/** The archives a Classic install needs, in engine lookup order: the patch must come last to override the rest. */
	private static final String[] ARCHIVES = { "War3.mpq", "War3x.mpq", "War3xlocal.mpq", "War3Patch.mpq" };
	/** The folder a packaged app keeps the player's MPQ archives in, relative to its working directory. */
	public static final String FOLDER_NAME = "Warcraft III";

	private ClassicMpqFolders() {
	}

	/** The conventional game folder beside the running app's data: drop your MPQs here to use them. */
	public static File conventionalFolder() {
		return new File(FOLDER_NAME);
	}

	/**
	 * The core archives in {@code folder}, in lookup order. Other MPQs in a Classic install (Patch127.mpq,
	 * zhCN.mpq, the Movies archives) are deliberately ignored: on this port they override fonts and paths
	 * with data the engine cannot read. Names are case-insensitive because the original CDs ship WAR3.MPQ.
	 */
	public static List<File> archives(final File folder) {
		final List<File> found = new ArrayList<>();
		if ((folder == null) || !folder.isDirectory()) {
			return found;
		}
		final File[] children = folder.listFiles();
		if (children == null) {
			return found;
		}
		for (final File child : children) {
			if (child.isFile() && (rank(child) != -1)) {
				found.add(child);
			}
		}
		// Core archives first, patch archives last: CompoundDataSource searches sources in reverse order.
		found.sort(Comparator.comparingInt(ClassicMpqFolders::rank));
		return found;
	}

	private static int rank(final File archive) {
		final String name = archive.getName().toLowerCase(Locale.ROOT);
		for (int i = 0; i < ARCHIVES.length; i++) {
			if (name.equals(ARCHIVES[i].toLowerCase(Locale.ROOT))) {
				return i;
			}
		}
		return -1;
	}

	/** Whether the folder holds a usable Classic install: the main archive plus at least one other MPQ. */
	public static boolean isClassic(final File folder) {
		final List<File> archives = archives(folder);
		if (archives.isEmpty()) {
			return false;
		}
		boolean main = false;
		for (final File archive : archives) {
			final String name = archive.getName().toLowerCase(Locale.ROOT);
			main |= name.equals("war3.mpq") || name.equals("war3patch.mpq") || name.equals("war3x.mpq");
		}
		return main && archives.size() > 1;
	}

	/** The {@code [DataSources]} section for a Classic MPQ folder: one {@code MPQ} source per archive. */
	public static String dataSourcesSection(final File folder) {
		final StringBuilder section = new StringBuilder("[DataSources]\n");
		final List<File> archives = archives(folder);
		section.append("Count=").append(archives.size()).append('\n');
		for (int i = 0; i < archives.size(); i++) {
			final String id = String.format(Locale.ROOT, "%02d", i);
			section.append("Type").append(id).append("=MPQ\n");
			section.append("Path").append(id).append("=\"").append(archives.get(i).getAbsolutePath()).append("\"\n");
		}
		return section.toString();
	}

	/**
	 * The [Emulator] settings a Classic (1.27) install needs. The shipped default ini targets the later 24-player
	 * patches (MaxPlayers=28). With Classic MPQs that makes the melee UI ask for TeamColor16.blp, which those
	 * archives do not contain, and the game exits with an exception while a map is loading.
	 */
	public static String emulatorSection() {
		return "[Emulator]\n"
				+ "// Classic TFT has 12 team colours; 28 is for the 24-player patches.\n"
				+ "MaxPlayers=16\n"
				+ "GameVersion=1\n"
				+ "CatchCursor=1\n"
				+ "FixFlatFilesTilesetLoading=0\n"
				+ "EnableMusic=1\n"
				+ "LoadUnitsFromWorldEditData=0\n"
				+ "CrashOnIncompatible132Features=0\n"
				+ "InputHotkeyMode=1\n"
				+ "AbilityCompatibility=Aloc,ANpa\n";
	}

	/** The whole engine configuration for a Classic MPQ folder: its data sources and the Classic settings. */
	public static String configuration(final File folder) {
		return dataSourcesSection(folder) + "\n" + emulatorSection();
	}

	/**
	 * Repairs a user ini written by an earlier build with no [Emulator] section. The engine then fills that whole
	 * section from warsmash.ini (MaxPlayers=28) and crashes on the first map load. Returns true when rewritten.
	 */
	public static boolean ensureClassicSettings(final File userIni) {
		if ((userIni == null) || !userIni.isFile()) {
			return false;
		}
		try {
			final List<String> lines = Files.readAllLines(userIni.toPath(), StandardCharsets.UTF_8);
			boolean mpq = false;
			boolean classic = false;
			boolean inEmulator = false;
			for (final String line : lines) {
				final String trimmed = line.trim();
				if (trimmed.startsWith("[")) {
					inEmulator = trimmed.equalsIgnoreCase("[Emulator]");
				}
				if (trimmed.regionMatches(true, 0, "Type00=", 0, "Type00=".length())) {
					mpq = trimmed.substring("Type00=".length()).trim().equalsIgnoreCase("MPQ");
				}
				if (inEmulator && trimmed.regionMatches(true, 0, "MaxPlayers=", 0, "MaxPlayers=".length())) {
					classic = "16".equals(trimmed.substring("MaxPlayers=".length()).trim());
				}
			}
			if (!mpq || classic) {
				return false;
			}
			final List<String> out = new ArrayList<>();
			boolean skipping = false;
			for (final String line : lines) {
				final String trimmed = line.trim();
				if (trimmed.startsWith("[")) {
					skipping = trimmed.equalsIgnoreCase("[Emulator]");
				}
				if (!skipping) {
					out.add(line);
				}
			}
			out.add("");
			out.addAll(Arrays.asList(emulatorSection().split("\n", -1)));
			Files.write(userIni.toPath(), out, StandardCharsets.UTF_8);
			return true;
		}
		catch (final IOException e) {
			return false;
		}
	}

	/** The folder to show for an ini whose first source is an MPQ file rather than a directory. */
	public static File folderOf(final File firstPath) {
		if (firstPath == null) {
			return null;
		}
		return firstPath.isFile() ? firstPath.getAbsoluteFile().getParentFile() : firstPath;
	}

	/** Human-readable list of the archives, for the launcher's status line. */
	public static String describe(final File folder) {
		final List<String> names = new ArrayList<>();
		for (final File archive : archives(folder)) {
			names.add(archive.getName());
		}
		return String.join(", ", names);
	}
}
