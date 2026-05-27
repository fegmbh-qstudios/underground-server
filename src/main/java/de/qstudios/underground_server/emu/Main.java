package de.qstudios.underground_server.emu;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import org.slf4j.*;
import org.slf4j.event.Level;
import com.google.gson.GsonBuilder;
import de.qstudios.underground_server.emu.core.Firma;
import de.qstudios.extmgr.ExtManager;
import de.qstudios.extmgr.ExtensionJson;
import de.qstudios.underground_server.ModLauncher;
import de.qstudios.underground.dev.Bahnhof;
import de.qstudios.underground.dev.BaseShopActionHandler;
import de.qstudios.underground_server.emu.util.Credits;
import de.qstudios.underground.dev.GenericShopActionHandler;
import de.qstudios.underground.dev.ShopItem;
import de.qstudios.underground.dev.ShopItemRegistry;
import de.qstudios.underground_server.emu.util.ShopV3;
import de.qstudios.underground_server.emu.sg.SaveGame;
import de.qstudios.underground_server.emu.sg.SaveGameAssistant;
import de.qstudios.underground_server.emu.sg.ZonedDateTimeAdapter;
import de.qstudios.underground_server.emu.usr.User;
import de.qstudios.underground_server.emu.usr.Userverwaltung;
import de.qstudios.underground_server.emu.util.API;
import de.qstudios.underground_server.emu.util.Downloader;
import de.qstudios.underground_server.emu.util.Eula;
import de.qstudios.underground_server.emu.util.Event;
import de.qstudios.underground_server.emu.util.EventManager;
import de.qstudios.underground_server.emu.util.Language;
import de.qstudios.underground_server.emu.util.Statistics;
import de.qstudios.underground_server.emu.util.Strecke;
import de.qstudios.underground_server.emu.util.Zug;
import io.netty.channel.Channel;
import de.qstudios.underground_server.emu.util.Language.Lang;

/**
 * Hauptklasse des Underground-Simulators.
 * 
 * Diese Klasse steuert den gesamten Spielablauf, einschließlich:
 * <ul>
 * <li>Starten des Spiels und Initialisierung</li>
 * <li>Benutzeranmeldung und -erstellung</li>
 * <li>Simulationsrunden</li>
 * <li>Speichern und Laden von Spielständen</li>
 * </ul>
 * 
 * VERSION: {@value #VERSION}
 * 
 * @author
 *         QuatschStudios Team (FeGmbH et al.)
 */
public class Main {
    /** Autosavet das aktuelle Spiel usw. */
    public SaveGame current;
    // public JexeServer server = new JexeServer(2119);

    /** Für Logging z.B. Neuer User. */
    public final Logger logger = LoggerFactory.getLogger(Main.class);

    /** Standardwert für aktive Sitzplätze. */
    public int aktiveSitzeDefault = 0;

    /** Standard-Fahrerlohn in Euro. */
    public int fahrerlohnDefault = 25;

    /** Standard-Ausgabewert. */
    public int kosten2Default = 0;

    /** Standard-Einnahmewert. */
    public int einnahmen2Default = 1;
    /** Standardwert für aktive Popularität. */
    public int aktivePopDefault = 0;

    /** Standard-Fahrpreis pro Passagier. */
    public int fahrpreisDefault = 1;

    /** Standardanzahl an Runden. */
    public int rundenDefault = 10;

    /** Verwaltung aller Benutzerkonten. */
    public Userverwaltung user;

    /** Der aktuell eingeloggte Benutzer. null: kein Benutzer eingeloggt */
    public User userobj;

    /** SpielVERSIONsnummer. */
    public final String VERSION = "v0.5.2-alpha.dev-SNAPSHOT";

    /** Aktuelle Firma des Spielers. */
    public Firma firma;

    /** Zufallswert, der im Spiel generiert wird. */
    public int randomausgespucktezahl;

    /** Aktuelle Zeit in Berlin. */
    public ZonedDateTime jetzt = ZonedDateTime.now(ZoneId.systemDefault());

    /** Datumsformatierer. */
    public DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.YYYY z");

    /** Formatierte Zeitangabe. */
    public String formatiert = jetzt.format(formatter);

    /** Geladene Erweiterung (Extension). */
    public ExtManager extMgr = new ExtManager();

    /** Eindeutige ID für die aktuelle Spielsession. */
    public String uuidStart;

    /** Debug-Modus-Status. */
    public Boolean debug = false;

    /** API-Instanz für Simulation. */
    public API api;
    /** Musikmodus (0 = aus, 1 = MP3, 2 = WAV). */
    private int music = 0;
    // Savegame-relevante Felder -----------------------------
    /** Liste der aktuel der Firma im besitz befindlichen Züge. */
    public List<Zug> aktiveZuege;
    /** Objekt zur Eventgenerierung */
    public EventManager eventManager;
    /**
     * Objekt zur Speicherung von Rundenereignissen. Wird bei neuer Runde
     * überschrieben.
     */
    public Event k;
    /**
     * Objekt zum speichern des Aktienkurses.
     * 
     * @deprecated
     */
    @Deprecated
    public String aktienkurs = "0";
    /**
     * Objekt zum speichern, ob der Aktienkurs aktiv ist oder nicht.
     * <i>mir ist bewusst, dass man auch einfach einen Boolean benutzen kann. NA
     * UND?</i>
     * 
     * @deprecated
     */
    @Deprecated
    public int aktienkursja = 1;
    /** Aktueller Rundenwert. */
    public int i = 0;
    /**
     * Aktuell nutzbare und benutzte Sitze.
     */
    public int aktiveSitze = 0;
    /**
     * Wert für den Fahrerlohn. Standard:
     * 25
     */
    public int fahrerlohn = 25;
    /** Wert zur internen Kostenerrechnung. */
    public int kosten2 = 0;
    /** Wert zur internen Einnahmenerrechnung. */
    public int einnahmen2 = 0;
    /**
     * Aktuell fahrende Leute auf allen Strecken addiert. <i>firma.getStrecke() gibt
     * eine List<Strecke> zurück. dort .getPop() ergibt diesen Wert.</i>
     */
    public int aktivePop = 0;
    /** Thread zum Abspielen von Musik. {@link Main#music Siehe hier} */
    private Thread soundThread;
    /** Gibt an, ob das Radio aktiviert ist. */
    public boolean radio = false;
    public boolean baldiMode = false;
    // In deiner Main Klasse (wo startGame drin ist):
    private PipedOutputStream pipeWriter;
    private PipedInputStream pipeReader;
    public Channel ctx;

    public enum ConnectionState {
        HANDSHAKE,
        LOGIN,
        PLAYING
    }

    private ConnectionState state = ConnectionState.HANDSHAKE; // Startzustand
    public String userLang = "de_DE"; // Standard

    public ConnectionState getState() {
        return state;
    }

    public void setState(ConnectionState state) {
        this.state = state;
    }

    // In deiner Main.java (emu)
    private final LinkedBlockingQueue<String> inputQueue = new LinkedBlockingQueue<>();

    public void handleNetworkInput(String msg) {
        inputQueue.add(msg); // Netty-Thread füllt die Queue
    }

    private String getValidInput() {
        String input = "";
        // Wir loopen so lange, bis wir etwas bekommen, das NICHT leer ist
        while (input.isEmpty()) {
            try {
                // Hole die Nachricht aus der Queue (blockiert, bis etwas da ist)
                input = inputQueue.take().trim();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "exit";
            }
        }
        return input;
    }

    public String nextInput() {
        try {
            String input = inputQueue.take();

            if (input == null)
                return "";

            // Wenn die Nachricht auf \n endet, entfernen wir nur das LETZTE Zeichen.
            // Das bewahrt doppelte Newlines innerhalb der Nachricht (\n\n -> \n).
            if (input.endsWith("\n")) {
                input = input.substring(0, input.length() - 1);
            }

            // Optional: Falls Windows-Clients \r\n senden
            if (input.endsWith("\r")) {
                input = input.substring(0, input.length() - 1);
            }

            return input;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Best Practice: Interrupt Status wiederherstellen
            return "";
        }
    }

    /**
     * Einstiegspunkt des Underground-Simulators.
     * 
     * @param args Startparameter, z. B. "debug" oder "sound1"
     * @throws Exception falls waehrend Initialisierung, Laden oder Spielstart ein
     *                   Fehler auftritt
     */
    @SuppressWarnings({ "static-access" })
    public void startGame(String[] args, Channel os) throws Exception {
        this.ctx = os;
        user = new Userverwaltung();
        aktiveZuege = new LinkedList<>();
        eventManager = new EventManager();
        System.setProperty("org.slf4j.impl.SimpleLogger.DEFAULT_LOG_LEVEL_KEY", "Warn");
        ShopItemRegistry.register(new ShopItem("fahrer", "Fahrer", 600.00, "addFahrer", "?", 0));
        ShopItemRegistry.register(new ShopItem("zug120", "Zug (120 Sitze)", 5000.00, "addZug120", "?", 0));
        ShopItemRegistry.register(new ShopItem("zug240", "Zug (240 Sitze)", 10000.00, "addZug240", "?", 0));
        ShopItemRegistry
                .register(new ShopItem("strecke", "Strecke (10 Haltestellen)", 200000.00, "addStrecke", "?", 0));
        ShopItemRegistry.registerHandler(new BaseShopActionHandler());
        ModLauncher.launchAllModsJSON("onEnable");
        ShopItemRegistry.registerHandler(new GenericShopActionHandler());
        File tmp = new File(
                System.getProperty("user.home") + File.separator + "FnF-Apps" + File.separator + "US" + File.separator
                        + "stable" + File.separator + "resources" + File.separator + "events.json");
        if (!tmp.exists()) {
            Files.write(tmp.toPath(),
                    Downloader.download(new URI("https://us-data.deepslatesmp.de/events.json").toURL()),
                    StandardOpenOption.CREATE);
        }
        /*
         * new Thread(()-> {while (true) {
         * String input = nextInput();
         * 
         * if (input.startsWith("/")) {
         * try {
         * dispatcher.execute(input.substring(1), source);
         * } catch (CommandSyntaxException e) {
         * e.printStackTrace();
         * }
         * continue;
         * }
         * 
         * // normales Spiel-Handling
         * }}).start();
         */

        logger.atLevel(Level.WARN);
        File f = new File(System.getProperty("user.home") + File.separator + "FnF-Apps" + File.separator + "US"
                + File.separator + "stable");
        File f2 = new File(System.getProperty("user.home") + File.separator + ".config" + File.separator + "us"
                + File.separator + "bin");
        System.setProperty("US_VERSION", VERSION);
        // EnvironmentSetup.main();
        // EnvironmentSetup.createDesktopFile();
        // EnvironmentSetup.createBashScript();
        if (!f.exists()) {
            f.mkdirs();
        }
        if (!f2.exists()) {
            f2.mkdirs();
        }
        checkEula();
        for (String str : args) {
            if (str.equalsIgnoreCase("radio-off")) {
                radio = false;
            }
        }
        /*
         * Thread radioThread =
         * Thread.ofVirtual().start(() -> {
         * Radio.startRadio();
         * });
         */
        // checkUpdates(VERSION);

        /*
         * server.start();
         * new Timer().scheduleAtFixedRate(new TimerTask() {
         * 
         * @Override
         * public void run() {
         * server.send("PING:MyGame");
         * }
         * }, 0, 1000);
         */
        boolean disableAutoLangDetect = false;
        for (String s : args) {
            logger.info("Argument übergeben: " + s);
            if (s.equals("--debig")) {
                ctx.writeAndFlush("Debug fast aktiviert... fast 😏");
            }
            if (s.equals("--lang=ger")) {
                ctx.writeAndFlush("Sprache erkannt: Deutsch (aber falsch geschrieben 👀)");
            }
            if (s.equals("--enable-debug")) {
                debug = true;
            } else if (s.equals("--enableDebug")) {
                ctx.writeAndFlush("Java-Style erkannt… aber nope 😄");
            }
            ctx.writeAndFlush(s + " wurde als Argument übergeben.");
            if (s.contains("debug")) {
                debug = true;
                ctx.writeAndFlush("\u001B[31m Debug-Modus aktiviert!\u001B[0m");
            } else {
                debug = false;
            }
            if (s.contains("sound")) {
                if (s.contains("0")) {
                    music = 0;
                } else if (s.contains("1")) {
                    music = 1;
                } else if (s.contains("2")) {
                    music = 2;
                } else {
                    music = 0;
                }
            }
            if (s.equalsIgnoreCase("-launcher")) {
                Launcher.main(args);
                System.exit(0);
            }
            if (s.equals("--enableForeground=true")) {
                ctx.writeAndFlush("        ##        ");
                ctx.writeAndFlush("       ###        ");
                ctx.writeAndFlush("      ####        ");
                ctx.writeAndFlush("     ## ##        ");
                ctx.writeAndFlush("    ##  ##        ");
                ctx.writeAndFlush("   ##   ##        ");
                ctx.writeAndFlush("  ###########     ");
                ctx.writeAndFlush("         ##       ");
                ctx.writeAndFlush("         ##       ");
                ctx.writeAndFlush("         ##       ");
                ctx.writeAndFlush("         ##       ");
                System.exit(0);
            }
            if (s.equals("--disableAutoLangDetect") || s.equals("--disableAutoLangDetection")) {
                disableAutoLangDetect = true;
                // Do nothing, this is just to prevent auto language detection
            }
            if (s.startsWith("--lang=")) {
                IO.println("Sprachoption erkannt: " + s);
                String langCode = s.substring("--lang=".length()).toLowerCase();
                switch (langCode) {
                    case "de" -> Language.loadLang(Lang.DE);
                    case "fr" -> Language.loadLang(Lang.FR);
                    case "en" -> Language.loadLang(Lang.EN);
                    default -> {
                        ctx.writeAndFlush("Unsupported language code: " + langCode);
                        System.exit(1);
                    }
                }
                IO.println("Config -> debug=" + debug + ", lang=" + langCode + ", autoLangDetect="
                        + !disableAutoLangDetect);
            }
        }
        if (music == 1) {

            // soundThread = PlayerMP3.newSoundThread("sound.mp3");
            if (soundThread != null)
                soundThread.start();
        } else if (music == 2) {
            // PlayerWAV.newSoundThread("sound.wav");
        }
        uuidStart = UUID.randomUUID().toString();
        // try{
        int aktienkursja = 1;
        try {
            // ModManager.readMods();
        } catch (Exception e1) {
            e1.printStackTrace();
        }

        // ctx.writeAndFlush("Als XML geladene Mods:");
        // for (Mod m : ModManager.mods) {
        // ctx.writeAndFlush("Mod geladen: " + m.name + " erstellt von " + m.author + "
        // (" + m.VERSION + ")");
        // }

        if (!disableAutoLangDetect) {
            String lang = Locale.getDefault().getLanguage();

            switch (lang) {
                case "de" -> Language.loadLang(Lang.DE);
                case "fr" -> Language.loadLang(Lang.FR);
                default -> Language.loadLang(Lang.EN);
            }
        }
        ctx.writeAndFlush("|parse:loaded_extensions_header|\n");

        List<ExtensionJson> extensions = extMgr.get(extMgr.getModsDir());
        if (extensions != null) {
            for (ExtensionJson extensionJson : extensions) {
                if (extensionJson != null) {
                    ctx.writeAndFlush("|parse:extension_loaded|" +
                            extensionJson.getName()
                            + "|parse:extension_by|" + extensionJson.getAuthor() +
                            "|parse:extension_version|" + extensionJson.getVersion() + "\n");
                } else {
                    // Dieser Teil wird ausgeführt, wenn ein Element in der Liste null ist
                    ctx.writeAndFlush("|parse:extension_load_error|\n");
                }
            } // Ende der for-Schleife
        } else {
            // Dieser Teil wird ausgeführt, wenn die ganze Liste 'extensions' null ist
            ctx.writeAndFlush("Keine Extensions gefunden oder Verzeichnis leer.\n");
        }
        ctx.writeAndFlush(
                "|parse:welcome1|" + VERSION + "|parse:welcome2|" + java.time.Year.now() + "|parse:welcome3|");

        Scanner scan = new Scanner(pipeReader);
        user.liesAccounts();
        ModLauncher.launchAllModsJSON("onLaunch");

        if (debug) {
            ctx.writeAndFlush("|parse:debug_time| " + formatiert + "\n");
            ctx.writeAndFlush("|parse:debug_game_id| " + uuidStart + "\n");
        }

        // --- AB HIER DIE KORREKTUR ---

        boolean loggedIn = false; // Wir merken uns, ob der Login geklappt hat

        while (!loggedIn) {
            ctx.writeAndFlush("|parse:create_account_prompt|\n");
            String wahl = nextInput().trim(); // Hier warten wir auf die Eingabe des Spielers

            switch (wahl) {
                case "l", "L" -> {
                    ctx.writeAndFlush("Choose between: DE, FR, EN\n");
                    String langChoice = nextInput().trim().toLowerCase();
                    switch (langChoice) {
                        case "de" -> Language.loadLang(Lang.DE);
                        case "fr" -> Language.loadLang(Lang.FR);
                        default -> Language.loadLang(Lang.EN);
                    }
                    // Danach springt er dank der Schleife automatisch wieder zur Auswahl
                }

                case "a", "A" -> {
                    ctx.writeAndFlush("|parse:account_choice_create|\n");
                    String username = nextInput().trim();
                    File userFile = new File(System.getProperty("user.home") + File.separator + ".config" +
                            File.separator + "us" + File.separator + username + ".json");

                    if (userFile.exists()) {
                        ctx.writeAndFlush("|parse:account_exists_warning|\n");
                    } else {
                        ctx.writeAndFlush("|parse:password_prompt|\n");
                        String userpswrt = nextInput().trim();
                        ctx.writeAndFlush("|parse:realname_prompt|\n");
                        String realname = nextInput().trim();

                        try {
                            userobj = user.neuerUser(username.trim(), userpswrt.trim(), realname.trim());
                            user.schreibeAccounts();
                            Statistics s = new Statistics(ZonedDateTime.now(), 0, 0, 0);
                            s.writePlayerStatistics(s, userobj);
                            ctx.writeAndFlush("|parse:account_created_done|\n");
                            // loggedIn = true;
                        } catch (Exception e) {
                            ctx.writeAndFlush("|parse:user_exists_error| " + e.getMessage() + "\n");
                        }
                    }
                }

                case "s", "S" -> {
                    loadGame();
                    // Hier müsstest du userobj setzen, damit loggedIn = true funktioniert
                }

                case "exit" -> {
                    // Hier beenden wir nur diesen Thread, nicht den ganzen Server
                    return;
                }

                default -> {
                    ctx.writeAndFlush("|parse:enter_username|\n");
                    // Wenn der User einfach nur ENTER gedrückt hat,
                    // aber wir schon im Default sind, müssen wir sicherstellen,
                    // dass wir nicht mit einem leeren Namen weitermachen.
                    String nutzername = nextInput(); // Die 'wahl' war hier schon der Name!
                    // Falls der Nutzer im Hauptmenü nur ENTER gedrückt hat,
                    // ist 'wahl' leer. Dann müssen wir jetzt erst nach dem Namen fragen.
                    if (nutzername.equals("\n") || nutzername.isEmpty()) {
                        nutzername = getValidInput();
                    }
                    ctx.writeAndFlush("|parse:enter_password|\n");
                    String passwort = nextInput();
                    if (user.userExistiert(nutzername.trim(), passwort.trim())) {
                        this.userobj = user.usersuchen(nutzername.trim(), passwort.trim());
                    }
                    if (userobj == null) {
                        ctx.writeAndFlush("|parse:login_failed|\n");
                    } else {
                        loggedIn = true;
                        ctx.writeAndFlush("Login erfolgreich!\n");
                    }
                }
            }
        }

        // --- LOGIN FERTIG - JETZT DAS SPIEL ---

        Statistics stats = new Statistics().getPlayerStatistics(userobj);
        Strecke.main(null);
        stats.playtimes++;
        stats.writePlayerStatistics(stats, userobj);

        ctx.writeAndFlush("|parse:game_settings_label|\n");
        ctx.writeAndFlush("\n\n\n\n\n\n\n\n");
        ctx.writeAndFlush("Geben Sie bitte den Namen Ihrer Firma ein!\n");

        String firmenName = getValidInput();
        firma = new Firma(firmenName);

        logger.info("Neue Firma erstellt: " + firmenName + " für User: " + userobj.getUsername());
        ctx.writeAndFlush("OK, deine Firma wurde angelegt unter dem Namen " + firmenName + "!\n");

        ModLauncher.launchAllModsJSON("onGameStart");

        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {
        }

        schleife(userobj, firma, scan, rundenDefault, aktienkursja);
    }

    /**
     * Gibt an, ob sich das Programm im Debug-Modus befindet.
     * 
     * @return {@code true}, wenn Debug-Modus aktiv ist, sonst {@code false}.
     */
    public Boolean getDebug() {
        return debug;
    }

    /**
     * Hauptschleife.
     * 
     * @param firma        Die Firma des Spielers, die in jeder Runde aktualisiert
     *                     wird.
     * @param scan         Scanner-Objekt für die Benutzereingabe.
     * @param dauer        Anzahl der Runden, die gespielt werden sollen.
     * @param aktienkursja Gibt an, ob der Aktienkurs aktiv ist (1) oder nicht (0).
     *                     (Deprecated!)
     * @throws InterruptedException falls die Schleife unterbrochen wird.
     */
    // Anfang der Schleife
    public void schleife(User userobj, Firma firma, Scanner scan, int dauer, int aktienkursja)
            throws InterruptedException {
        eventManager = new EventManager();
        k = eventManager.getEvent();
        // 10 Runden spielen, oder bis die Firma bankrott ist
        while (firma.getGeld() > 0 && i < dauer) {
            Event k = eventManager.getEvent();
            ctx.writeAndFlush(k);
            int kosten2 = kosten2Default;
            int einnahmen2 = einnahmen2Default;

            // =========================
            // AKTIVE ZÜGE
            // =========================
            int arbeitstag = 60 * 8; // 8 Stunden Arbeitstag in Minuten
            int zeitZwischenHaltestellen = 5; // Zeit in Minuten zwischen den Haltestellen
            int haltedauer = 2; // Zeit in Minuten, die der Zug an jeder Haltestelle hält

            int fahrtzeit = 0;
            int fahrtenProZug = 0;

            for (Strecke str : firma.getStrecke()) {
                fahrtzeit = str.StreckenLängeZeit;
                for (int i = str.haltestellen.size(); i > 0; i--) {
                    fahrtzeit += zeitZwischenHaltestellen + haltedauer;
                }

                fahrtenProZug = arbeitstag / fahrtzeit;

                ctx.writeAndFlush("|parse:route_info_1|"
                        + str.haltestellen.getLast().getName()
                        + "|parse:route_info_2|"
                        + str.haltestellen.getFirst().getName() + "\n");

                ctx
                        .writeAndFlush(
                                "|parse:fahrtzeit|" + fahrtzeit + "|parse:fahrtzeit_unit|\n");
            }
            Thread.sleep(2000);
            int passengersAllDay = 0;

            for (Zug zug : firma.getZug()) {
                int durschnittsGeschwindigkeit = (int) (zug.getV_max() * (2.0 / 6.0));

                ctx.writeAndFlush("|parse:avg_speed|" + durschnittsGeschwindigkeit
                        + "|parse:speed_unit|");

                passengersAllDay += (int) (zug.getSitze() * (2.0 / 3.0) * fahrtenProZug);
            }
            if (passengersAllDay > firma.city.getPeopleWithTicket()) {
                passengersAllDay = (int) firma.city.getPeopleWithTicket();
            }
            Thread.sleep(2000);
            ctx.writeAndFlush("|parse:passengers_day|" + passengersAllDay + "|parse:passengers_day_2|\n");
            einnahmen2 = passengersAllDay * fahrpreisDefault;
            ctx.writeAndFlush(
                    "|parse:fahrten_info_1|" + fahrtenProZug + "|parse:fahrten_info_2|" + fahrtenProZug / 2
                            + "|parse:fahrten_info_3|\n");
            firma.setGeld(einnahmen2 - kosten2 + firma.getGeld());
            Thread.sleep(2000);
            List<Zug> aktiveZuegeListe = new ArrayList<>(firma.getZug());

            SaveGame sg = new SaveGame();

            // --- Pflichtfelder ---
            if (i == 0) {
                sg.name = "initial-save";
            } else {
                sg.name = "round-" + (i + 1);
            }
            sg.username = userobj.getUsername();
            sg.userpswrt = userobj.getPasswd();
            sg.userobj = userobj;
            sg.user = user;

            // --- SpielVERSION ---
            sg.version = VERSION;

            // --- Firma ---
            sg.firma = new Firma(firma.getName());

            // --- Haltestellen ---

            // --- Datum ---
            sg.jetzt = jetzt; // falls du ein bestimmtes Startdatum willst
            // sg.jetzt = ZonedDateTime.now(); // sonst automatisch

            // --- API / Debug-Dinge ---
            sg.debug = debug;
            sg.api = api;

            // --- Aktienkurs ---
            sg.aktienkurs = "0";
            sg.aktienkursja = aktienkursja;

            // --- Allgemeine Werte ---
            sg.i = i;
            sg.aktiveSitze = aktiveSitzeDefault;
            sg.fahrerlohn = fahrerlohnDefault;
            sg.kosten2 = kosten2;
            sg.einnahmen2 = einnahmen2;
            sg.aktivePop = aktivePopDefault;

            // --- Züge ---
            sg.aktiveZuege = new LinkedList<>(aktiveZuegeListe);

            // --- Monopoly ---
            sg.eventManager = eventManager;
            sg.k = eventManager.getEvent();

            // ⚠️ WICHTIG: finalisieren, damit formatter, formatiert, API usw. gesetzt
            // werden
            sg.finalizeLoad();

            // 💾 speichern mit der neuen Methode
            if (!VERSION.contains("SNAPSHOT")) {
                SaveGame.save(sg);
            } else {
                ctx.writeAndFlush(
                        "|parse:snapshot_warning|\n");
            }
            ctx.writeAndFlush(
                    "|parse:day_end| " + firma.toString() + "\n");

            ctx.writeAndFlush(
                    "|parse:menu|\n");
                    ModLauncher.launchAllModsJSON("activity");
            String wahl2 = getValidInput();
            if (wahl2.equalsIgnoreCase("!_my-name-is-trump!_")) {
                firma.setGeld(5100000);

            }
            if (wahl2.equalsIgnoreCase("won")) {
                i = 11;
            }
            // Shop v3
            if (wahl2.equalsIgnoreCase("s")) {
                ShopV3.shop(wahl2, scan);
            }

            // Nacht
            ctx.writeAndFlush("\n");
            ctx.writeAndFlush("\n");
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {

                e.printStackTrace();
            }
            ctx.writeAndFlush("|parse:night| " + "|\n");
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                //
                e.printStackTrace();
            }
            ctx.writeAndFlush(".\n");
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {

                e.printStackTrace();
            }
            ctx.writeAndFlush(".\n");

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {

                e.printStackTrace();
            }
            ctx.writeAndFlush(".\n");
            ctx.writeAndFlush("\n");
            ctx.writeAndFlush("\n");
            i++;
            aktiveSitze = 0;
        }
        fahrpreisDefault = fahrpreisDefault + 1;
        user.schreibeAccounts();
        if (firma.getGeld() < 1) {
            System.err
                    .println("|parse:game_lost_1|" + firma.getName() + "|parse:game_lost_2|\n");
            ctx.writeAndFlush("|parse:thanks|" + VERSION + "! \n");
            Credits.printCredits();
            Statistics stats = new Statistics();
            stats = stats.getPlayerStatistics(userobj);
            stats.lost++;
            stats.writePlayerStatistics(stats, userobj);
        }
        if (firma.getGeld() > 0) {
            if (debug == true) {
                ctx.writeAndFlush("DEBUG: Geld nach angegebenen Runden > 0, spiel gewonnen.");
            }
            ctx.writeAndFlush("|parse:game_won|" + firma.toString() + "\n");
            ctx.writeAndFlush("|parse:thanks|" + VERSION + "! \n");
            Credits.printCredits();
            Statistics stats = new Statistics();
            stats = stats.getPlayerStatistics(userobj);
            stats.won++;
            stats.writePlayerStatistics(stats, userobj);
        }
    }

    /**
     * Hilfswariable zum Umwandeln des Stacktraces zum String.
     * 
     * @param e Geworfener Fehler
     * @return String Stacktrace
     */
    public String getStackTraceAsString(Throwable e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement elem : e.getStackTrace()) {
            sb.append(elem.toString()).append("\n");
        }
        return sb.toString();
    }

    /**
     * Lädt Haltestellen aus entweder einem InputStream oder einem Dateipfad.
     * Beispiele:
     * <ul>
     * <li>ladeHaltestellen(inputPipe.getInputStream(), null)</li>
     * <li>ladeHaltestellen(null, "src/main/resources/lib/haltestellen.txt")</li>
     * <li>ladeHaltestellen(null, "https://.../haltestellen.txt")</li>
     * <li>ladeHaltestellen(null, "haltestellen.txt") // als
     * Classpath-Ressource</li>
     * </ul>
     * 
     * @return List<String> Liste mit geladenen Haltestellen.
     **/

    public List<String> ladeHaltestellen(String dateipfad) throws IOException {
        Path p = Paths.get(dateipfad);

        if (!Files.exists(p)) {
            throw new FileNotFoundException("Datei existiert nicht: " + p.toAbsolutePath());
        }

        return Files.readAllLines(p, StandardCharsets.UTF_8)
                .stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /** Methode zum Aufrufen von Spielspeicherungen. */
    public void loadGame() {
        ctx.writeAndFlush("Hallo! Willkommen zum Spielspeicherungs-Assistent!");
        SaveGame sg = SaveGameAssistant.listAndSelectSavegames();
        try {
            schleife(sg.userobj, sg.firma, new Scanner(pipeReader), sg.i, sg.aktienkursja);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    /**
     * @hidden
     * @return UUID Spiel-UUID
     */
    public UUID getUUID() {
        return UUID.fromString(uuidStart);
    }

    /**
     * Methode zum anwenden von Spielständen. Überschreibt alle lokalen Variablen.
     * 
     * @param sg das passende SaveGame.
     */
    public void applySG(SaveGame sg) {
        try {
            current = sg;

            firma = sg.firma;
            user = sg.user;
            userobj = sg.userobj;

            aktiveZuege = sg.aktiveZuege;

            eventManager = sg.eventManager;
            k = sg.k;

            aktienkurs = sg.aktienkurs;
            aktienkursja = sg.aktienkursja;

            i = sg.i;
            aktiveSitze = sg.aktiveSitze;
            fahrerlohn = sg.fahrerlohn;

            kosten2 = sg.kosten2;
            einnahmen2 = sg.einnahmen2;

            aktivePop = sg.aktivePop;

            jetzt = sg.jetzt;
            formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss z");

            formatiert = sg.formatiert;

            uuidStart = sg.uuidStart;

            api = sg.api; // transient → immer neu

            ctx.writeAndFlush("✔ Spielstand erfolgreich angewendet: " + sg.name);

        } catch (Exception e) {
            e.printStackTrace();
            ctx.writeAndFlush("❌ Fehler beim Anwenden des Savegames!");
        }
    }

    /** @hidden */
    public Main() {
        // Diese Objekte rufen KEINE API auf, also sind sie im Konstruktor sicher!
        // Wir initialisieren sie hier, damit sie sofort bereit sind,
        // wenn handleNetworkInput gerufen wird.
        this.pipeWriter = new PipedOutputStream();
        try {
            // Wir verbinden den Reader direkt hier mit dem Writer
            this.pipeReader = new PipedInputStream(this.pipeWriter);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public API getApi() {
        return api;
    }

    /**
     * @param eulaFile
     */
    @SuppressWarnings("resource")
    public void checkEula(File eulaFile) {
        try {

            if (!eulaFile.exists()) {
                eulaFile.getParentFile().mkdirs();
                Files.writeString(
                        eulaFile.toPath(),
                        "{\"accepted\":false}",
                        StandardCharsets.UTF_8);
            }

            String json = Files.readString(eulaFile.toPath());
            Eula eula = new GsonBuilder().setPrettyPrinting()
                    .registerTypeAdapter(ZonedDateTime.class, new ZonedDateTimeAdapter()).create()
                    .fromJson(json, Eula.class);

            if (eula != null && eula.accepted) {
                // EULA akzeptiert → Spiel starten
                return;
            }

            ctx.writeAndFlush(
                    "Hey! Willkommen zum Underground-Simulator!\n" +
                            "Anscheinend hast du die UndergroundSimulator EULA noch nicht akzeptiert.\n Dies kann auch daran liegen, dass du den UndergroundSimulator vor VERSION 0.4.1-alpha.dev genutzt hast."
                            +
                            "Bitte lese sie unter:\n" +
                            "https://mr-quatsch.de/eula\n\n" +
                            "Lizenz:\nhttps://www.mr-quatsch.de/LICENSE\n");
            ctx.writeAndFlush("Tippe 'accept' zum Akzeptieren oder 'decline' zum Ablehnen: \n");
            String accepted = nextInput();

            if (accepted.equalsIgnoreCase("accept")) {
                eula.accepted = true;
                Files.writeString(
                        eulaFile.toPath(),
                        new GsonBuilder().setPrettyPrinting()
                                .registerTypeAdapter(ZonedDateTime.class, new ZonedDateTimeAdapter()).create()
                                .toJson(eula),
                        StandardCharsets.UTF_8);
                ctx.writeAndFlush("Danke! EULA akzeptiert.");
            } else {
                ctx.writeAndFlush("EULA nicht akzeptiert. Spiel wird beendet.");
                System.exit(0);
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    public void checkEula() {
        try {
            File eulaFile = new File(
                    System.getProperty("user.home")
                            + File.separator + ".config"
                            + File.separator + "us"
                            + File.separator + "eula.json");

            if (!eulaFile.exists()) {
                eulaFile.getParentFile().mkdirs();
                Files.writeString(
                        eulaFile.toPath(),
                        "{\"accepted\":false}",
                        StandardCharsets.UTF_8);
            }

            String json = Files.readString(eulaFile.toPath());
            Eula eula = new GsonBuilder().setPrettyPrinting()
                    .registerTypeAdapter(ZonedDateTime.class, new ZonedDateTimeAdapter()).create()
                    .fromJson(json, Eula.class);

            if (eula != null && eula.accepted) {
                // EULA akzeptiert → Spiel starten
                return;
            }

            ctx.writeAndFlush(
                    "Hey! Willkommen zum Underground-Simulator!\n" +
                            "Anscheinend hast du die UndergroundSimulator EULA noch nicht akzeptiert.\n Dies kann auch daran liegen, dass du den UndergroundSimulator vor VERSION 0.4.1-alpha.dev genutzt hast."
                            +
                            "Bitte lese sie unter:\n" +
                            "https://mr-quatsch.de/eula\n\n" +
                            "Lizenz:\nhttps://www.mr-quatsch.de/LICENSE\n");
            ctx.writeAndFlush("Tippe 'accept' zum Akzeptieren oder 'decline' zum Ablehnen: ");
            @SuppressWarnings("resource")
            String accepted = nextInput();

            if (accepted.equalsIgnoreCase("accept")) {
                eula.accepted = true;
                Files.writeString(
                        eulaFile.toPath(),
                        new GsonBuilder().setPrettyPrinting()
                                .registerTypeAdapter(ZonedDateTime.class, new ZonedDateTimeAdapter()).create()
                                .toJson(eula),
                        StandardCharsets.UTF_8);
                ctx.writeAndFlush("Danke! EULA akzeptiert.");
            } else {
                ctx.writeAndFlush("EULA nicht akzeptiert. Spiel wird beendet.");
                System.exit(0);
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * @param firma
     * @return int
     */
    public int calculate(Firma firma) {
        int arbeitstag = 60 * 8;
        int streckenÜbrig = firma.getStrecke().size();
        int zügePerStrecke = firma.getZug().size() / firma.getStrecke().size();
        int zügePerStreckeR = (int) Math.floor(zügePerStrecke);
        int streckePerZüge = firma.getZug().size() / firma.getStrecke().size();
        int streckePerZügeR = (int) Math.floor(streckePerZüge);
        ctx.writeAndFlush("Es fahren " + zügePerStreckeR + " Züge pro Strecke.");
        ctx.writeAndFlush("Es gibt " + streckePerZügeR + " Strecken pro Zug.");
        int zeitZwischenHaltestellen = 5;
        int haltedauer = 2;
        int i = 0;
        int i2 = 1;
        if (streckePerZüge - streckePerZügeR > 0.99) {
            ctx.writeAndFlush("Es gibt ungenutzte Züge!");

        }
        for (Strecke str : firma.getStrecke()) {
            int fahrtzeit = str.StreckenLängeZeit;
            for (Bahnhof bf : str.haltestellen) {
                fahrtzeit = fahrtzeit + zeitZwischenHaltestellen + haltedauer;
                bf.getAnzahlGleise();

            }
            ctx.writeAndFlush("Strecke von " + str.haltestellen.getLast().getName() + " nach "
                    + str.haltestellen.getFirst().getName() + " mit " + str.haltestellen.size() + " Haltestellen.");
            ctx.writeAndFlush("Die gesamte Fahrzeit beträgt: " + fahrtzeit + " Minuten.");

            i2 = arbeitstag / fahrtzeit;
            i = i2 * fahrtzeit;

        }
        int passengersAllDay = 0;
        for (Zug zug : firma.getZug()) {
            streckenÜbrig = firma.getStrecke().size();
            int durschnittsGeschwindigkeit = (int) Math.floor(zug.getV_max() * (2.0 / 6.0));
            ctx.writeAndFlush("DurschnittsGeschwindigkeit: " + durschnittsGeschwindigkeit + " km/h");
            for (Bahnhof bf : firma.getStrecke().get(streckenÜbrig - 1).haltestellen) {
                ctx.writeAndFlush("Zug mit " + zug.getSitze() + " Sitzen hält am Bahnhof: " + bf.getName());
                streckenÜbrig--;
            }
            passengersAllDay = (int) Math.floor(passengersAllDay + zug.getSitze() * (2.0 / 3.0) * i2);
        }
        ctx.writeAndFlush("An einem Arbeitstag von 8 Stunden können mit diesem Zug ca. " + passengersAllDay
                + " Passagiere befördert werden.");
        ctx.writeAndFlush(
                "In 8 Stunden passen " + i2 + " Fahrten auf diese Strecke. (also " + i2 / 2
                        + " hin und zurück) und damit fährt der Zug insgesamt " + i + " Minuten.");
        return passengersAllDay;
    }
}

// ACHTUNG: langf. Ziele! Linien-Namen, Linien-zuteilung, versch. züge,
// versch. strecken, Haltestellen, Börse(halbfertig), Stromverbrauch,
// Sauberkeit, gen. Einstellungen
// Zug-Modell-Editor, endbaujahr, rebrand der züge z.b. alte ist 1 neue
// ist 1neo und dann gibt es noch 2 usw. wenn es 2 schon gibt, dann halt 3 usw.
