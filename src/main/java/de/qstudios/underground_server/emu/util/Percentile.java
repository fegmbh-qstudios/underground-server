package de.qstudios.underground_server.emu.util;

import java.util.Arrays;

import io.netty.channel.Channel;

public class Percentile {
    private static Channel ctx = API.getInstance().getOutput();

    public static double percentile(double[] data, double percentile) {
        Arrays.sort(data);

        double index = percentile / 100.0 * (data.length - 1);
        int lower = (int) Math.floor(index);
        int upper = (int) Math.ceil(index);

        if (lower == upper) {
            return data[lower];
        }

        double weight = index - lower;
        return data[lower] * (1 - weight) + data[upper] * weight;
    }

    public static void main(String[] args) {
        double[] values = {10, 20, 30, 40, 50};
        ctx.writeAndFlush(percentile(values, 25)); // z.B. 25. Perzentil
    }
}