package com.team.auction.network.server;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.Observable;
import java.util.Observer;

public class ClientHandler implements Runnable, Observer {
    private final Socket socket;
    private final Server server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean running;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
        this.running = true;

        try {
            this.out = new ObjectOutputStream(socket.getOutputStream());
            this.out.flush();
            this.in = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            this.running = false;
            System.err.println("Lỗi khởi tạo luồng I/O trong ClientHandler: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            while (running && socket != null && !socket.isClosed() && in != null) {
                Object request = in.readObject();
                if (request == null) {
                    break;
                }
                handleRequest(request);
            }
        } catch (EOFException | SocketException e) {
            // Client ngắt kết nối hoặc đóng socket
        } catch (IOException | ClassNotFoundException e) {
            if (running) {
                System.err.println("Lỗi xử lý kết nối client trong ClientHandler: " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    protected void handleRequest(Object request) {
        // Điều chỉnh theo lớp Request / Command cụ thể của nhóm (nếu Server có phương thức xử lý riêng)
        if (server != null) {
            // Ví dụ: server.handleClientRequest(request, this);
        }
    }

    public synchronized void sendMessage(Object message) {
        if (!running || out == null || socket == null || socket.isClosed()) {
            return;
        }
        try {
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            System.err.println("Lỗi gửi dữ liệu tới client: " + e.getMessage());
            close();
        }
    }

    @Override
    public void update(Observable o, Object arg) {
        sendMessage(arg);
    }

    public void close() {
        running = false;
        try {
            if (in != null) {
                in.close();
            }
        } catch (IOException ignored) {
        }
        try {
            if (out != null) {
                out.close();
            }
        } catch (IOException ignored) {
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}