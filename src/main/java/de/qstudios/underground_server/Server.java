package de.qstudios.underground_server;

import java.nio.charset.StandardCharsets;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;

public class Server extends ChannelInitializer<SocketChannel> {
    private static String[] args;

    public Server(String[] args) {
        Server.args = args;
    }

    @Override
    protected void initChannel(SocketChannel ch) {
        // ✅ WICHTIG: Encoder/Decoder hinzufügen
        ch.pipeline().addLast(new io.netty.handler.codec.LineBasedFrameDecoder(1024));
        ch.pipeline().addLast(new StringDecoder(StandardCharsets.UTF_8));
        ch.pipeline().addLast(new StringEncoder(StandardCharsets.UTF_8));
        ch.pipeline().addLast(new SimpleChannelInboundHandler<String>() {
            @Override
            public void channelActive(ChannelHandlerContext ctx) {
                Channel ch = ctx.channel();

                System.out.println("JOIN EVENT:");
                System.out.println("  channelId = " + ch.id());
                System.out.println("  hash = " + System.identityHashCode(ch));
                System.out.println("  remote = " + ch.remoteAddress());
                // Client-Objekt erstellen und registrieren
                Client newClient = new Client(ch.remoteAddress().toString());
                ClientRegistry.add(ch, newClient);
                System.out.println("Client joined: " + ch.remoteAddress());
                ctx.writeAndFlush("|parse:welcome1|v0.5.2-SNAPSHOT|parse:welcome2|"
                        + java.time.Year.now() + "|parse:welcome3|\n");
            }

            @Override
            protected void channelRead0(ChannelHandlerContext ctx, String msg) {
                // Hier holst du dir direkt das Objekt
                Client client = ClientRegistry.get(ctx.channel());
                System.out.println("[" + client.getId() + "] " + msg);

                // 👉 HIER ins Spiel weiterleiten
                App.handleGameInput(client, msg, ctx.channel(), args);
            }

            @Override
            public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
                cause.printStackTrace();
                ctx.close();
            }

            @Override
            public void channelInactive(ChannelHandlerContext ctx) {
                ModLauncher.launchAllModsJSON("beforePlayerLeave", ClientRegistry.get(ctx.channel()));
                Client c = ClientRegistry.get(ctx.channel());
                ModLauncher.launchAllModsJSON("afterPlayerLeave", c.getId());

                NetworkHandler.removeClient(c.getId());
            }
        });
    }
}
