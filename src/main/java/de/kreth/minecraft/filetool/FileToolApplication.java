package de.kreth.minecraft.filetool;

public class FileToolApplication {

	public static void main(String[] args) {

		ReplaceSaveWithLatestBackupZip unzipper = new ReplaceSaveWithLatestBackupZip();
		
		ReplaceSaveWithLatestBackupZipUI ui = new ReplaceSaveWithLatestBackupZipUI(unzipper);
		ui.start();
	}
}
