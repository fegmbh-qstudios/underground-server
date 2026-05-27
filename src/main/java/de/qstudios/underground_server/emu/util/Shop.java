// Source code is decompiled from a .class file using FernFlower decompiler (from Intellij IDEA).
package de.qstudios.underground_server.emu.util;

import java.util.Scanner;

import de.qstudios.underground_server.emu.Main;
import io.netty.channel.Channel;

public class Shop {
   private static Channel ctx = API.getInstance().getOutput();
   public Shop() {
   }

   public static void shop(String wahl2, Scanner scan) {
      int fahrergekauft = 0;
      int zuggekauft120 = 0;
      int zuggekauft240 = 0;
      int streckegebaut = 0;
      ctx.writeAndFlush("Produkte:");
      int fahrergeld = 0;
      int zug120geld = 0;
      int zug240geld = 0;
      int streckegeld = 0;
      int kostenzug120 = 1000;
      int kostenzug240 = 2000;
      ctx.writeAndFlush("Fahrer(600€ / 8h) Fahrer einstellen: F | Weiter: Enter");
      wahl2 = scan.nextLine().trim();
      Scanner scan2 = new Scanner(System.in);
      int wahl3;
      if (wahl2.equalsIgnoreCase("F")) {
         ctx.writeAndFlush("Wie viele wollen sie einstellen? WARNUNG! WENN SIE KEINE ZAHL EINGEBEN, GIBT ES EINEN FEHLER!");
         wahl3 = scan2.nextInt();
         ctx.writeAndFlush("OK, du hast jetzt " + wahl3 + " Fahrer eingestellt!");
         if (API.getInstance().getFirma().getFahrer() == 4) {
            ctx.writeAndFlush("Du hast deinen fünften Fahrer eingestellt! Du hast jetzt eine Verwaltung! Jetzt bekommst du bei jedem 5ten eingestelleten Fahrer einen 'Manager'. Eigentlich sitzt er nur rum und arbeitet, aber wenn du weniger Fahrer als Züge hast, springt er ein.");
         }

         fahrergeld = 600 * wahl3;
         API.getInstance().getFirma().addFahrer(wahl3);
         fahrergekauft += wahl3;
      }

      ctx.writeAndFlush("Zug mit 120 Sitzen(" + kostenzug120 + "€): Z1 | Zug mit 240 Sitzen(" + kostenzug240 + "€): Z2 | Weiter: Enter");
      wahl2 = scan.nextLine().trim();
      if (wahl2.equalsIgnoreCase("Z1")) {
         ctx.writeAndFlush("Wie viele wollen sie kaufen? WARNUNG! WENN SIE KEINE ZAHL EINGEBEN, GIBT ES EINEN FEHLER!");
         wahl3 = scan2.nextInt();
         ctx.writeAndFlush("OK, du hast jetzt " + wahl3 + " neue/n Zug/Züge mit 120 Sitzen gekauft!");
         kostenzug120 *= wahl3;
                           for (int i = wahl3; i > 0; i--){
         API.getInstance().getFirma().addZug(new Zug(120 * wahl3, "Stadler", 60));
         }

         API.getInstance().getFirma().setGeld(API.getInstance().getFirma().getGeld() - kostenzug120);
         zuggekauft120 += wahl3;
      }

      if (wahl2.equalsIgnoreCase("Z2")) {
         ctx.writeAndFlush("Wie viele wollen sie kaufen? WARNUNG! WENN SIE KEINE ZAHL EINGEBEN, GIBT ES EINEN FEHLER!");
         wahl3 = scan2.nextInt();
         ctx.writeAndFlush("OK, du hast jetzt " + wahl3 + " neue/n Zug/Züge mit 240 Sitzen gekauft!");
                  for (int i = wahl3; i > 0; i--){
         API.getInstance().getFirma().addZug(new Zug(240 * wahl3, "Stadler", 60));
         }
         API.getInstance().getFirma().setGeld(API.getInstance().getFirma().getGeld() -  (kostenzug240*wahl3));
         zuggekauft240 += wahl3;
         zug240geld = kostenzug240 * wahl3;
      }

      ctx.writeAndFlush("Strecke(3500€), drücken sie S, wenn sie neue Stecken bauen möchten!");
      wahl2 = scan.nextLine().trim();
      if (wahl2.equalsIgnoreCase("S")) {
         ctx.writeAndFlush("Wie viele wollen sie kaufen? WARNUNG! WENN SIE KEINE ZAHL EINGEBEN, GIBT ES EINEN FEHLER!");
         wahl3 = scan2.nextInt();
         ctx.writeAndFlush("OK, du hast jetzt " + wahl3 + " neue Strecke/n  gekauft!");
         for (int i = wahl3; i > 0; i--){
         API.getInstance().getFirma().addStrecke(new Strecke());
         }
         streckegeld = 3500 * wahl3;
         API.getInstance().getFirma().setGeld(API.getInstance().getFirma().getGeld() - streckegeld);
         streckegebaut += wahl3;
      }

      ctx.writeAndFlush("*BONG*");
      if (fahrergekauft > 0) {
         ctx.writeAndFlush("");
      }

      if (zuggekauft120 > 0) {
         ctx.writeAndFlush("Züge gekauft " + zuggekauft120 + "x  |   " + zug120geld + "€");
      }

      if (zuggekauft240 > 0) {
         ctx.writeAndFlush("Züge gekauft " + zuggekauft240 + "x  |   " + zug240geld + "€");
      }

      if (streckegebaut > 0) {
         ctx.writeAndFlush("Strecken gebaut " + streckegebaut + "x  |   " + streckegeld + "€");
      }

      int endsumme = fahrergeld + zug120geld + zug240geld + streckegeld;
      ctx.writeAndFlush("*Transaktion Erfolgreich* - Endsumme: " + endsumme + " | Aktueller Kontostand: " + API.getInstance().getFirma().getGeld());
   }
}
