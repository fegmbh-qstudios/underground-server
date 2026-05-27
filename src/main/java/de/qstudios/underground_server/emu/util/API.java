package de.qstudios.underground_server.emu.util;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;

import de.qstudios.extmgr.ExtManager;
import de.qstudios.underground_server.emu.Main;
import de.qstudios.underground_server.emu.core.Firma;
import de.qstudios.underground_server.emu.sg.SaveGame;
import de.qstudios.underground_server.emu.usr.User;
import de.qstudios.underground_server.emu.usr.Userverwaltung;
import io.netty.channel.Channel;

public class API {
    // Speichert für jeden Thread (Spieler) eine eigene API-Instanz
    private static final ThreadLocal<API> THREAD_INSTANCE = new ThreadLocal<>();

    private final Main main;

    // Konstruktor ist jetzt privat, damit man nur über init() gehen kann
    private API(Main main) {
        this.main = main;
    }

    // Diese Methode wird aufgerufen, wenn ein neuer Spieler-Thread startet
    public static void init(Main main) {
        THREAD_INSTANCE.set(new API(main));
    }

    public static API getInstance() {
        API current = THREAD_INSTANCE.get();
        if (current == null) {
            // Das passiert, wenn man getInstance() außerhalb des Spieler-Threads aufruft
            throw new IllegalStateException("API nicht für diesen Thread initialisiert!");
        }
        return current;
    }

    public Channel getOutput() {
        return main.ctx;
    }

    public SaveGame getCurrent() {
        return main.current;
    }

    public Logger getLogger() {
        return main.logger;
    }

    public int getAktiveSitzeDefault() {
        return main.aktiveSitzeDefault;
    }

    public int getFahrerlohnDefault() {
        return main.fahrerlohnDefault;
    }

    public int getKosten2Default() {
        return main.kosten2Default;
    }

    public int getEinnahmen2Default() {
        return main.einnahmen2Default;
    }

    public int getAktivePopDefault() {
        return main.aktivePopDefault;
    }

    public int getFahrpreisDefault() {
        return main.fahrpreisDefault;
    }

    public int getRundenDefault() {
        return main.rundenDefault;
    }

    public Userverwaltung getUser() {
        return main.user;
    }

    public User getUserobj() {
        return main.userobj;
    }

    public String getVERSION() {
        return main.VERSION;
    }

    public Firma getFirma() {
        return main.firma;
    }

    public int getRandomausgespucktezahl() {
        return main.randomausgespucktezahl;
    }

    public ZonedDateTime getJetzt() {
        return main.jetzt;
    }

    public DateTimeFormatter getFormatter() {
        return main.formatter;
    }

    public String getFormatiert() {
        return main.formatiert;
    }

    public ExtManager getExtMgr() {
        return main.extMgr;
    }

    public String getUuidStart() {
        return main.uuidStart;
    }

    public Boolean getDebug() {
        return main.debug;
    }

    public API getApi() {
        return main.api;
    }
    public List<Zug> getAktiveZuege() {
        return main.aktiveZuege;
    }

    public EventManager getEventManager() {
        return main.eventManager;
    }

    public Event getK() {
        return main.k;
    }

    public int getI() {
        return main.i;
    }

    public int getAktiveSitze() {
        return main.aktiveSitze;
    }

    public int getFahrerlohn() {
        return main.fahrerlohn;
    }

    public int getKosten2() {
        return main.kosten2;
    }

    public int getEinnahmen2() {
        return main.einnahmen2;
    }

    public int getAktivePop() {
        return main.aktivePop;
    }

    public boolean isRadio() {
        return main.radio;
    }

    public boolean isBaldiMode() {
        return main.baldiMode;
    }
}