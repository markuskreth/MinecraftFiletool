package de.kreth.minecraft.filetool;

import de.kreth.minecraft.filetool.ui.ReplaceSaveWithLatestBackupZipUI;

public class FileToolApplication {

	public static void main(String[] args) {

		ReplaceSaveWithLatestBackupZip unzipper = new ReplaceSaveWithLatestBackupZip();
		
		ReplaceSaveWithLatestBackupZipUI ui = new ReplaceSaveWithLatestBackupZipUI(unzipper);
		ui.start();
	}
}
