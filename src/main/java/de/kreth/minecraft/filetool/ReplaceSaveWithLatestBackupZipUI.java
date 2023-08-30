package de.kreth.minecraft.filetool;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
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
    private final AtomicInteger toUnzipGap = new AtomicInteger();

    public ReplaceSaveWithLatestBackupZipUI() {
	this.dialog = new JFrame();
	this.dialog.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
	this.dialog.setPreferredSize(new Dimension(500, 200));

	this.nameUi = new JLabel();
	this.progress = new JProgressBar();
	this.progressText = new JLabel();
	this.startReplacement = new JButton("Start");

	this.unzipper = new ReplaceSaveWithLatestBackupZip();

	initUi();
	initKeyBinding();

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

    private void initKeyBinding() {

	addShortcut(new AbstractAction("decrementGap") {
	    private static final long serialVersionUID = 1L;

	    @Override
	    public void actionPerformed(ActionEvent e) {
		toUnzipGap.addAndGet(1);
		new BackgroundRefreshName().execute();
	    }
	}, "DOWN");

	addShortcut(new AbstractAction("incrementGap") {
	    private static final long serialVersionUID = 1L;

	    @Override
	    public void actionPerformed(ActionEvent e) {
		if (toUnzipGap.get() > 0) {
		    toUnzipGap.addAndGet(-1);
		    new BackgroundRefreshName().execute();
		}
	    }
	}, "UP");

	addShortcut(new AbstractAction("resetGap") {
	    private static final long serialVersionUID = 1L;

	    @Override
	    public void actionPerformed(ActionEvent e) {
		toUnzipGap.set(0);
		new BackgroundRefreshName().execute();
	    }
	}, "ESCAPE");

	addShortcut(new AbstractAction("deleteFile") {
	    private static final long serialVersionUID = 1L;

	    @Override
	    public void actionPerformed(ActionEvent e) {
		Optional<File> toDelete = unzipper.findLatestBackup(toUnzipGap.get());
		toDelete.ifPresent(f -> {
		    int answer = JOptionPane.showConfirmDialog(dialog,
			    "Soll dieses Backup wirklich gelöscht werden:\n" + f.getAbsolutePath(),
			    "Löschen bestätigen", JOptionPane.YES_NO_OPTION);
		    if (JOptionPane.YES_OPTION == answer) {
			try {
			    Files.delete(f.toPath());
			} catch (IOException e1) {
			}
			new BackgroundRefreshName().execute();
		    }
		});
	    }
	}, "DELETE");
    }

    private void addShortcut(Action incrementGap, String key) {
	InputMap inputMap = nameUi.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
	ActionMap actionMap = nameUi.getActionMap();

	inputMap.put(KeyStroke.getKeyStroke(key), incrementGap.getValue(Action.NAME));
	actionMap.put(incrementGap.getValue(Action.NAME), incrementGap);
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

	    Optional<File> findLatestBackup = unzipper.findLatestBackup(toUnzipGap.get());
	    if (findLatestBackup.isPresent()) {
		if (toUnzipGap.get() == 0) {
		    nameUi.setText(findLatestBackup.get().getName());
		} else {
		    nameUi.setText(findLatestBackup.get().getName() + " (-" + toUnzipGap.get() + ")");
		}
	    }

	    return null;
	}

    }

    class BackgroundUnzip extends SwingWorker<Void, String> implements ProgressListener {

	@Override
	protected Void doInBackground() throws Exception {
	    unzipper.addProgressListener(this);
	    unzipper.doReplace(toUnzipGap.get());
	    return null;
	}

	@Override
	protected void done() {
	    super.done();
	    background.set(null);
	}

	@Override
	public void started(String name, int max) {
	    if (toUnzipGap.get() == 0) {
		nameUi.setText(name);
	    } else {
		nameUi.setText(name + " (-" + toUnzipGap.get() + ")");
	    }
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
