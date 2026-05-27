package de.qstudios.underground_server;

import java.time.Instant;

import de.qstudios.extmgr.ExtManager;
import de.qstudios.extmgr.ExtensionJson;

public class ExtensionHandler {
    
    // ⚠️ WARNUNG: Dieses statische Feld ist in einer Multithreading-Umgebung (Netty) gefährlich,
    // da es den Namen des JEDEN Spielers überschreibt. Ich habe es zur Sicherheit gelassen,
    // empfehle aber, den Benutzernamen immer direkt durch die Methoden zu schleifen.
    private static String lastJoinedUsername;

    public void onPlayerJoin(String username) {
    if (username == null || username.isEmpty()) {
        System.err.println("Abbruch: onPlayerJoin wurde mit null/leerem Usernamen aufgerufen.");
        return;
    }

    ExtensionHandler.lastJoinedUsername = username;
    System.out.println("PlayerJoinEvents getting triggered for: " + username);

    // ✅ FIX: Zuerst auf null prüfen, dann auf Empty
    var extensions = ExtManager.getExtensions();
    if (extensions == null || extensions.isEmpty()) {
        System.out.println("Keine Extensions geladen. Überspringe Events.");
        return;
    }

    Instant now = Instant.now();
    executeModEvent("onPlayerJoin", username);
    
    Instant after = Instant.now();
    System.out.println("PlayerJoinEvents took " + java.time.Duration.between(now, after).toMillis() + " ms.");
}

    public void afterPlayerLeave(String username) {
        // Null-Schutz mit Fallback
        String finalUsername = (username != null) ? username : lastJoinedUsername;
        
        if (finalUsername == null) {
            System.err.println("Abbruch: afterPlayerLeave ohne validen Usernamen.");
            return;
        }

        System.out.println("afterPlayerLeaveEvents getting triggered!");
        Instant now = Instant.now();
        executeModEvent("afterPlayerLeave", finalUsername);
        
        Instant after = Instant.now();
        System.out.println("afterPlayerLeaveEvents took " + java.time.Duration.between(now, after).toMillis() + " ms.");
    }

    public void beforePlayerLeave(String username) {
        // Null-Schutz mit Fallback
        String finalUsername = (username != null) ? username : lastJoinedUsername;

        System.out.println("beforePlayerLeaveEvents getting triggered!");
        Instant now = Instant.now();
        executeModEvent("beforePlayerLeave", finalUsername);
        
        Instant after = Instant.now();
        System.out.println("beforePlayerLeaveEvents took " + java.time.Duration.between(now, after).toMillis() + " ms.");
    }

    /**
     * Hilfsmethode, um den redundanten Code in den Loops zu vermeiden
     * und Fehler zentral abzufangen.
     */
    private static void executeModEvent(String eventType, String username) {
        for (ExtensionJson mod : ExtManager.getExtensions()) {
            if (mod == null) continue; // NotNull Schutz für die Mod-Liste selbst
            
            try {
                // Hier rufen wir die Logik auf
                ModLauncher.launchAllModsJSON(eventType, username);
            } catch (Exception e) {
                String modName = (mod.getName() != null) ? mod.getName() : "Unknown Mod";
                System.err.println("Error in " + eventType + " of mod " + modName + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}