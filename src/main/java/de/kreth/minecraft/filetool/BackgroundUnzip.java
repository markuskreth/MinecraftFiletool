package de.kreth.minecraft.filetool;

import javax.swing.SwingWorker;

import de.kreth.minecraft.filetool.ui.ReplaceSaveWithLatestBackupZipUI;

public class BackgroundUnzip extends SwingWorker<Void, String> {

	private final ReplaceSaveWithLatestBackupZipUI replaceSaveWithLatestBackupZipUI;
	private final ReplaceSaveWithLatestBackupZip unzipper;

	/**
	 * @param replaceSaveWithLatestBackupZipUI
	 */
	public BackgroundUnzip(ReplaceSaveWithLatestBackupZipUI replaceSaveWithLatestBackupZipUI, ReplaceSaveWithLatestBackupZip unzipper) {
		this.replaceSaveWithLatestBackupZipUI = replaceSaveWithLatestBackupZipUI;
		this.unzipper = unzipper;
	}

	@Override
	protected Void doInBackground() throws Exception {
		this.unzipper.doReplace(this.replaceSaveWithLatestBackupZipUI.toUnzipGap.get());
		return null;
	}

	@Override
	protected void done() {
		super.done();
		this.replaceSaveWithLatestBackupZipUI.background.set(null);
	}

}