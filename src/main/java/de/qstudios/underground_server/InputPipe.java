package de.qstudios.underground_server;

import java.io.*;

public class InputPipe {

    private final PipedInputStream in;
    private final PipedOutputStream out;

    public InputPipe() {
        try {
            this.in = new PipedInputStream();
            this.out = new PipedOutputStream(in);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public InputStream getInputStream() {
        return in;
    }

    public void write(String msg) {
        try {
            out.write((msg + "\n").getBytes());
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}