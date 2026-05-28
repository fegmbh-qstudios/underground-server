package de.qstudios.underground_server;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;

public class App {

    public static void main(String[] args) throws InterruptedException {
        int port = 25565;

        EventLoopGroup bossGroup = new NioEventLoopGroup();
        EventLoopGroup workerGroup = new NioEventLoopGroup();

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
            bossGroup.shutdownGracefully();
            workerGroup.shutdownGracefully();
        }
    }

    public static void handleGameInput(Client client, String input, Channel clientChannel, String[] args) {

        NetworkHandler.handleInput(client, input, clientChannel, args);
    }
}