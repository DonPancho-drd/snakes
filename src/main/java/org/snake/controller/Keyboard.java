package org.snake.controller;

import me.ippolitov.fit.snakes.SnakesProto;


import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class Keyboard extends KeyAdapter {

    private final MainController controller;

    public Keyboard(MainController controller) {
        this.controller = controller;
    }

    @Override
    public void keyPressed(KeyEvent e) {

        int key = e.getKeyCode();

        switch (key) {
            case(KeyEvent.VK_LEFT) -> controller.applySteerMsg(SnakesProto.Direction.LEFT);
            case(KeyEvent.VK_RIGHT) -> controller.applySteerMsg(SnakesProto.Direction.RIGHT);
            case(KeyEvent.VK_UP) -> controller.applySteerMsg(SnakesProto.Direction.UP);
            case(KeyEvent.VK_DOWN) -> controller.applySteerMsg(SnakesProto.Direction.DOWN);
            default -> {/*do nothing*/}
        }
    }
}