package com.team.auction.network.server;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.Locale;
import java.util.Objects;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.AuthenticationException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.exception.UserNotFoundException;
import com.team.auction.model.User;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.observer.Observer;
import com.team.auction.service.AuctionManager;

public class ClientHandler implements Runnable, Observer {
    private final Socket socket;
    private final Server server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean running;

    /**
     * Khởi tạo handler cho một kết nối client.
     */
    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
            running = true;

            while (running) {
                Object message;
                try {
                    message = in.readObject();
                } catch (EOFException | SocketException e) {
                    break;
                }

                if (!(message instanceof Request request)) {
                    sendMessage(new Response(false, "Gói tin không đúng định dạng Request"));
                    continue;
                }
                sendMessage(handleRequest(request));
            }
        } catch (IOException e) {
            System.err.println("Lỗi I/O của ClientHandler: " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.err.println("Không đọc được kiểu dữ liệu từ client: " + e.getMessage());
        } finally {
            close();
            if (server != null) {
                server.removeClient(this);
            }
        }
    }

    /**
     * Điều phối request hợp lệ tới nghiệp vụ tương ứng.
     */
    protected Response handleRequest(Request request) {
        if (request == null || request.getAction() == null || request.getAction().isBlank()) {
            return new Response(false, "Hành động không được để trống");
        }

        String action = request.getAction().trim().toUpperCase(Locale.ROOT);
        AuctionManager manager = AuctionManager.getInstance();
        switch (action) {
            case "PING":
                return new Response(true, "PONG");
            case "LOGIN":
                return handleLogin(request.getPayload(), manager);
            case "GET_AUCTIONS":
                return new Response(true, "OK", manager.getAllAuctions());
            case "PLACE_BID":
                return handlePlaceBid(request.getPayload(), manager);
            default:
                return new Response(false, "Hành động không hợp lệ: " + action);
        }
    }

    private Response handleLogin(Object payload, AuctionManager manager) {
        if (!(payload instanceof Object[] credentials)
                || credentials.length != 2
                || !(credentials[0] instanceof String username)
                || !(credentials[1] instanceof String password)
                || username.isBlank()
                || password.isBlank()) {
            return new Response(false, "Payload LOGIN không hợp lệ");
        }

        User user = manager.findUserByUsername(username)
                .filter(candidate -> Objects.equals(candidate.getPassword(), password))
                .orElse(null);
        if (user == null) {
            return new Response(false, "Sai tên đăng nhập hoặc mật khẩu");
        }
        return new Response(true, "Đăng nhập thành công", user);
    }

    private Response handlePlaceBid(Object payload, AuctionManager manager) {
        if (!(payload instanceof Object[] arguments)
                || arguments.length != 3
                || !(arguments[0] instanceof String auctionId)
                || !(arguments[1] instanceof String bidderId)
                || !(arguments[2] instanceof Number amount)
                || auctionId.isBlank()
                || bidderId.isBlank()) {
            return new Response(false, "Payload PLACE_BID không hợp lệ");
        }

        try {
            manager.placeBid(auctionId, bidderId, amount.doubleValue());
            return new Response(true, "Đặt giá thành công");
        } catch (AuctionClosedException | AuthenticationException
                 | InvalidBidException | UserNotFoundException | IllegalArgumentException e) {
            return new Response(false, e.getMessage());
        }
    }

    public synchronized void sendMessage(Object message) {
        if (!running || out == null || socket.isClosed()) {
            return;
        }
        try {
            out.writeObject(message);
            out.flush();
            out.reset();
        } catch (IOException e) {
            System.err.println("Lỗi gửi dữ liệu tới client: " + e.getMessage());
            close();
        }
    }

    @Override
    public void update(Object event) {
        sendMessage(new Response(true, "BROADCAST_UPDATE", event));
    }

    public void close() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Lỗi đóng socket client: " + e.getMessage());
            }
        }
    }
}
