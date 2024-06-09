package de.kreth.minecraft.filetool;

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

public class ReplaceSaveWithLatestBackupZipUI {

	private final JFrame dialog;
	final ReplaceSaveWithLatestBackupZip unzipper;
	final JLabel nameUi;
	final JLabel progressText;
	final JButton startReplacement;
	final JProgressBar progress;
	private final JMenuBar menuBar;
	final AtomicReference<BackgroundUnzip> background = new AtomicReference<>();
	private final Timer timer = new Timer("NameUpdater");
	final AtomicInteger toUnzipGap = new AtomicInteger();

	public ReplaceSaveWithLatestBackupZipUI(ReplaceSaveWithLatestBackupZip unzipper) {
		this.dialog = new JFrame();
		this.dialog.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		this.dialog.setPreferredSize(new Dimension(500, 200));

		this.menuBar = new JMenuBar();
		this.nameUi = new JLabel();
		this.progress = new JProgressBar();
		this.progressText = new JLabel();
		this.startReplacement = new JButton("Restore Backup");

		this.unzipper = unzipper;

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
			JButton addButton = new JButton("Neues Profil");
			addButton.addActionListener(e -> createProfile());
			menuBar.add(addButton);
		} else {
			JMenu menu = new JMenu("File");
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

			JMenuItem addButton = new JMenuItem("Neues Profil");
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
		JFileChooser directoryChooser = new JFileChooser(Path.of(System.getProperty("user.home"), "AppData", "Roaming").toFile());
		
		directoryChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		directoryChooser.setMultiSelectionEnabled(false);
		int result = directoryChooser.showOpenDialog(dialog);
		if (JFileChooser.APPROVE_OPTION == result) {
			File selectedFile = directoryChooser.getSelectedFile();
			
			String name = JOptionPane.showInputDialog(dialog, "Geben Sie einen Namen für das profil ein:", "ProfilName", JOptionPane.QUESTION_MESSAGE, null, null, selectedFile.getName()).toString();
			MinecraftDataProfile profile = MinecraftDataProfile.builder()
					.name(name)
					.path(selectedFile.toPath())
					.build();
			unzipper.addProfile(profile);
			updateProfileMenu();
		}
		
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
			background.set(new BackgroundUnzip(this));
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

		dialog.setJMenuBar(menuBar);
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

	public void start() {
		dialog.setVisible(true);
	}
}
