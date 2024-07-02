package de.kreth.minecraft.filetool.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import de.kreth.minecraft.filetool.BackgroundUnzip;
import de.kreth.minecraft.filetool.Messages;
import de.kreth.minecraft.filetool.MinecraftDataProfile;
import de.kreth.minecraft.filetool.ReplaceSaveWithLatestBackupZip;
import de.kreth.minecraft.filetool.ReplaceSaveWithLatestBackupZip.ProgressListener;

public class ReplaceSaveWithLatestBackupZipUI {

	private final ReplaceSaveWithLatestBackupZip unzipper;
	private final AtomicInteger toUnzipGap = new AtomicInteger();

	private final JFrame dialog;	
	private final JLabel nameUi;
	private final JLabel progressText;
	
	private final JButton startReplacement;
	private final JProgressBar progress;
	
	private final JMenuBar menuBar;
	
	private final AtomicReference<BackgroundUnzip> background = new AtomicReference<>();
	private final Timer timer = new Timer("NameUpdater"); //$NON-NLS-1$

	public ReplaceSaveWithLatestBackupZipUI(ReplaceSaveWithLatestBackupZip unzipper) {
		this.dialog = new JFrame();
		
		this.dialog.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		this.dialog.setPreferredSize(new Dimension(500, 200));

		this.menuBar = new JMenuBar();
		this.nameUi = new JLabel();
		this.progress = new JProgressBar();
		this.progressText = new JLabel();
		this.startReplacement = new JButton(Messages.getString("ReplaceSaveWithLatestBackupZipUI.cmd.execute.restore.backup")); //$NON-NLS-1$

		this.unzipper = unzipper;
		this.unzipper.addProgressListener(new ReplaceBackgroundProgressListener());
		
		initUi();
		initKeyBinding();
		updateProfileMenu();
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

	private void updateProfileMenu() {
		List<MinecraftDataProfile> profiles = unzipper.getProfiles();
		menuBar.removeAll();
		if (profiles.size()<5) {
			for (MinecraftDataProfile p : profiles) {
				JButton profileButton = new JButton(p.name());
				profileButton.addActionListener(e -> changeProfile(p));
				menuBar.add(profileButton);
				if (p.equals(unzipper.getCurrentProfile())) {
					profileButton.setBackground(new Color(51, 204, 255));
				}
			}
			menuBar.add(new JSeparator(SwingConstants.VERTICAL));
			JButton addButton = new JButton(Messages.getString("ReplaceSaveWithLatestBackupZipUI.cmd.create.profile.title")); //$NON-NLS-1$
			addButton.addActionListener(e -> createProfile());
			menuBar.add(addButton);
		} else {
			JMenu menu = new JMenu(unzipper.getCurrentProfile().name());
			menuBar.add(menu);
			for (MinecraftDataProfile profile : profiles) {
				JMenuItem item = new JMenuItem(profile.name());
				item.addActionListener(e -> changeProfile(profile));
				if (profile.equals(unzipper.getCurrentProfile())) {
					item.setBorder(BorderFactory.createLineBorder(Color.BLACK, 3));
				}
				menu.add(item);
			}
			
			menu.addSeparator();

			JMenuItem addButton = new JMenuItem(Messages.getString("ReplaceSaveWithLatestBackupZipUI.cmd.create.profile.title")); //$NON-NLS-1$
			addButton.addActionListener(e -> createProfile());
			menu.add(addButton);
		}
		menuBar.validate();
		menuBar.repaint();
		
	}

	private void changeProfile(MinecraftDataProfile profile) {
		unzipper.setSelectedProfile(profile);
		if (background.get() == null) {
			new BackgroundRefreshName().execute();
		}
		updateProfileMenu();
	}
	
	private void createProfile() {
		JFileChooser directoryChooser = new JFileChooser(Path.of(System.getProperty("user.home"), "AppData", "Roaming").toFile()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		
		directoryChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		directoryChooser.setMultiSelectionEnabled(false);
		int result = directoryChooser.showOpenDialog(dialog);
		if (JFileChooser.APPROVE_OPTION == result) {
			File selectedFile = directoryChooser.getSelectedFile();
			
			String name = JOptionPane.showInputDialog(dialog, Messages.getString("ReplaceSaveWithLatestBackupZipUI.dialog.profile.name.message.txt"), Messages.getString("ReplaceSaveWithLatestBackupZipUI.dialog.profile.name.title.txt"), JOptionPane.QUESTION_MESSAGE, null, null, selectedFile.getName()).toString(); //$NON-NLS-1$ //$NON-NLS-2$
			MinecraftDataProfile profile = MinecraftDataProfile.builder()
					.name(name)
					.path(selectedFile.toPath())
					.build();
			unzipper.addProfile(profile);
			updateProfileMenu();
		}
		
	}
	
	private void initKeyBinding() {

		addShortcut(new AbstractAction(Messages.getString("ReplaceSaveWithLatestBackupZipUI.shortcut.name.decrementGap")) { //$NON-NLS-1$
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				toUnzipGap.addAndGet(1);
				new BackgroundRefreshName().execute();
			}
		}, "DOWN"); //$NON-NLS-1$

		addShortcut(new AbstractAction(Messages.getString("ReplaceSaveWithLatestBackupZipUI.shortcut.name.incrementGap")) { //$NON-NLS-1$
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				if (toUnzipGap.get() > 0) {
					toUnzipGap.addAndGet(-1);
					new BackgroundRefreshName().execute();
				}
			}
		}, "UP"); //$NON-NLS-1$

		addShortcut(new AbstractAction(Messages.getString("ReplaceSaveWithLatestBackupZipUI.14")) { //$NON-NLS-1$
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				toUnzipGap.set(0);
				new BackgroundRefreshName().execute();
			}
		}, "ESCAPE"); //$NON-NLS-1$

		addShortcut(new AbstractAction(Messages.getString("ReplaceSaveWithLatestBackupZipUI.shortcut.name.deleteFile")) { //$NON-NLS-1$
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				Optional<File> toDelete = unzipper.findLatestBackup(toUnzipGap.get());
				toDelete.ifPresent(f -> {
					int answer = JOptionPane.showConfirmDialog(dialog,
							Messages.getString("ReplaceSaveWithLatestBackupZipUI.dialog.delete.backup.message.txt") + f.getAbsolutePath(), //$NON-NLS-1$
							Messages.getString("ReplaceSaveWithLatestBackupZipUI.dialog.delete.backup.title.txt"), JOptionPane.YES_NO_OPTION); //$NON-NLS-1$
					if (JOptionPane.YES_OPTION == answer) {
						try {
							Files.delete(f.toPath());
						} catch (IOException e1) {
						}
						new BackgroundRefreshName().execute();
					}
				});
			}
		}, "DELETE"); //$NON-NLS-1$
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
			int index = this.toUnzipGap.get();
			background.set(new BackgroundUnzip(index, unzipper));
			background.get().execute();
		}
	}

	private void initUi() {
		JPanel contentPane = new JPanel();
		contentPane.setLayout(new BoxLayout(contentPane, BoxLayout.PAGE_AXIS));
		JPanel line = new JPanel();
		line.add(new JLabel("Ersetze: ")); //$NON-NLS-1$
		line.add(nameUi);
		contentPane.add(line);
		contentPane.add(progressText);

		contentPane.add(new JScrollPane(progress));

		contentPane.add(startReplacement);

		dialog.setJMenuBar(menuBar);
		dialog.setContentPane(contentPane);
		dialog.getRootPane().setDefaultButton(startReplacement);
		dialog.pack();
	}

	public void start() {
		dialog.setVisible(true);
	}

	class BackgroundRefreshName extends SwingWorker<Void, Void> {

		@Override
		protected Void doInBackground() throws Exception {

			Optional<File> findLatestBackup = unzipper.findLatestBackup(toUnzipGap.get());
			if (findLatestBackup.isPresent()) {
				if (toUnzipGap.get() == 0) {
					nameUi.setText(findLatestBackup.get().getName());
				} else {
					nameUi.setText(findLatestBackup.get().getName() + " (-" + toUnzipGap.get() + ")"); //$NON-NLS-1$ //$NON-NLS-2$
				}
			}

			return null;
		}

	}

	class ReplaceBackgroundProgressListener  implements ProgressListener {

		@Override
		public void started(String name, int max) {
			if (toUnzipGap.get() == 0) {
				nameUi.setText(name);
			} else {
				nameUi.setText(name + " (-" + toUnzipGap.get() + ")");
			}
			progress.setMinimum(0);
			progress.setMaximum(max);
			progress.setValue(0);
		}

		@Override
		public void progressFor(String name, int progress) {
			ReplaceSaveWithLatestBackupZipUI.this.progress.setValue(progress);
			int maximum = ReplaceSaveWithLatestBackupZipUI.this.progress.getMaximum();
			progressText.setText(progress + "/" + maximum + ": " + name);
		}

		@Override
		public void finished(String name) {
			progress.setValue(progress.getMaximum());
			background.set(null);
			startReplacement.setEnabled(true);
			progressText.setText("Abgeschlossen.");
		}

		@Override
		public void finished(String name, Exception e) {
			progress.setValue(0);
			background.set(null);
			nameUi.setText("Fehler bei " + name + ": " + e.toString());
			startReplacement.setEnabled(true);
		}

	}
	
}
