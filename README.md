# MinecraftFiletool

> Schnelle Wiederherstellung von Minecraft-Welten aus ZIP-Backups.

**Vorschlag für die GitHub-Repository-Beschreibung:**

> Desktop-Tool zur schnellen Wiederherstellung von Minecraft-Welten aus dem neuesten ZIP-Backup – mit Profilverwaltung, Fortschrittsanzeige und Auswahl älterer Backups.

## Überblick

`MinecraftFiletool` ist eine kleine Java-Swing-Anwendung für Windows, mit der sich Minecraft-Backups schnell zurückspielen lassen. Das Programm durchsucht das konfigurierte Minecraft-Profil nach ZIP-Dateien im Verzeichnis `backups`, sortiert diese nach Änderungszeitpunkt und stellt das ausgewählte Backup wieder her.

Die Anwendung ist besonders praktisch, wenn nach einem fehlgeschlagenen Experiment, einem Mod-Konflikt oder einer beschädigten Welt schnell zu einem früheren Spielstand zurückgekehrt werden soll.

## Funktionen

- Auswahl des neuesten Backups beim Start
- Auswahl älterer Backups über die Pfeiltasten
- Wiederherstellung der ausgewählten Welt per Schaltfläche
- Fortschrittsanzeige beim Löschen und Entpacken
- Löschen einzelner Backup-Dateien nach Bestätigung
- Verwaltung mehrerer Minecraft-Profile, zum Beispiel für unterschiedliche Installationen oder Modpacks
- Persistente Profileinstellungen im Benutzerverzeichnis
- Schutz vor sogenannten Zip-Slip-Pfaden beim Entpacken
- Hintergrundverarbeitung, damit die Swing-Oberfläche während der Wiederherstellung reagiert

## Voraussetzungen

- Java Development Kit (JDK) 17 oder neuer
- Maven 3.8 oder neuer für den Build
- Ein Minecraft-Profil mit einem `backups`-Verzeichnis und ZIP-Backups

Das Programm selbst ist eine Desktop-Anwendung mit grafischer Oberfläche. Eine Kommandozeilenschnittstelle ist derzeit nicht vorhanden.

## Installation und Start

### Fertiges JAR verwenden

Nach einem Build liegt das ausführbare JAR mit Abhängigkeiten unter `target/MinecraftFiletool.jar`:

```powershell
java -jar target\MinecraftFiletool.jar
```

### Aus dem Quellcode bauen

Im Projektverzeichnis ausführen:

```powershell
mvn clean package
```

Anschließend starten:

```powershell
java -jar target\MinecraftFiletool.jar
```

Das Maven-Assembly-Plugin erstellt dabei ein JAR, das die benötigten Laufzeitabhängigkeiten bereits enthält.

## Verwendung

1. Minecraft und gegebenenfalls den Minecraft Launcher beenden, damit keine Dateien der Welt mehr geöffnet sind.
2. `MinecraftFiletool.jar` starten.
3. Das Programm zeigt das aktuell ausgewählte Minecraft-Profil und das neueste gefundene ZIP-Backup an.
4. Mit **Wiederherstellen** wird das angezeigte Backup zurückgespielt.
5. Vorherige Backups können mit den Pfeiltasten ausgewählt werden.
6. Über die Profil-Schaltflächen beziehungsweise das Profilmenü lässt sich ein anderes Minecraft-Verzeichnis auswählen.

### Tastatursteuerung

| Taste | Funktion |
|---|---|
| `Pfeil nach unten` | Ein älteres Backup auswählen |
| `Pfeil nach oben` | Wieder ein neueres Backup auswählen |
| `Esc` | Auswahl auf das neueste Backup zurücksetzen |
| `Entf` | Ausgewähltes Backup nach Rückfrage löschen |

Die Anzeige `(-n)` kennzeichnet, dass das `n`-te ältere Backup ausgewählt ist.

## Verzeichnisstruktur

Für ein Profil wird standardmäßig folgende Struktur erwartet:

```text
<.minecraft-Profil>\
├── backups\
│   ├── <backup-1>.zip
│   └── <backup-2>.zip
└── saves\
    └── <welt>\
```

Unter Windows wird beim ersten Start standardmäßig dieses Profil verwendet:

```text
%USERPROFILE%\AppData\Roaming\.minecraft
```

Ein alternatives Profil kann über **Neues Profil** angelegt werden. Der Pfad und der Profilname dürfen kein Komma enthalten, da die Profile derzeit in einer einfachen CSV-ähnlichen Textdatei gespeichert werden.

## Was bei einer Wiederherstellung passiert

Beim Wiederherstellen führt das Programm im Wesentlichen diese Schritte aus:

1. Das ausgewählte ZIP-Backup wird aus `<Profil>\backups` bestimmt.
2. Der Name der Zielwelt wird aus dem Backup-Dateinamen abgeleitet.
3. Eine bereits vorhandene Zielwelt unter `<Profil>\saves` wird vollständig gelöscht.
4. Der Inhalt des ZIP-Archivs wird in das `saves`-Verzeichnis entpackt.
5. Der Fortschritt wird in der Oberfläche angezeigt.

### Wichtiger Sicherheitshinweis

Die Wiederherstellung ist **destruktiv**: Eine vorhandene Zielwelt wird vor dem Entpacken ohne zusätzliche Sicherung durch das Tool gelöscht. Vor dem ersten Einsatz sollte daher ein unabhängiges Backup der aktuellen Welt angelegt werden. Minecraft und alle Programme, die auf die Welt zugreifen, müssen währenddessen geschlossen sein.

Das Tool verwendet ZIP-Dateien, deren Dateiname dem vom Minecraft-Backup erwarteten Aufbau entspricht. Der Weltname wird aus dem Dateinamen nach dem Zeitstempel-Präfix abgeleitet. Bei manuell umbenannten oder ungewöhnlich aufgebauten ZIP-Dateien sollte die Wiederherstellung zunächst mit einer Kopie des Profils getestet werden.

## Profileinstellungen

Die Profile werden in folgender Datei gespeichert:

```text
%USERPROFILE%\minecraft.filetool.settings.txt
```

Jede Profilzeile enthält Namen und Pfad. Die letzte Zeile enthält das zuletzt ausgewählte Profil. Die Datei sollte nicht während der laufenden Anwendung manuell verändert werden.

## Technischer Überblick

- Sprache: Java
- Zielversion: Java 17
- Oberfläche: Swing
- Build: Maven
- Archivverarbeitung: Java `ZipFile`/`ZipInputStream`
- Zusätzliche Bibliotheken: Apache Commons IO, Apache Commons CLI, Apache Commons Lang, SLF4J und Lombok
- Einstiegspunkt: `de.kreth.minecraft.filetool.FileToolApplication`

Die eigentliche Wiederherstellung ist in `ReplaceSaveWithLatestBackupZip` gekapselt. Das Entpacken erfolgt im Hintergrund über `SwingWorker`, während `FileUnzipper` die ZIP-Einträge verarbeitet und den Fortschritt meldet.

## Entwicklung

Quellcode kompilieren und Tests ausführen:

```powershell
mvn clean test
```

Das Projekt enthält aktuell keine eigene Test-Suite für die Wiederherstellungslogik. Änderungen an Backup-Auswahl, Dateinamenverarbeitung und Entpacken sollten deshalb besonders mit einer Kopie eines echten Minecraft-Profils geprüft werden.

## Lizenz

Das Projekt enthält eine Apache-License-2.0-Angabe im Maven-Projekt. Für die vollständigen Lizenzbedingungen siehe `pom.xml` beziehungsweise die Lizenzdatei des Repositorys.
