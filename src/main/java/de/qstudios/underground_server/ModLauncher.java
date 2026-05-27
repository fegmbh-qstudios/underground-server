// Source code is decompiled from a .class file using FernFlower decompiler (from Intellij IDEA).
package de.qstudios.underground_server;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.qstudios.extmgr.ExtManager;
import de.qstudios.extmgr.ExtensionFile;
import de.qstudios.extmgr.ExtensionJson;
import de.qstudios.extmgr.ModfileImplementation;


public class ModLauncher  {
   private static final Logger logger = LoggerFactory.getLogger(ModLauncher.class);
   private static Logger getLogger() {
      return logger;
   }
   public ModLauncher() {
   }

  /*@deprecated
   @Deprecated
   public static void launchAllModsXML(String methodName) {
      Iterator var1 = ModManager.mods.iterator();

      while(true) {
         while(var1.hasNext()) {
            Mod mod = (Mod)var1.next();
            String jarPath = (String)ModManager.extensions.getOrDefault(mod.getName(), (Object)null);
            if (jarPath == null) {
               getLogger().info("Kein JAR für Mod \"" + mod.getName() + "\" gefunden.");
            } else {
               File jarFile = new File(jarPath);
               if (!jarFile.exists()) {
                  getLogger().info("Mod-JAR nicht gefunden: " + jarFile.getAbsolutePath());
               } else {
                  try {
                     URLClassLoader classLoader = new URLClassLoader(new URL[]{jarFile.toURI().toURL()}, ModLauncher.class.getClassLoader());

                     label99: {
                        label98: {
                           label97: {
                              try {
                                 JarFile jar = new JarFile(jarFile);

                                 label93: {
                                    label92: {
                                       label91: {
                                          try {
                                             Manifest manifest = jar.getManifest();
                                             if (manifest != null) {
                                                String mainClassName = manifest.getMainAttributes().getValue("Main-Class");
                                                if (mainClassName == null) {
                                                   getLogger().info("Main-Class fehlt in " + jarFile.getName());
                                                   break label92;
                                                }

                                                Class<?> clazz = classLoader.loadClass(mainClassName);
                                                Object instance = clazz.getDeclaredConstructor().newInstance();
                                                if (!(instance instanceof Modfile)) {
                                                   getLogger().info("Error while loading mods: mainclass imlements not Modfile.");
                                                   break label93;
                                                }

                                                try {
                                                   Method m = clazz.getMethod(methodName);
                                                   m.invoke(instance);
                                                } catch (NoSuchMethodException var14) {
                                                }
                                                break label91;
                                             }

                                             getLogger().info("Manifest fehlt in " + jarFile.getName());
                                          } catch (Throwable var15) {
                                             try {
                                                jar.close();
                                             } catch (Throwable var13) {
                                                var15.addSuppressed(var13);
                                             }

                                             throw var15;
                                          }

                                          jar.close();
                                          break label98;
                                       }

                                       jar.close();
                                       break label99;
                                    }

                                    jar.close();
                                    break label97;
                                 }

                                 jar.close();
                              } catch (Throwable var16) {
                                 try {
                                    classLoader.close();
                                 } catch (Throwable var12) {
                                    var16.addSuppressed(var12);
                                 }

                                 throw var16;
                              }

                              classLoader.close();
                              continue;
                           }

                           classLoader.close();
                           continue;
                        }

                        classLoader.close();
                        continue;
                     }

                     classLoader.close();
                  } catch (Exception var17) {
                     getLogger().info("❌ Fehler beim Laden der Mod \"" + mod.getName() + "\":");
                     var17.printStackTrace();
                  }
               }
            }
         }

         return;
      }
   }*/

   public static void launchAllModsJSON(String methodName) {
    // Hole alle Extensions aus der JSON
    List<ExtensionJson> extensions = ExtManager.get(ExtManager.getModsDir());

    for (ExtensionJson extensionJson : extensions) {
        ExtensionFile ext = extensionJson.getExtension();
        File jarFile = ext.getFile();

        if (!jarFile.exists()) {
            LoggerFactory.getLogger(ModLauncher.class).info("Mod-JAR nicht gefunden: {}", jarFile.getAbsolutePath());
            continue; // Mit der nächsten Mod fortfahren statt abzubrechen
        }

        // Try-with-resources: Schließt ClassLoader und JarFile automatisch am Ende
        try (URLClassLoader classLoader = new URLClassLoader(new URL[]{jarFile.toURI().toURL()}, ModLauncher.class.getClassLoader());
             JarFile jar = new JarFile(jarFile)) {

            Manifest manifest = jar.getManifest();
            if (manifest == null) {
                getLogger().info("Manifest nicht gefunden in: " + jarFile.getName());
                continue;
            }

            Attributes attr = manifest.getMainAttributes();
            String mainClassName = attr.getValue("Main-Class");

            if (mainClassName == null) {
                getLogger().info("Main-Class nicht im Manifest gefunden für: " + jarFile.getName());
                continue;
            }

            // Klasse laden und Instanz erstellen
            Class<?> clazz = classLoader.loadClass(mainClassName);
            Object instance = clazz.getDeclaredConstructor().newInstance();

            if (instance instanceof ModfileImplementation) {
                try {
                    Method m = clazz.getMethod(methodName);
                    m.invoke(instance);
                } catch (NoSuchMethodException e) {
                    getLogger().info("Mod " + mainClassName + " hat keine Methode namens: " + methodName);
                }
            } else {
                getLogger().info("Die Klasse " + mainClassName + " implementiert Modfile nicht.");
            }

        } catch (Exception e) {
            getLogger().info("Fehler beim Laden oder Ausführen der Mod " + jarFile.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}
   public static void launchAllModsJSON(String methodName, Object... args) {
    // Hole alle Extensions aus der JSON
    List<ExtensionJson> extensions = ExtManager.get(ExtManager.getModsDir());

    for (ExtensionJson extensionJson : extensions) {
        ExtensionFile ext = extensionJson.getExtension();
        File jarFile = ext.getFile();

        if (!jarFile.exists()) {
            LoggerFactory.getLogger(ModLauncher.class).info("Mod-JAR nicht gefunden: {}", jarFile.getAbsolutePath());
            continue; // Mit der nächsten Mod fortfahren statt abzubrechen
        }

        // Try-with-resources: Schließt ClassLoader und JarFile automatisch am Ende
        try (URLClassLoader classLoader = new URLClassLoader(new URL[]{jarFile.toURI().toURL()}, ModLauncher.class.getClassLoader());
             JarFile jar = new JarFile(jarFile)) {

            Manifest manifest = jar.getManifest();
            if (manifest == null) {
                getLogger().info("Manifest nicht gefunden in: " + jarFile.getName());
                continue;
            }

            Attributes attr = manifest.getMainAttributes();
            String mainClassName = attr.getValue("Main-Class");

            if (mainClassName == null) {
                getLogger().info("Main-Class nicht im Manifest gefunden für: " + jarFile.getName());
                continue;
            }

            // Klasse laden und Instanz erstellen
            Class<?> clazz = classLoader.loadClass(mainClassName);
            Object instance = clazz.getDeclaredConstructor().newInstance();

            if (instance instanceof ModfileImplementation) {
                try {
                    Method m = clazz.getMethod(methodName);
                    m.invoke(instance, args);
                } catch (NoSuchMethodException e) {
                    getLogger().info("Mod " + mainClassName + " hat keine Methode namens: " + methodName);
                }
            } else {
                getLogger().info("Die Klasse " + mainClassName + " implementiert Modfile nicht.");
            }

        } catch (Exception e) {
            getLogger().info("Fehler beim Laden oder Ausführen der Mod " + jarFile.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}

}
