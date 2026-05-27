package de.qstudios.underground_server.emu.util;

import java.util.Map;
import java.util.Scanner;
import de.qstudios.underground.dev.ShopItem;
import de.qstudios.underground.dev.ShopItemRegistry;
import de.qstudios.underground_server.emu.Main;

public class ShopV3 {
    public static void shop(String wahl2, Scanner scan) {
        API.getInstance().getOutput().writeAndFlush("Produkte:");
        for (ShopItem si : ShopItemRegistry.getItems()) {
            API.getInstance().getOutput()
                    .writeAndFlush(si.getName() + " (" + si.getPrice() + "): H (wie hinzufügen) | Weiter: Enter\n");
            wahl2 = new Main().nextInput();
            int input = 0;
            try {
                input = Integer.parseInt(new Main().nextInput()); // liest ein Byte
            } catch (NumberFormatException e) {
                API.getInstance().getOutput().writeAndFlush("Fehler: Keine Zahl");
                System.err.println("{ERR} SHOP: User wrote not a Number:"+de.qstudios.underground.Main.getStackTraceAsString(e));
            }
            char c = (char) input;
            int wahl3;
            if (wahl2.equalsIgnoreCase("H")) {
                API.getInstance().getOutput().writeAndFlush(
                        "Wie viele wollen sie hinzufügen? WARNUNG! WENN SIE KEINE ZAHL EINGEBEN, GIBT ES EINEN FEHLER!\n");
                wahl3 = (int) c;
                API.getInstance().getOutput()
                        .writeAndFlush("OK, du hast jetzt " + wahl3 + " mal " + si.getName() + " hinzugefügt!\n");
                si.setAmount(wahl3);
                ShopItemRegistry.handleBuy(si);
            }
        }
        API.getInstance().getOutput().writeAndFlush("*BONG*\n");
        int endsumme = 0;
        // Wir gehen über das "entrySet()", das Paare aus Key und Value enthält
        for (Map.Entry<ShopItem, Integer> entry : ShopItemRegistry.getBuyed().entrySet()) {

            ShopItem item = entry.getKey(); // Hier holst du das ShopItem
            Integer amount = entry.getValue(); // Hier holst du die Anzahl (Integer)
            if (amount > 0) {
                API.getInstance().getOutput().writeAndFlush(
                        item.getName() + " hinzugefügt " + amount + "x  |   " + item.getPrice() * amount + "€ \n");
                endsumme += item.getPrice() * amount;
            }
        }
        API.getInstance().getOutput()
                .writeAndFlush("*Transaktion Erfolgreich* - Endsumme: " + endsumme + " | Aktueller Kontostand: "
                        + API.getInstance().getFirma().getGeld() + "\n");
    }
}
