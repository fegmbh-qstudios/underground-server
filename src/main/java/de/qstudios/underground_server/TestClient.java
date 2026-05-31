package de.qstudios.underground_server; // 1. FIX: Package muss hier stehen!

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel; // 2. FIX: Spezifischer Channel-Typ
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;

import java.nio.charset.StandardCharsets;

import de.qstudios.underground.util.Language;
import de.qstudios.underground.util.Language.Lang;

public class TestClient {

    private static final String CLIENT_VERSION = "v0.5.2-alpha.dev-SNAPSHOT";

    public static void main(String[] args) throws InterruptedException {
        Language.loadLang(Lang.DE);
        String host = "localhost";
        int port = 25565;
        String name = "GertDieter34";

        EventLoopGroup group = new NioEventLoopGroup();

        try {
            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(group)
                    .channel(NioSocketChannel.class)
                    .handler(new ChannelInitializer<SocketChannel>() { // 3. FIX: SocketChannel nutzen
                        @Override
                        protected void initChannel(SocketChannel ch) { // 4. FIX: Korrekte Signatur
                            ch.pipeline().addLast(new LineBasedFrameDecoder(1024));
                            ch.pipeline().addLast(new StringDecoder(StandardCharsets.UTF_8));
                            ch.pipeline().addLast(new StringEncoder(StandardCharsets.UTF_8));
                            ch.pipeline().addLast(new SimpleChannelInboundHandler<String>() {

                                @Override
                                public void channelActive(ChannelHandlerContext ctx) {
                                    System.out.println("Connected to server!");
                                    // Automatischer Handshake
                                    String handshake = "HANDSHAKE|" + CLIENT_VERSION + "|de_DE|"+name+"|None\n";
                                    ctx.writeAndFlush(handshake);
                                }

                                @Override
                                protected void channelRead0(ChannelHandlerContext ctx, String msg) {
                                    if (msg.startsWith("HS_OK")) {
                                        System.out.println(">>> Server accepted Handshake!");
                                    } else if (msg.startsWith("ERR_HS")) {
                                        System.err.println(">>> HANDSHAKE FAILED: " + msg);
                                    }

                                    // Parsing Logik
                                    if (msg.startsWith("dontParse:")) {
                                        System.out.println(msg.substring("dontParse:".length()));
                                    } else {
                                        StringBuilder result = new StringBuilder();
                                        String[] parts = msg.split("\\|");
                                        for (String part : parts) {
                                            if (part.startsWith("parse:")) {
                                                String key = part.substring("parse:".length());
                                                String value = Language.transl.get(key);
                                                result.append(value != null ? value : "[MISSING:" + key + "]");
                                            } else if (!part.isEmpty()) {
                                                result.append(part);
                                            }
                                        }
                                        if (result.length() > 0) System.out.println(result.toString());
                                    }
                                }
                            });
                        }
                    });

            ChannelFuture future = bootstrap.connect(host, port).sync();
            Thread.ofVirtual().start(() -> {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(System.in))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        future.channel().writeAndFlush(line + "\n");
                    }
                } catch (java.io.IOException e) {
                    e.printStackTrace();
                }
            });
            future.channel().closeFuture().sync();
        } finally {
            group.shutdownGracefully();
        }
    }
    public static void shutdown() {}
}