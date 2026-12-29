package it.mappab.logger;

import java.io.IOException;
import java.util.ArrayDeque;

/** Centralina SW914 finta per provare l'app senza vettura: dati sintetici, sempre marcati SIM. */
final class Sw914Simulator implements ByteLink {
    private final ArrayDeque<Integer> output = new ArrayDeque<>();
    private final ArrayDeque<Integer> sending = new ArrayDeque<>();
    private int[] request;
    private int received;
    private int counter;
    private int cycle;
    private boolean awaitingKey;
    /** Lunghezza della tabella veloce del firmware simulato: 26 con RC39, 19 con RC38. */
    private final int streamLength;

    Sw914Simulator(int streamLength) {
        this.streamLength = streamLength;
    }

    @Override public void sendSlowAddress(int address, int bitMillis) {
        output.clear();
        sending.clear();
        request = null;
        counter = 0;
        awaitingKey = true;
        for (int value : new int[] { 0x55, 0x00, 0x81 }) output.add(value);
    }

    @Override public void writeByte(int value) {
        output.add(value);
        if (awaitingKey) {
            awaitingKey = false;
            startBlock(0x09);
        } else if (!sending.isEmpty()) {
            // Complemento ricevuto: si trasmette il byte successivo del blocco.
            output.add(sending.poll());
        } else if (request == null) {
            request = new int[value + 1];
            request[0] = value;
            received = 1;
            output.add(value ^ 0xFF);
        } else {
            request[received++] = value;
            if (received < request.length) output.add(value ^ 0xFF);
            else {
                int[] block = request;
                request = null;
                counter = (counter + 1) & 0xFF;
                answer(block);
            }
        }
    }

    private void answer(int[] block) {
        int title = block[2];
        if (title == 0x01) {
            int[] data = new int[block[3]];
            int address = (block[4] << 8) | block[5];
            for (int i = 0; i < data.length; i++) data[i] = value(address + i);
            startBlock(0xFE, data);
        } else if (title == 0x08) startBlock(0xFB, 0, value(0x39));
        else if (title == 0x42) {
            cycle++;
            int[] addresses = { 0x3B, 0x3C, 0x40, 0x43, 0x39, 0x3A, 0x36, 0x37, 0x38, 0x50, 0x5B, 0x5C,
                0x0211, 0x0201, 0x0207, 0x0248, 0x0262, 0xA4, 0xB3, 0x10, 0x11, 0x77, 0x87, 0x88, 0x89, 0x8A };
            int sum = 0;
            output.add(streamLength);
            for (int address : java.util.Arrays.copyOf(addresses, streamLength)) {
                output.add(value(address));
                sum += value(address);
            }
            output.add(~sum & 0xFF);
        } else startBlock(0x09);
    }

    private void startBlock(int title, int... data) {
        counter = (counter + 1) & 0xFF;
        output.add(data.length + 3);
        sending.add(counter);
        sending.add(title);
        for (int value : data) sending.add(value);
        sending.add(0x03);
    }

    private int value(int address) {
        int rpm = 800 + (cycle % 200) * 20;
        switch (address) {
            case 0x3B: return rpm / 40;
            case 0x3C: return (rpm / 10) & 0xFF;
            case 0x40: return 45 + cycle % 100;
            case 0x39: return 36 + cycle % 190;
            case 0x36: return 207;
            case 0x37: return 90;
            case 0x38: return 190;
            case 0x50: return 120;
            case 0x5B: return 0xF8;
            case 0x77: return 225 + cycle % 20;
            case 0x87: case 0x88: case 0x89: case 0x8A: return 55 + cycle % 5;
            case 0x10: return 0;
            case 0x11: return 1 + cycle % 4;
            default: return 100;
        }
    }

    @Override public int readByte(int timeoutMillis) throws IOException {
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            throw new IOException("Simulazione interrotta.");
        }
        Integer value = output.poll();
        return value == null ? -1 : value;
    }

    @Override public void waitForBusIdle() {
        output.clear();
    }
}
