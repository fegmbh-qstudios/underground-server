package de.qstudios.underground_server;

import java.util.concurrent.ConcurrentHashMap;

import de.qstudios.underground_server.emu.Main;
import de.qstudios.underground_server.emu.util.API;
import io.netty.channel.Channel;

public class NetworkHandler {
    public static Main getGameByClientId(String key) {
        return games.get(key);
    }

    // 👉 Map: Client → Game Instanz
    private static final ConcurrentHashMap<String, Main> games = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, ExtensionHandler> extensionHandlers = new ConcurrentHashMap<>();

    /**
     * Wird vom Netty Server aufgerufen
     */
    public static void handleInput(Client client, String msg, Channel ctx, String[] args) {
        // 1. passende Game Instanz holen oder erstellen
        Main game = games.computeIfAbsent(new String(client.getId()), id -> createGameInstance(id, ctx, args));
        ExtensionHandler extHandler = extensionHandlers.computeIfAbsent(client.getId(), id -> new ExtensionHandler());

        // 2. Prüfen, in welchem Zustand sich die Verbindung befindet
        if (game.getState() == Main.ConnectionState.HANDSHAKE) {

            // Erwartetes Format: HANDSHAKE|VERSION|LANG|MODS
            // Beispiel: HANDSHAKE|v0.5.2-alpha.dev-SNAPSHOT|de_DE|BaseMod,TestMod
            if (msg.startsWith("HANDSHAKE|")) {
                String[] parts = msg.split("\\|");

                if (parts.length < 4) {
                    ctx.writeAndFlush("ERR_HS: Missing data. Use: HANDSHAKE|VERSION|LANG|PLAYERNAME|MODSn");
                    return;
                }

                String clientVersion = parts[1];
                String clientLang = parts[2];
                String clientPlayerName = parts[3];
                extHandler.onPlayerJoin(clientPlayerName);
                client.setName(clientPlayerName);
                // String clientMods = parts.length > 4 ? parts[4] : "";

                // Version check
                if (!clientVersion.equals(game.VERSION)) {
                    ctx.writeAndFlush("ERR_HS: Version mismatch! Server: " + game.VERSION + "\n");
                    ctx.close(); // Verbindung trennen bei falscher Version
                    return;
                }

                // Handshake erfolgreich
                game.userLang = clientLang;
                game.setState(Main.ConnectionState.LOGIN); // Zustand ändern!
                ctx.writeAndFlush("HS_OK: Welcome! Please log in or create a user.\n");
                System.out.println("[" + client.getId() + "] Handshake successful (Lang: " + clientLang + ", Player: "
                        + clientPlayerName + ")");

            } else {
                ctx.writeAndFlush(
                        "ERR_HS: Please send Handshake first! Format: HANDSHAKE|VERSION|LANG|PLAYERNAME|MODSSn");
            }

        } else {
            // 👉 Normaler Spiel-Input (nur wenn Handshake fertig ist)
            game.handleNetworkInput(msg);
        }
    }

    /**
     * Neue Spielinstanz für Client erstellen
     * 
     * @throws Exception
     */
    // Im NetworkHandler.java
    private static Main createGameInstance(String clientId, Channel ctx, String[] args) {
        // 1. NUR das Objekt erstellen.
        // ACHTUNG: Der Konstruktor von Main darf KEIN API.getInstance() rufen!
        Main game = new Main();

        System.out.println("Erstelle neue Game-Instanz für " + clientId);

        Thread gameThread = new Thread(() -> {
            try {
                // 2. JETZT im neuen Thread die API für diesen Thread registrieren
                API.init(game);

                // 3. Erst jetzt das Spiel starten
                game.startGame(args, ctx);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "GameThread-" + clientId);

        gameThread.start();
        return game;
    }

    /**
     * Optional: bei Disconnect aufräumen
     */
    public static void removeClient(String clientId) {
        games.remove(clientId);
    }

    public enum ConnectionState {
        HANDSHAKE,
        LOGIN,
        PLAYING
    }
}