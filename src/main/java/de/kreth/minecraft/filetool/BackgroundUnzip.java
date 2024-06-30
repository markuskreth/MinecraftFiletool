package de.kreth.minecraft.filetool;

import javax.swing.SwingWorker;

public class BackgroundUnzip extends SwingWorker<Void, String> {

	private final int index;
	private final ReplaceSaveWithLatestBackupZip unzipper;

	/**
	 * @param replaceSaveWithLatestBackupZipUI
	 */
	public BackgroundUnzip(int index, ReplaceSaveWithLatestBackupZip unzipper) {
		this.index = index;
		this.unzipper = unzipper;
	}

	@Override
	protected Void doInBackground() throws Exception {
		this.unzipper.doReplace(index);
		return null;
	}

}