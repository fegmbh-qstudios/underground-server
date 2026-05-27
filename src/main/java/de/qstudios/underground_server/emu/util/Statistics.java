// Source code is decompiled from a .class file using FernFlower decompiler (from Intellij IDEA).
package de.qstudios.underground_server.emu.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import com.google.gson.Gson;

import de.qstudios.underground_server.emu.usr.User;
import io.netty.channel.Channel;

public class Statistics {
   private static Channel ctx = API.getInstance().getOutput();
   private static ZonedDateTime signuptimeT = ZonedDateTime.now(ZoneId.systemDefault());
   public String signuptime;
   public int playtimes;
   private static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
   public int won;
   public int lost;

   public static void main(String[] args) {
      Statistics stat = new Statistics();
      stat.signuptime = signuptimeT.format(formatter);
      ctx.writeAndFlush(stat.signuptime);
      Gson gson = new Gson();
      Statistics stats = null;

      try {
         stats = (Statistics)gson.fromJson(Files.readString((new File("/home/felix/.config/us/stats.json")).toPath()), Statistics.class);
      } catch (Exception var5) {
         var5.printStackTrace();
      }

      ctx.writeAndFlush("Json geladen: Playtime = " + stats.playtimes + ", Spiele gewonnen = " + stats.won + ", Spiele verloren = " + stats.lost);
   }

   public Statistics getPlayerStatistics(User user) {
      Gson gson = new Gson();
      Path path = Path.of(System.getProperty("user.home"), ".config", "us", user.getUsername() + ".json");
      path.toFile().getParentFile().mkdirs();

      try {
         path.toFile().createNewFile();
      } catch (IOException var7) {
         var7.printStackTrace();
      }

      if (!Files.exists(path, new LinkOption[0])) {
         return new Statistics();
      } else {
         try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            if (json.isBlank()) {
               return new Statistics();
            } else {
               Statistics stats = (Statistics)gson.fromJson(json, Statistics.class);
               return stats != null ? stats : new Statistics();
            }
         } catch (IOException var6) {
            var6.printStackTrace();
            return new Statistics();
         }
      }
   }

   public void writePlayerStatistics(Statistics toWrite, User user) {
      Gson gson = new Gson();

      try {
         String jsonString = gson.toJson(toWrite);
         String var10004 = System.getProperty("user.home");
         BufferedWriter writer = new BufferedWriter(new FileWriter(var10004 + File.separator + ".config" + File.separator + "us" + File.separator + user.getUsername() + ".json"));
         writer.write(jsonString);
         writer.close();
      } catch (Exception var6) {
         var6.printStackTrace();
      }

   }

   public Statistics(ZonedDateTime signuptime, int playtimes, int won, int lost) {
      this.signuptime = signuptimeT.toString();
      this.signuptime = signuptimeT.format(formatter);
      this.playtimes = playtimes;
      this.won = won;
      this.lost = lost;
   }

   public Statistics() {
      this.signuptime = signuptimeT.toString();
   }
}
