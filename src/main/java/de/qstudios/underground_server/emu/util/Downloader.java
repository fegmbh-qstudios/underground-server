package de.qstudios.underground_server.emu.util;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;


import io.netty.channel.Channel;

public class Downloader {
    private static Channel ctx = API.getInstance().getOutput();
    public static byte[] download(URL link) throws Exception {
        

        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS) // sehr wichtig
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(link.toURI())
                .build();

        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());

        if (response.statusCode() != 200) {
            ctx.writeAndFlush("ERR: HTTP " + response.statusCode()+"\n");
            return null;
        }
        return response.body();
    }
}
