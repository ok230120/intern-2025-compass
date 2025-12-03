package net;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class NetConnection implements Closeable {
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final ExecutorService reader;
    private final BlockingQueue<String> inbound = new LinkedBlockingQueue<>();

    public NetConnection(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new DataInputStream(socket.getInputStream());
        this.out = new DataOutputStream(socket.getOutputStream());
        this.reader = Executors.newSingleThreadExecutor();
        this.reader.submit(this::readLoop);
    }

    private void readLoop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                int len = in.readInt();
                byte[] buf = in.readNBytes(len);
                inbound.offer(new String(buf, StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
            // 相手切断などで抜ける
        }
    }

    public void send(String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
        out.flush();
        System.out.println("[NET] send: " + s);
    }

    /** メッセージを1件取り出す（なければ即null） */
    public String poll() { return inbound.poll(); }

    @Override public void close() throws IOException {
        reader.shutdownNow();
        socket.close();
    }
}
