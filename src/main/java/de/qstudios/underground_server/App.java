package de.qstudios.underground_server;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;

public class App {
    private static EventLoopGroup bossGroup = new NioEventLoopGroup();
    private static EventLoopGroup workerGroup = new NioEventLoopGroup();
    public static void main(String[] args) throws InterruptedException {
        int port = 25565;

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();

            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new Server(args));

            ChannelFuture future = bootstrap.bind(port).sync();
            System.out.println("Server läuft auf Port " + port);
            Thread.ofVirtual().start(new ConsoleReader(future.channel()));
            future.channel().closeFuture().sync();
        } finally {
            shutdown();

        }
    }
    public static void handleGameInput(Client client, String input, Channel clientChannel, String[] args) {

        NetworkHandler.handleInput(client, input, clientChannel, args);
    }
        public static void shutdown() {
            for (Client c : ClientRegistry.getAll()) {
                ClientRegistry.getByName(c).writeAndFlush("Server wird heruntergefahren!");
                ClientRegistry.getByName(c).close();
            }
            ModLauncher.launchAllModsJSON("onServerQuit");
                        bossGroup.shutdownGracefully();
            workerGroup.shutdownGracefully();
            System.out.println("Thank you and goodbye!");
        }
}