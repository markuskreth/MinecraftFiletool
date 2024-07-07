package de.kreth.minecraft.filetool;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

import org.apache.commons.io.FileUtils;

public class ReplaceSaveWithLatestBackupZip {
	
	private static final Path SETTINGS_PATH = Path.of(System.getProperty("user.home"), "minecraft.filetool.settings.txt").toAbsolutePath();
	
	private final FileUnzipper fileUnzipper;
	private final List<MinecraftDataProfile> profiles;
	private final List<ProgressListener> listener;
	private MinecraftDataProfile minecraftProfile;

	public ReplaceSaveWithLatestBackupZip() {
		this.profiles = new ArrayList<>();
		this.fileUnzipper = new FileUnzipper(this::fireProgress);
		fillProfiles();
		this.listener = Collections.synchronizedList(new ArrayList<>());
	}

	public synchronized void doReplace(int index) {
		Optional<File> latestBackup = findLatestBackup(index);
		latestBackup.ifPresent(f -> {
			File targetDir = targetDir(f);

			deleteOriginal(targetDir);
			unzip(f, targetDir.getParentFile());
		});
	}

	private File targetDir(File f) {
		
		String dirName = f.getName().substring(20, f.getName().length() - 4);
		return new File(new File(minecraftProfile.path().toFile(), "saves"), dirName);
	}

	private void deleteOriginal(File f) {
		if (f.exists()) {
			fireStart("Lösche " + f.getAbsolutePath(), 0);
			try {
				FileUtils.deleteDirectory(f);
			} catch (IOException e) {
				throw new IllegalStateException("Error deleting " + f.getAbsolutePath(), e);
			} finally {

			}
			fireStart("Gelöscht: " + f.getAbsolutePath(), 0);
		}
	}

	int max = 0;

	private void unzip(File fileZip, File destDir) {
		try {
			try (ZipFile zip = new ZipFile(fileZip)) {
				max = zip.size();
			}

			fireStart(fileZip.getName(), max);
			fileUnzipper.doUnzip(fileZip, destDir);

			fireFinished(fileZip.getName());

		} catch (IOException e) {

			fireFinished(fileZip.getName(), e);
			throw new IllegalStateException(
					"Unable to unzip " + fileZip.getAbsolutePath() + " to " + destDir.getAbsolutePath(), e);
		}
	}

	private void fireFinished(String name) {
		listener.forEach(l -> l.finished(name));
	}

	private void fireFinished(String name, Exception e) {
		listener.forEach(l -> l.finished(name, e));
	}

	private void fireStart(String name, int size) {
		listener.forEach(l -> l.started(name, size));
	}

	private void fireProgress(String name, int currentProgress) {
		listener.forEach(l -> l.progressFor(name, currentProgress));
	}

	public Optional<File> findLatestBackup() {
		File backupDir = new File(minecraftProfile.path().toFile(), "backups");
		return Stream.of(backupDir.listFiles(pathname -> pathname.isFile() && pathname.getName().endsWith(".zip")))
				.max((f1, f2) -> Long.compare(f1.lastModified(), f2.lastModified()));
	}

	public Optional<File> findLatestBackup(int i) {

		File backupDir = new File(minecraftProfile.path().toFile(), "backups");
		List<File> asList = Stream
				.of(backupDir.listFiles(pathname -> pathname.isFile() && pathname.getName().endsWith(".zip")))
				.sorted((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified())).toList();
		if (asList.size() <= i) {
			return Optional.empty();
		}
		return Optional.of(asList.get(i));
	}

	public void addProgressListener(ProgressListener listener) {
		this.listener.add(listener);
	}

	public void removeProgressListener(ProgressListener listener) {
		this.listener.remove(listener);
	}

	public List<MinecraftDataProfile> getProfiles() {
		return profiles;
	}
	
	public MinecraftDataProfile getCurrentProfile() {
		return minecraftProfile;
	}
	
	public void addProfile(MinecraftDataProfile profile) {
		profiles.add(profile);
		store();
	}
	
	private void store() {
		try (BufferedWriter writer = Files.newBufferedWriter(SETTINGS_PATH)) {
			for (MinecraftDataProfile profile : profiles) {
				writer.append(profile.serialize()).append(System.lineSeparator());
			}
			writer.append(minecraftProfile.name()).append(System.lineSeparator());
		} catch (IOException e) {
			throw new IllegalStateException("Unable to store Settings", e);
		}
	}

	private void fillProfiles() {
		
		if (Files.exists(SETTINGS_PATH)) {
			try {
				List<String> lines = Files.lines(SETTINGS_PATH).toList();
				lines.stream().limit(lines.size() - 1)
						.map(MinecraftDataProfile::deserialize)
						.forEach(profiles::add);
				String selectedName = lines.get(lines.size() - 1).trim();

				this.minecraftProfile = profiles.stream()
						.filter(p -> selectedName.equals(p.name()))
						.findFirst()
						.orElse(profiles.get(0));
			} catch (Exception e) {
				// Damit eine existierende Datei nicht durch das Programm überschrieben wird, wird einfach abgebrochen.
				throw new IllegalStateException("Unable to load settings file: " + SETTINGS_PATH, e);
			}
		}
		
		if (profiles.isEmpty()) {
			profiles.add(MinecraftDataProfile.builder()
								.name("Standard")
								.path(Path.of(System.getProperty("user.home"), "AppData", "Roaming", ".minecraft"))
								.build());
			this.minecraftProfile = profiles.get(0);
		}
		
	}

	public void setSelectedProfile(MinecraftDataProfile profile) {
		this.minecraftProfile = profile;
		if (!profiles.contains(profile)) {
			profiles.add(profile);
		}
		store();
	}
	
	public static interface ProgressListener {
		void started(String name, int max);

		void progressFor(String name, int progress);

		void finished(String name);

		void finished(String name, Exception e);
	}

}
