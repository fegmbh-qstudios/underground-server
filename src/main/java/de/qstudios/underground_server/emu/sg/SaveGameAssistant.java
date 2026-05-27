// Source code is decompiled from a .class file using FernFlower decompiler (from Intellij IDEA).
package de.qstudios.underground_server.emu.sg;

import java.io.File;
import java.util.Arrays;
import java.util.Scanner;

import de.qstudios.underground_server.emu.Main;
import de.qstudios.underground_server.emu.usr.Userverwaltung;
import de.qstudios.underground_server.emu.util.API;
import io.netty.channel.Channel;

public class SaveGameAssistant {
   private static Channel ctx;
   private static final String SAVEGAME_DIR = System.getProperty("user.home") + "/FnF-Apps/US/stable/resources/savegame";

   public SaveGameAssistant() {
   }

   public static SaveGame listAndSelectSavegames() {
      ctx = API.getInstance().getOutput();
      File dir = new File(SAVEGAME_DIR);
      if (dir.exists() && dir.isDirectory()) {
         File[] saves = dir.listFiles((fx) -> {
            return fx.getName().endsWith(".ussg");
         });
         if (saves != null && saves.length != 0) {
            Arrays.sort(saves);
            ctx.writeAndFlush("\n\ud83d\uddc2️ Gefundene Spielstände:\n");
            int index = 1;
            File[] var3 = saves;
            int choice = saves.length;

            for(int var5 = 0; var5 < choice; ++var5) {
               File f = var3[var5];
               int var10001 = index++;
               ctx.writeAndFlush("" + var10001 + ") " + f.getName());
            }

            ctx.writeAndFlush("\nNummer wählen: \n");
            Scanner sc = new Scanner(System.in);
            choice = sc.nextInt();
            if (choice >= 1 && choice <= saves.length) {
               File selectedFile = saves[choice - 1];
               ctx.writeAndFlush("Save wird geladen...");
               SaveGame sg = SaveGame.load(selectedFile);
               if (sg == null) {
                  ctx.writeAndFlush("❌ Fehler beim Laden!");
                  return null;
               } else {
                  ctx.writeAndFlush("Passwort eingeben:\n");
                  String pw = sc.nextLine();

                  try {
                     sg.userobj = new Userverwaltung().usersuchen(sg.username, pw);
                  } catch (Exception var9) {
                     ctx.writeAndFlush("❌ Passwort falsch!");
                     return null;
                  }

                  ctx.writeAndFlush("✔ Spielstand geladen: " + sg.name);
                  ctx.writeAndFlush("   Spieler: " + sg.username);
                  ctx.writeAndFlush("   Datum:   " + sg.formatiert);
                  new Main().applySG(sg);
                  return sg;
               }
            } else {
               ctx.writeAndFlush("❌ Ungültige Eingabe!");
               return null;
            }
         } else {
            ctx.writeAndFlush("⚠️ Keine Savegames gefunden!");
            return null;
         }
      } else {
         ctx.writeAndFlush("❌ Savegame-Verzeichnis nicht gefunden: " + SAVEGAME_DIR);
         return null;
      }
   }
}
