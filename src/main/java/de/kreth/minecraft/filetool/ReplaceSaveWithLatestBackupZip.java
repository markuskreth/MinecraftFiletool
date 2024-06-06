package de.kreth.minecraft.filetool;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import org.apache.commons.io.FileUtils;

public class ReplaceSaveWithLatestBackupZip {
	
	private static final Path SETTINGS_PATH = Path.of(System.getProperty("user.home"), "minecraft.filetool.settings.txt").toAbsolutePath();
	
	private final List<MinecraftDataProfile> profiles;
	private final List<ProgressListener> listener;
	private MinecraftDataProfile minecraftProfile;

	public ReplaceSaveWithLatestBackupZip() {
		this.profiles = new ArrayList<>();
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

	int max = 0;

	private void unzip(File fileZip, File destDir) {
		try {
			byte[] buffer = new byte[1024];
			try (ZipFile zip = new ZipFile(fileZip)) {
				max = zip.size();
			}

			fireStart(fileZip.getName(), max);
			ZipInputStream zis = new ZipInputStream(new FileInputStream(fileZip));
			ZipEntry zipEntry = zis.getNextEntry();
			while (zipEntry != null) {
				zipEntry = unzipFileOrDir(destDir, buffer, zis, zipEntry);
			}

			zis.closeEntry();
			zis.close();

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

	private ZipEntry unzipFileOrDir(File destDir, byte[] buffer, ZipInputStream zis, ZipEntry zipEntry)
			throws IOException {
		int current = 0;
		Date now = new Date();
		while (zipEntry != null) {
			File newFile = newFile(destDir, zipEntry);
			if (zipEntry.isDirectory()) {
				if (!newFile.isDirectory() && !newFile.mkdirs()) {
					throw new IOException("Failed to create directory " + newFile);
				}
				current++;
				fireProgress("Dir: " + newFile.getName(), current);
			} else {
				// fix for Windows-created archives
				File parent = newFile.getParentFile();
				if (!parent.isDirectory() && !parent.mkdirs()) {
					throw new IOException("Failed to create directory " + parent);
				}

				// write file content
				FileOutputStream fos = new FileOutputStream(newFile);
				int len;
				while ((len = zis.read(buffer)) > 0) {
					fos.write(buffer, 0, len);
				}
				fos.close();

				current++;
				fireProgress("File: " + newFile.getName(), current);
			}
			newFile.setLastModified(now.getTime());
			zipEntry = zis.getNextEntry();
		}
		return zipEntry;
	}

	public static File newFile(File destinationDir, ZipEntry zipEntry) throws IOException {
		File destFile = new File(destinationDir, zipEntry.getName());

		String destDirPath = destinationDir.getCanonicalPath();
		String destFilePath = destFile.getCanonicalPath();

		if (!destFilePath.startsWith(destDirPath + File.separator)) {
			throw new IOException("Entry is outside of the target dir: " + zipEntry.getName());
		}

		return destFile;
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
