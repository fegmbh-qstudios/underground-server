package de.qstudios.underground_server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.Channel;
import org.jline.reader.Candidate;
import org.jline.reader.Completer;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.IOException;
import java.util.Map;

public class ConsoleReader implements Runnable {

    private final Channel serverChannel;
    private final CommandDispatcher<Channel> dispatcher;

    public ConsoleReader(Channel serverChannel) {
        this.serverChannel = serverChannel;
        this.dispatcher = createDispatcher();
    }

    public static CommandDispatcher<Channel> createDispatcher() {
        CommandDispatcher<Channel> dispatcher = new CommandDispatcher<>();

        dispatcher.register(
                LiteralArgumentBuilder.<Channel>literal("quit")
                        .executes(context -> {
                            Channel ch = context.getSource();
                            System.out.println("Server wird heruntergefahren...");
                            ch.close();
                            return 1;
                        }));
        dispatcher.register(LiteralArgumentBuilder.<Channel>literal("list").executes(context -> {
            StringBuilder sb = new StringBuilder();
            sb.append("There are " + ClientRegistry.getAll().size() + " players online:\n");
            for (Client c : ClientRegistry.getAll()) {
                sb.append(" - " + c.getName() + "\n");
            }
            sb.append("(End of list)\n");
            System.out.println(sb);
            return 0;
        }));
        dispatcher.register(LiteralArgumentBuilder.<Channel>literal("help").executes(context -> {
            System.out.println("===Underground Server Hilfe===");
            System.out.println(" - list: Listet verbundene Spieler auf.");
            System.out.println(" - quit: Beendet den Server.");
            return 0;
        }));
        // Der neue Kick-Befehl
        dispatcher.register(
                LiteralArgumentBuilder.<Channel>literal("kick")
                        .then(RequiredArgumentBuilder.<Channel, String>argument("spieler", StringArgumentType.word())
                                .executes(context -> {
                                    String targetName = StringArgumentType.getString(context, "spieler");
                                    Channel targetChannel = null;

                                    // Suche den Channel des Spielers anhand des Namens in der Registry
                                    for (Map.Entry<Channel, Client> entry : ClientRegistry.getMap().entrySet()) {
                                        if (entry.getValue().getName().equalsIgnoreCase(targetName)) {
                                            targetChannel = entry.getKey();
                                            break;
                                        }
                                    }

                                    if (targetChannel != null) {
                                        System.out.println("Spieler " + targetName + " wurde gekickt.");
                                        // Optional: Dem Client noch eine Nachricht schicken, bevor die Verbindung
                                        // gekappt wird
                                        targetChannel.writeAndFlush("Du wurdest vom Server gekickt.\n");
                                        targetChannel.close();
                                        return 1;
                                    } else {
                                        System.out
                                                .println("Fehler: Spieler '" + targetName + "' wurde nicht gefunden.");
                                        return 0;
                                    }
                                })));

        return dispatcher;
    }

    @Override
    public void run() {
        try {
            Terminal terminal = TerminalBuilder.builder()
                    .system(true)
                    .build();

            Completer completer = (reader, line, candidates) -> {
                String buffer = line.line();
                ParseResults<Channel> parseResults = dispatcher.parse(buffer, serverChannel);

                dispatcher.getCompletionSuggestions(parseResults, line.cursor())
                        .thenAccept(suggestions -> {
                            suggestions.getList().forEach(s -> {
                                candidates.add(new Candidate(s.getText()));
                            });
                        });
            };

            LineReader lineReader = LineReaderBuilder.builder()
                    .terminal(terminal)
                    .completer(completer)
                    .build();

            String prompt = "> ";

            while (serverChannel.isActive()) {
                String input;
                try {
                    input = lineReader.readLine(prompt);
                } catch (org.jline.reader.UserInterruptException | org.jline.reader.EndOfFileException e) {
                    break;
                }

                if (input == null) {
                    break;
                }

                input = input.trim();
                if (input.isEmpty()) {
                    continue;
                }

                try {
                    dispatcher.execute(input, serverChannel);
                } catch (CommandSyntaxException e) {
                    System.out.println("Unbekannter Server-Befehl: " + input);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        new ConsoleReader(null);
    }
}