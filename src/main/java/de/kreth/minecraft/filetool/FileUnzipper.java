package de.kreth.minecraft.filetool;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class FileUnzipper {

	private final ProgressListener progressListener;
	int current = 0;
	
	public FileUnzipper(ProgressListener progressListener) {
		super();
		this.progressListener = progressListener;
	}

	public void doUnzip(File fileZip, File destDir) throws FileNotFoundException, IOException {

		try (ZipInputStream zis = new ZipInputStream(new FileInputStream(fileZip))) {
			ZipEntry zipEntry = zis.getNextEntry();
			while (zipEntry != null) {
				zipEntry = unzipFileOrDir(destDir, zis, zipEntry);
			}
			zis.closeEntry();
		}

	}

	private ZipEntry unzipFileOrDir(File destDir, ZipInputStream zis, ZipEntry zipEntry)
			throws IOException {

		Date now = new Date();
		current = 0;
		
		while (zipEntry != null) {
			File newFile = newFile(destDir, zipEntry);
			if (zipEntry.isDirectory()) {
				handleDirectoryEntry(newFile);
			} else {
				handleFileEntry(zis, newFile);
			}
			newFile.setLastModified(now.getTime());
			zipEntry = zis.getNextEntry();
		}
		return zipEntry;
	}

	private void handleFileEntry(ZipInputStream zis, File newFile) throws IOException, FileNotFoundException {
		// fix for Windows-created archives
		File parent = newFile.getParentFile();
		if (!parent.isDirectory() && !parent.mkdirs()) {
			throw new IOException("Failed to create directory " + parent);
		}

		// write file content
		try (FileOutputStream fos = new FileOutputStream(newFile)) {

			byte[] buffer = new byte[1024];
			int len;
			while ((len = zis.read(buffer)) > 0) {
				fos.write(buffer, 0, len);
			}
		}

		current++;
		progressListener.fireProgress("File: " + newFile.getName(), current);
	}

	private void handleDirectoryEntry(File newFile) throws IOException {
		if (!newFile.isDirectory() && !newFile.mkdirs()) {
			throw new IOException("Failed to create directory " + newFile);
		}
		current++;
		progressListener.fireProgress("Dir: " + newFile.getName(), current);
	}

	private static File newFile(File destinationDir, ZipEntry zipEntry) throws IOException {
		File destFile = new File(destinationDir, zipEntry.getName());

		String destDirPath = destinationDir.getCanonicalPath();
		String destFilePath = destFile.getCanonicalPath();

		if (!destFilePath.startsWith(destDirPath + File.separator)) {
			throw new IOException("Entry is outside of the target dir: " + zipEntry.getName());
		}

		return destFile;
	}

	@FunctionalInterface
	public static interface ProgressListener {
		void fireProgress(String name, int currentProgress);
	}
}
