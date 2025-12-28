package org.snake.network;

import me.ippolitov.fit.snakes.SnakesProto;
import org.snake.controller.MainController;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;

public class NetController implements MessageSender{

    private DatagramSocket socket;

    private Thread announcer;
    private final Thread multicastListener = new Thread(new MulticastService(this));
    private final Thread socketListener;

    private final MainController controller;

    public NetController(MainController controller) {
        multicastListener.start();
        this.controller = controller;

        try {
            socket = new DatagramSocket(0);
        } catch (SocketException e) {
            throw new RuntimeException(e);
        }

        this.socketListener = new Thread(new SocketService(socket, controller));
        socketListener.start();
    }

    public void readMessage(DatagramPacket packet) {
        controller.deliverMessage(packet);
    }

    public void sendMessage(SnakesProto.GameMessage msg, InetAddress address, int port) {
        byte[] data = msg.toByteArray();
        try {
            socket.send(new DatagramPacket(data, 0, data.length, address, port));
              } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private AnnounceGame announce;

    public void startAnnounce(SnakesProto.GameMessage announcement) {
        announce = new AnnounceGame(announcement, socket);
        announcer = new Thread(announce);
        announcer.start();
    }

    public void stopAnnounce() {
        if (announcer == null || announcer.isInterrupted()) return;
        announcer.interrupt();
    }



}
