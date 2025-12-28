package org.snake;

import org.snake.controller.GameContext;
import org.snake.controller.MainController;
import org.snake.gui.ControlPanel;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        GameContext ctx = new GameContext();

        MainController controller = new MainController(ctx);

        JFrame frame = new JFrame("Game controls");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setVisible(true);
        ControlPanel panel = new ControlPanel(controller);
        controller.setControls(panel);
        frame.add(panel);
        frame.pack();

    }
}