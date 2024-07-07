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
	
	public FileUnzipper(ProgressListener progressListener) {
		super();
		this.progressListener = progressListener;
	}


	public void doUnzip(File fileZip, File destDir) throws FileNotFoundException, IOException {

		byte[] buffer = new byte[1024];
		ZipInputStream zis = new ZipInputStream(new FileInputStream(fileZip));
		ZipEntry zipEntry = zis.getNextEntry();
		while (zipEntry != null) {
			zipEntry = unzipFileOrDir(destDir, buffer, zis, zipEntry);
		}

		zis.closeEntry();
		zis.close();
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
				progressListener.fireProgress("Dir: " + newFile.getName(), current);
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
				progressListener.fireProgress("File: " + newFile.getName(), current);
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

	@FunctionalInterface
	public static interface ProgressListener {
		void fireProgress(String name, int currentProgress);
	}
}
