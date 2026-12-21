package ru.themixray.swordlink.util;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

public class SocketMessaging {
    private ServerSocket server;
    private Thread server_thread;
    private int server_port;
    private String password;

    public SocketMessaging(String password, int server_port) {
        this.server_port = server_port;
        this.password = password;

        try {
            serverStart();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public SocketMessaging(String password) {
        this.password = password;
    }

    public void onRecv(int port, ByteArrayDataInput input, ByteArrayDataOutput output) {}

    private void serverStart() throws IOException {
        server = new ServerSocket(server_port);
        server_thread = new Thread(() -> {
            while (!server.isClosed()) {
                try {
                    Socket sock = server.accept();
                    new Thread(() -> serverProcess(sock)).start();
                } catch (IOException ignored) {}
            }
        });
        server_thread.start();
    }

    private void serverProcess(Socket sock) {
        try {
            ByteArrayDataInput input = ByteStreams.newDataInput(sock.getInputStream().readNBytes(VarInt.getVarInt(sock.getInputStream())));
            if (input.readUTF().equals(password)) {
                ByteArrayDataOutput output = ByteStreams.newDataOutput();
                onRecv(input.readInt(), input, output);
                byte[] data = output.toByteArray();
                VarInt.putVarInt(data.length, sock.getOutputStream());
                sock.getOutputStream().write(data);
            }
            sock.close();
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public ByteArrayDataInput sendMessage(int port, Consumer<ByteArrayDataOutput> on_msg) {
        try {
            Socket client = new Socket((String) null, port);
            ByteArrayDataOutput msg = ByteStreams.newDataOutput();
            msg.writeUTF(password);
            msg.writeInt(server_port);
            on_msg.accept(msg);
            byte[] data = msg.toByteArray();
            OutputStream output = client.getOutputStream();
            VarInt.putVarInt(data.length, output);
            output.write(data);
            ByteArrayDataInput input = ByteStreams.newDataInput(client.getInputStream().readNBytes(VarInt.getVarInt(client.getInputStream())));
            client.close();
            return input;
        } catch (IOException exception) {
            exception.printStackTrace();
        }
        return null;
    }

    public void close() {
        try {
            server.close();
            server_thread.join();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}