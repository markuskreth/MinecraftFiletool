package de.kreth.minecraft.filetool;

import java.awt.event.ActionEvent;
import java.io.File;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import de.kreth.minecraft.filetool.ReplaceSaveWithLatestBackupZip.ProgressListener;

public class ReplaceSaveWithLatestBackupZipUI {

    private final JFrame dialog;
    private final ReplaceSaveWithLatestBackupZip unzipper;
    private final JLabel nameUi;
    private final JLabel progressText;
    private final JButton startReplacement;
    private final JProgressBar progress;
    private final AtomicReference<BackgroundUnzip> background = new AtomicReference<>();
    private final Timer timer = new Timer("NameUpdater");

    public ReplaceSaveWithLatestBackupZipUI() {
	this.dialog = new JFrame();
	this.dialog.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

	this.nameUi = new JLabel();
	this.progress = new JProgressBar();
	this.progressText = new JLabel();
	this.startReplacement = new JButton("Start");

	this.unzipper = new ReplaceSaveWithLatestBackupZip();

	initUi();

	startReplacement.addActionListener(this::doStartReplacement);
	timer.schedule(new TimerTask() {

	    @Override
	    public void run() {
		if (background.get() == null) {
		    new BackgroundRefreshName().execute();
		}
	    }
	}, 0, TimeUnit.MINUTES.toMillis(3));
    }

    private synchronized void doStartReplacement(ActionEvent ev) {

	startReplacement.setEnabled(false);
	if (background.get() == null) {
	    background.set(new BackgroundUnzip());
	    background.get().execute();
	}
    }

    private void initUi() {
	JPanel contentPane = new JPanel();
	contentPane.setLayout(new BoxLayout(contentPane, BoxLayout.PAGE_AXIS));
	JPanel line = new JPanel();
	line.add(new JLabel("Ersetze: "));
	line.add(nameUi);
	contentPane.add(line);
	contentPane.add(progressText);

	contentPane.add(new JScrollPane(progress));

	contentPane.add(startReplacement);

	dialog.setContentPane(contentPane);
	dialog.getRootPane().setDefaultButton(startReplacement);
	dialog.pack();
    }

    class BackgroundRefreshName extends SwingWorker<Void, Void> {

	@Override
	protected Void doInBackground() throws Exception {

	    Optional<File> findLatestBackup = unzipper.findLatestBackup();
	    if (findLatestBackup.isPresent()) {
		nameUi.setText(findLatestBackup.get().getName());
	    }

	    return null;
	}

    }

    class BackgroundUnzip extends SwingWorker<Void, String> implements ProgressListener {

	@Override
	protected Void doInBackground() throws Exception {
	    unzipper.addProgressListener(this);
	    unzipper.doReplace();
	    return null;
	}

	@Override
	protected void done() {
	    super.done();
	    background.set(null);
	}

	@Override
	public void started(String name, int max) {
	    nameUi.setText(name);
	    ReplaceSaveWithLatestBackupZipUI.this.progress.setMinimum(0);
	    ReplaceSaveWithLatestBackupZipUI.this.progress.setMaximum(max);
	    ReplaceSaveWithLatestBackupZipUI.this.progress.setValue(0);
	}

	@Override
	public void progressFor(String name, int progress) {
	    ReplaceSaveWithLatestBackupZipUI.this.progress.setValue(progress);
	    int maximum = ReplaceSaveWithLatestBackupZipUI.this.progress.getMaximum();
	    progressText.setText(progress + "/" + maximum + ": " + name);
	}

	@Override
	public void finished(String name) {
	    ReplaceSaveWithLatestBackupZipUI.this.progress
		    .setValue(ReplaceSaveWithLatestBackupZipUI.this.progress.getMaximum());
	    startReplacement.setEnabled(true);
	    progressText.setText("Abgeschlossen.");
	}

	@Override
	public void finished(String name, Exception e) {
	    ReplaceSaveWithLatestBackupZipUI.this.progress.setValue(0);

	    nameUi.setText("Fehler bei " + name + ": " + e.toString());
	    startReplacement.setEnabled(true);
	}

    }

    public void start() {
	dialog.setVisible(true);
    }
}
