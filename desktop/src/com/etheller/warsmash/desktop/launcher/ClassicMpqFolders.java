package com.etheller.warsmash.desktop.launcher;

import java.io.File;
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
