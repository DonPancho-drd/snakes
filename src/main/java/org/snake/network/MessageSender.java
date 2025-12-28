package org.snake.network;

import java.net.InetAddress;

public interface MessageSender {
    void sendMessage(me.ippolitov.fit.snakes.SnakesProto.GameMessage msg, InetAddress address, int port);

}
