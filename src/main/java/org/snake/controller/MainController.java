package org.snake.controller;

import lombok.Setter;
import me.ippolitov.fit.snakes.SnakesProto;
//import org.snake.controller.interfaces.Controller;
import org.snake.gui.BoardFrame;
import org.snake.gui.view.BoardView;
import org.snake.gui.view.ControlView;
import org.snake.network.NetController;
import org.snake.protocol.GameInfo;
import org.snake.protocol.MessageBuilder;
import org.snake.protocol.PlayerInfo;

import java.net.DatagramPacket;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HashSet;

public class MainController {

    private final GameContext context;
    private final NetController netController;
    private final MessageBuilder messageBuilder;
    private Core gameCore;
    private Keyboard adapter;

    @Setter
    private ControlView controls;
    private BoardView board;

    private int id;

    private InetAddress masterAddress;
    private int masterPort;
    private int masterId;

    private final HashSet<GameInfo> games = new HashSet<>();

    private SnakesProto.NodeRole currentRole;

    private long lastAnnMsgId = 0;

    private Thread checkThread;
    private RecieveTimer timer;

    public MainController(GameContext context) {
        this.context = context;
        this.netController = new NetController(this);
        this.messageBuilder = new MessageBuilder(this.context);
        this.adapter = new Keyboard(this);

        id = (int)(System.currentTimeMillis() % 1000000);

        timer = new RecieveTimer(this, netController, context);
        checkThread = new Thread(timer);
    }


    public void stopGame() {
        if (currentRole != SnakesProto.NodeRole.MASTER) {
            currentRole = SnakesProto.NodeRole.VIEWER;
            netController.sendMessage(messageBuilder.buildRoleChange(
                    SnakesProto.NodeRole.VIEWER, id, SnakesProto.NodeRole.MASTER, masterId
            ), masterAddress, masterPort);
            return;
        }
        netController.stopAnnounce();

        PlayerInfo dep = context.findRole(SnakesProto.NodeRole.DEPUTY);
        if (dep != null) {
            netController.sendMessage(
                    messageBuilder.buildRoleChange(SnakesProto.NodeRole.VIEWER, id, SnakesProto.NodeRole.MASTER, dep.getId()),
                    dep.getInetAddress(), dep.getPort()
            );
        }
        currentRole = SnakesProto.NodeRole.VIEWER;

        gameCore.stopCore();

        isGameOn = false;

    }

    int lastState = 0;
    boolean ind = false;
//
//    @Override
    public void deliverMessage(DatagramPacket packet) {
        int len = packet.getLength();

        byte[] data = Arrays.copyOfRange(packet.getData(), 0, len);

        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.parseFrom(data);
            if (message.getMsgSeq() == lastAnnMsgId) return;

            switch (message.getTypeCase()) {
                case ANNOUNCEMENT -> {
                    GameInfo newGame =
                            new GameInfo(packet.getAddress(), packet.getPort(), message.getAnnouncement().getGames(0));
                    games.add(newGame);
                    controls.updateGames(games);
                }
                case JOIN -> {

                    if (!gameCore.canJoin(message.getJoin()))
                        netController.sendMessage( messageBuilder.buildError("the request was refused"),
                            packet.getAddress(), packet.getPort()
                    );
                    int newId = (int)(System.currentTimeMillis() % 1000000);

                    SnakesProto.NodeRole role = rolePicker(message.getJoin().getRequestedRole());
                    if (role == SnakesProto.NodeRole.DEPUTY) {
                        netController.sendMessage(messageBuilder.buildRoleChange(
                                SnakesProto.NodeRole.MASTER, id, role, newId
                        ), packet.getAddress(), packet.getPort());
                    }

                    PlayerInfo playerInfo = new PlayerInfo(
                            message.getJoin().getPlayerName(), newId, packet.getAddress().toString(),
                            packet.getPort(), role, message.getJoin().getPlayerType(),
                            0
                    );

                    gameCore.addPlayer(playerInfo);
                    netController.sendMessage(
                            messageBuilder.buildAck(id, newId, message.getMsgSeq()), packet.getAddress(), packet.getPort()
                    );

                    timer.saveIp(packet.getAddress(), packet.getPort(), newId);
                    timer.timeStamp(newId);

                }
                case ERROR -> {
                    if (message.getError().getErrorMessage().equals("[test] master death")) becomeMaster();
                }
                case ACK -> {

                    if (currentRole != SnakesProto.NodeRole.MASTER && !ind) {
                        ind = true;
                        this.id = message.getReceiverId();
                        this.masterId = message.getSenderId();
                        this.timer.setCurId(message.getReceiverId());
                        this.timer.setMasterId(this.masterId);
                        this.board.setId(id);
                    }

                    this.timer.timeStamp(message.getSenderId());
                }
                case STATE -> {
                    if (lastState >= message.getState().getState().getStateOrder() && lastStateMessage != null) break;

                    board.applyState(message.getState().getState());
                    lastStateMessage = message;

                    lastState = message.getState().getState().getStateOrder();
                    this.timer.setMasterId(this.masterId);
                    this.timer.timeStamp(this.masterId);
                }
                case PING -> {
                    this.netController.sendMessage(this.messageBuilder.buildAck(this.id, message.getSenderId(), message.getMsgSeq()), packet.getAddress(), packet.getPort());
                    this.timer.timeStampIp(new InetInfo(packet.getAddress(), packet.getPort()));

                }
                case STEER -> {
                    deliverSteer(message);
                    netController.sendMessage(
                            messageBuilder.buildAck(id, message.getSenderId(), message.getMsgSeq()), packet.getAddress(), packet.getPort()
                    );
                    this.timer.timeStamp(message.getSenderId());
                }
                case ROLE_CHANGE -> {
                    roleProceed(message, packet.getAddress(), packet.getPort());

                }
                case DISCOVER -> netController.sendMessage(messageBuilder.buildAnnounce(), packet.getAddress(), packet.getPort());
                case TYPE_NOT_SET -> System.out.println("Message type was not set!");
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void roleProceed(SnakesProto.GameMessage message, InetAddress a, int port) {
        SnakesProto.GameMessage.RoleChangeMsg m = message.getRoleChange();
        switch (m.getSenderRole()) {
            case NORMAL -> {/*do nothing*/}
            case MASTER -> {
                masterAddress = a;
                masterPort = port;
                masterId = message.getSenderId();
                if (m.getSenderRole() == SnakesProto.NodeRole.VIEWER) {

                    context.changeRole(message.getReceiverId(), SnakesProto.NodeRole.VIEWER);
                }
                if (m.getReceiverRole() == SnakesProto.NodeRole.DEPUTY) {
                    currentRole = SnakesProto.NodeRole.DEPUTY;
                }
            }
            case DEPUTY -> {/*do nothing1*/}
            case VIEWER -> {
                if (m.getReceiverRole() == SnakesProto.NodeRole.DEPUTY) {
                    currentRole = SnakesProto.NodeRole.DEPUTY;

                } else if (m.getReceiverRole() == SnakesProto.NodeRole.MASTER) {
                    if (currentRole != SnakesProto.NodeRole.MASTER) {

                        becomeMaster();
                    }
                }
                context.changeRole(message.getSenderId(), SnakesProto.NodeRole.VIEWER);
                  }
        }
    }


    public void getState(SnakesProto.GameState state) {
        SnakesProto.GameMessage stateMsg = messageBuilder.buildStateMsg(state);

        if (currentRole != SnakesProto.NodeRole.MASTER) return;
        for (PlayerInfo player : context.getPlayersMap().values()) {
            if (player.getRole() == SnakesProto.NodeRole.MASTER) continue;
            if (player.hasIpInfo()) netController.sendMessage(stateMsg,
                    player.getInetAddress(), player.getPort());
        }
        board.applyState(state);
    }

    private boolean isGameOn;

    public void startGame() {
        if (isGameOn) return;
        isGameOn = true;
        currentRole = SnakesProto.NodeRole.MASTER;
        PlayerInfo m = new PlayerInfo(
                context.getPlayerName(), id, SnakesProto.NodeRole.MASTER,
                SnakesProto.PlayerType.HUMAN, 0);

        gameCore = new Core(context, this);

        context.addNewPlayer(m);
        gameCore.addPlayer(m);
        gameCore.startCore();

        SnakesProto.GameMessage ann = messageBuilder.buildAnnounce();
        lastAnnMsgId = ann.getMsgSeq();
        netController.startAnnounce(ann);


        board = new BoardFrame(ann.getAnnouncement().getGames(0).getConfig(), adapter, id);

        ind = true;
        timer.setCurId(id);
        checkThread.start();
    }

    private void deliverSteer(SnakesProto.GameMessage m) {
        gameCore.applySteer(m);
    }

    public SnakesProto.NodeRole rolePicker(SnakesProto.NodeRole requestedRole) {
        if (requestedRole == SnakesProto.NodeRole.VIEWER) return SnakesProto.NodeRole.VIEWER;

        if (requestedRole == SnakesProto.NodeRole.NORMAL && context.findRole(SnakesProto.NodeRole.DEPUTY) == null) {
            return SnakesProto.NodeRole.DEPUTY;
        }

        return SnakesProto.NodeRole.NORMAL;
    }


    public void connect(GameInfo info, boolean isViewer) {
        if (info == null) return;

        ind = false;
        board = new BoardFrame(info.getGameSpecs().getConfig(), adapter, id);
        netController.sendMessage(messageBuilder.buildJoinMsg(info, isViewer), info.getAddr(), info.getPort());

        masterAddress = info.getAddr();
        masterPort = info.getPort();

        context.getFromGameInfo(info);

        this.timer.setMasterInfo(this.masterAddress, this.masterPort);
        this.checkThread.start();
    }

    public void applySteerMsg(SnakesProto.Direction d) {

        SnakesProto.GameMessage m = SnakesProto.GameMessage.newBuilder()
                .setMsgSeq(System.currentTimeMillis())
                .setSteer(SnakesProto.GameMessage.SteerMsg.newBuilder()
                        .setDirection(d)
                        .build())
                .setSenderId(id)
                .build();

        if (currentRole == SnakesProto.NodeRole.MASTER) {
            deliverSteer(m);
            return;
        }
        netController.sendMessage(m, masterAddress, masterPort);
    }

    private SnakesProto.GameMessage lastStateMessage;

    public void becomeMaster() {
        currentRole = SnakesProto.NodeRole.MASTER;

        for (PlayerInfo player : context.getPlayersMap().values()) {
            if (player.getRole() == SnakesProto.NodeRole.VIEWER) continue;
            if (player.getId() == id) continue;
            netController.sendMessage(messageBuilder.buildRoleChange(
                    SnakesProto.NodeRole.MASTER, id, SnakesProto.NodeRole.NORMAL, player.getId()
            ), player.getInetAddress(), player.getPort());
        }

        SnakesProto.GameState state = lastStateMessage.getState().getState();
        int stateOrder = state.getStateOrder();

        context.getFromGameState(state);

        gameCore = new Core(context, this);

        SnakesProto.GameMessage ann = messageBuilder.buildAnnounce();

        lastAnnMsgId = ann.getMsgSeq();
        netController.startAnnounce(ann);

        gameCore.getListsFromState(state);

        gameCore.setStateCounter(stateOrder);

        gameCore.startCore();

        PlayerInfo lastMaster = context.getPlayersMap().get(masterId);
        lastMaster.setIp(masterAddress.toString());
        lastMaster.setPort(masterPort);
        lastMaster.setRole(SnakesProto.NodeRole.VIEWER);
        context.addNewPlayer(lastMaster);



        findDeputy();
    }

    private void findDeputy() {
        for (PlayerInfo player : context.getPlayersMap().values()) {
            if (player.hasIpInfo() && player.getRole() == SnakesProto.NodeRole.NORMAL) {
                player.setRole(SnakesProto.NodeRole.DEPUTY);
                context.addNewPlayer(player);
                netController.sendMessage(
                        messageBuilder.buildRoleChange(SnakesProto.NodeRole.MASTER, id, SnakesProto.NodeRole.DEPUTY, player.getId()),
                        player.getInetAddress(), player.getPort()
                );
                return;
            }
        }
    }

    public void proceedDeath(int deadId) {
        if (this.currentRole != SnakesProto.NodeRole.MASTER) {
            this.context.getFromGameState(this.lastStateMessage.getState().getState());
        }

        if (!this.context.getPlayersMap().containsKey(deadId)) {
        } else {
            if (deadId == this.masterId && this.currentRole == SnakesProto.NodeRole.DEPUTY) {

                this.becomeMaster();
            }

            this.context.removePlayer(deadId);
        }
    }

}
