package de.qstudios.underground_server;

import io.netty.channel.Channel;
import java.util.Scanner;

public class ConsoleReader implements Runnable {

    private final Channel channel;

    public ConsoleReader(Channel channel) {
        this.channel = channel;
    }

    @Override
    public void run() {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            String input = scanner.nextLine();
            input = input+"\n";
            if (input.equalsIgnoreCase("quit")) {
                channel.close();
                break;
            }

            channel.writeAndFlush(channel.alloc().buffer()
                .writeBytes(input.getBytes()));
        }
    }
} 
