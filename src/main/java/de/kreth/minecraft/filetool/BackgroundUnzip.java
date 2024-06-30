package de.kreth.minecraft.filetool;

import javax.swing.SwingWorker;

import de.kreth.minecraft.filetool.ReplaceSaveWithLatestBackupZip.ProgressListener;
import de.kreth.minecraft.filetool.ui.ReplaceSaveWithLatestBackupZipUI;

public class BackgroundUnzip extends SwingWorker<Void, String> implements ProgressListener {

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
		this.unzipper.addProgressListener(this);
		this.unzipper.doReplace(this.replaceSaveWithLatestBackupZipUI.toUnzipGap.get());
		return null;
	}

	@Override
	protected void done() {
		super.done();
		this.replaceSaveWithLatestBackupZipUI.background.set(null);
	}

	@Override
	public void started(String name, int max) {
		if (this.replaceSaveWithLatestBackupZipUI.toUnzipGap.get() == 0) {
			this.replaceSaveWithLatestBackupZipUI.nameUi.setText(name);
		} else {
			this.replaceSaveWithLatestBackupZipUI.nameUi.setText(name + " (-" + this.replaceSaveWithLatestBackupZipUI.toUnzipGap.get() + ")");
		}
		this.replaceSaveWithLatestBackupZipUI.progress.setMinimum(0);
		this.replaceSaveWithLatestBackupZipUI.progress.setMaximum(max);
		this.replaceSaveWithLatestBackupZipUI.progress.setValue(0);
	}

	@Override
	public void progressFor(String name, int progress) {
		this.replaceSaveWithLatestBackupZipUI.progress.setValue(progress);
		int maximum = this.replaceSaveWithLatestBackupZipUI.progress.getMaximum();
		this.replaceSaveWithLatestBackupZipUI.progressText.setText(progress + "/" + maximum + ": " + name);
	}

	@Override
	public void finished(String name) {
		this.replaceSaveWithLatestBackupZipUI.progress
				.setValue(this.replaceSaveWithLatestBackupZipUI.progress.getMaximum());
		this.replaceSaveWithLatestBackupZipUI.startReplacement.setEnabled(true);
		this.replaceSaveWithLatestBackupZipUI.progressText.setText("Abgeschlossen.");
	}

	@Override
	public void finished(String name, Exception e) {
		this.replaceSaveWithLatestBackupZipUI.progress.setValue(0);

		this.replaceSaveWithLatestBackupZipUI.nameUi.setText("Fehler bei " + name + ": " + e.toString());
		this.replaceSaveWithLatestBackupZipUI.startReplacement.setEnabled(true);
	}

}