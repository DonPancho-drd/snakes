package org.snake.controller;

import java.net.InetAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import lombok.Setter;
import me.ippolitov.fit.snakes.SnakesProto.GameMessage;
import me.ippolitov.fit.snakes.SnakesProto.GameMessage.PingMsg;
import org.snake.network.MessageSender;
import org.snake.protocol.PlayerInfo;

public class RecieveTimer implements Runnable {

    private MainController controller;
    private MessageSender sender;
    private GameContext context;

    private InetAddress masterAddress;
    private int masterPort;

    @Setter
    private int masterId;

    ConcurrentHashMap<Integer, Long> timesMap = new ConcurrentHashMap();
    ConcurrentHashMap<InetInfo, Integer> ips = new ConcurrentHashMap();

    @Setter
    private int curId;

    public RecieveTimer(MainController controller, MessageSender sender, GameContext context) {
        this.controller = controller;
        this.sender = sender;
        this.context = context;
    }

    public void setMasterInfo(InetAddress a, int port) {
        this.masterAddress = a;
        this.masterPort = port;
    }

    public synchronized void saveIp(InetAddress a, int port, int id) {
        this.ips.put(new InetInfo(a, port), id);
    }

    public synchronized void timeStamp(int id) {
        this.timesMap.put(id, System.currentTimeMillis());
    }

    public synchronized void timeStampIp(InetInfo info) {
        Integer id = this.ips.get(info);
        if (id != null) {
            this.timesMap.put(id, System.currentTimeMillis());
        }
    }

    @Override
    public void run() {
        while(Thread.currentThread().isAlive()) {
            try {

                long curTime = System.currentTimeMillis();

                for(Map.Entry<Integer, PlayerInfo> entry : context.getPlayersMap().entrySet()) {
                    if (entry.getKey() == masterId) {
                        sender.sendMessage(
                                GameMessage.newBuilder().setPing(PingMsg.newBuilder().build()).setSenderId(curId).setMsgSeq(System.currentTimeMillis()).build(),
                                masterAddress, masterPort
                        );
                    } else if (entry.getKey() != curId) {
                        sender.sendMessage(
                                GameMessage.newBuilder().setPing(PingMsg.newBuilder().build()).setSenderId(curId).setMsgSeq(System.currentTimeMillis()).build(),
                                entry.getValue().getInetAddress(), entry.getValue().getPort()
                        );
                    }
                }

                for (Map.Entry<Integer, Long> e : timesMap.entrySet()) {
                    if (curTime - e.getValue() > 0.8 * context.getDelay()){
                        controller.proceedDeath(e.getKey());
                        timesMap.remove(e.getKey());
                    }
                }


                Thread.sleep((long) (context.getDelay() * 0.2));
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }
}
