package de.qstudios.underground_server.emu.usr;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Scanner;
import de.qstudios.underground_server.emu.util.API;
import io.netty.channel.Channel;

public class Userverwaltung {
    private final Channel ctx;
    private final String version;
    private final String filename;

    // WICHTIG: Die Liste ist statisch, damit alle Client-Threads
    // auf dieselben Daten im RAM zugreifen.
    public static List<User> userlist = new LinkedList<>();

    public Userverwaltung() {
        // Holen der Instanzdaten erst beim Erstellen des Objekts
        this.ctx = API.getInstance().getOutput();
        this.version = API.getInstance().getVERSION();

        // Pfad dynamisch zusammenbauen
        String userHome = System.getProperty("user.home");
        this.filename = userHome + File.separator + "F&F-Apps"
                + File.separator + "US" + File.separator + "stable" + File.separator + "resources"
                + File.separator + "usr" + File.separator + "accounts-version-" + version + ".usdb";

        initFolder();
    }

    /**
     * Erstellt die notwendigen Ordnerstrukturen, falls nicht vorhanden.
     */
    private void initFolder() {
        File dbFile = new File(filename);
        File ordner = dbFile.getParentFile();
        if (ordner != null && !ordner.exists()) {
            if (ordner.mkdirs()) {
                System.out.println("[Userverwaltung] Verzeichnis erstellt: " + ordner.getAbsolutePath());
            } else {
                API.getInstance().getLogger().error("[Userverwaltung] Konnte Verzeichnis nicht erstellen!");
            }
        }
    }

    public User neuerUser(String username, String userpswrt, String realname) {
        API.getInstance().getLogger()
                .info("[Userverwaltung] Neuer User: " + username + " Passw: " + userpswrt + " Realname: " + realname);
        User user = new User(username, userpswrt, realname);
        synchronized (userlist) {
            userlist.add(user);
        }
        return user;
    }

    public boolean userExistiert(String nutzername, String passwort) {
                API.getInstance().getLogger()
                .info("[Userverwaltung] Alle Benutzer: " + userlist.stream()
                        .map(User::getUsername)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("Keine Benutzer"));
        API.getInstance().getLogger()
                .info("[Userverwaltung] Überprüfe Existenz von User: " + nutzername + " Passw: " + passwort);
        synchronized (userlist) {
            boolean exists = userlist.stream()
                    .anyMatch(u -> u.getUsername().equalsIgnoreCase(nutzername)
                            && u.getPasswd().equals(passwort));
            API.getInstance().getLogger().info("[Userverwaltung] Existiert: " + exists);
            return exists;
        }
    }

    public User usersuchen(String nutzername, String passwort) {
        API.getInstance().getLogger()
                .info("[Userverwaltung] Alle Benutzer: " + userlist.stream()
                        .map(User::getUsername)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("Keine Benutzer"));
        API.getInstance().getLogger().info("[Userverwaltung] Suche nach User: " + nutzername + " Passw: " + passwort);
        synchronized (userlist) {
            return userlist.stream()
                    .filter(u -> u.getUsername().equalsIgnoreCase(nutzername)
                            && u.getPasswd().equals(passwort))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * Lädt alle Accounts aus der .usdb Datei in die Liste.
     */
    public void liesAccounts() {
        File dbFile = new File(filename);
        if (!dbFile.exists()) {
            API.getInstance().getLogger().info("[Userverwaltung] Keine Datenbankdatei gefunden. Starte leer.");
            return;
        }

        // Überprüfe auf alte Versionen im Ordner (rein informativ)
        checkOldVersions(dbFile.getParentFile());

        synchronized (userlist) {
            userlist.clear();
            try (Scanner scan = new Scanner(dbFile)) {
                while (scan.hasNextLine()) {
                    String line = scan.nextLine().trim();
                    if (line.isEmpty())
                        continue;

                    String[] infos = line.split("\t");
                    if (infos.length >= 3) {
                        userlist.add(new User(infos[0], infos[1], infos[2]));
                    }
                }
                API.getInstance().getLogger().info("[Userverwaltung] " + userlist.size() + " Accounts geladen.");
            } catch (Exception e) {
                ctx.writeAndFlush("Es gab ein Problem beim Einlesen der bekannten User!\n");
                e.printStackTrace();
            }
        }
    }

    /**
     * Speichert die aktuelle Liste zurück in die Datei.
     */
    public void schreibeAccounts() {
        API.getInstance().getLogger().info("[Userverwaltung] Speichere " + userlist.size() + " Accounts in " + new File(filename).getAbsolutePath());
        synchronized (userlist) {
            try (FileWriter writer = new FileWriter(filename)) {
                for (User u : userlist) {
                    u.setRealname(u.getRealname().trim());
                    writer.write(u.getUsername() + "\t" + u.getPasswd() + "\t" + u.getRealname() + "\n");
                }
            } catch (IOException e) {
                ctx.writeAndFlush("Kritischer Fehler beim Speichern der Accounts!\n");
                e.printStackTrace();
            }
        }
    }

    private void checkOldVersions(File ordner) {
        File[] dateien = ordner
                .listFiles((dir, name) -> name.startsWith("accounts-version-") && name.endsWith(".usdb"));

        if (dateien != null && dateien.length > 1) {
            ctx.writeAndFlush("Achtung! Alte Accounts gefunden, möglicherweise inkompatibel!\n");
        }
    }
}