package de.qstudios.underground_server.emu.util;

import de.qstudios.underground.Main;

public class Credits {
    public static void printCredits() {
        API.getInstance().getOutput().writeAndFlush("\n\n\n\n\n\n\n\n\n");
        API.getInstance().getOutput().writeAndFlush("=== Underground Simulator ===");
        API.getInstance().getOutput().writeAndFlush("Entwickelt von qstudios");
        API.getInstance().getOutput().writeAndFlush("Development, Design, \nKonzept, Umsetzung: FeGmbH ");
        API.getInstance().getOutput().writeAndFlush("Version: " + Main.VERSION);
        API.getInstance().getOutput().writeAndFlush("Lizenz: https://www.mr-quatsch.de/LICENSE");
        API.getInstance().getOutput().writeAndFlush("EULA: https://mr-quatsch.de/eula");
        API.getInstance().getOutput().writeAndFlush("Musik: Kostenlose lizenzfreie Musik von https://audiofire.de bzw. eigene Musik siehe https://www.mr-quatsch.de/games/us/music.php?id=credits");
        API.getInstance().getOutput().writeAndFlush("Danke fürs Spielen!");
        API.getInstance().getOutput().writeAndFlush("==============================");
    }
}
