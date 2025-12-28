package org.snake.gui;

import lombok.Setter;
import me.ippolitov.fit.snakes.SnakesProto;
import org.snake.controller.Keyboard;
import org.snake.gui.view.BoardView;

import javax.swing.*;

public class BoardFrame extends JFrame implements BoardView {

    StatsPanel statsPanel;
    MainPanel gamePanel;

    @Setter
    private int id;

    public BoardFrame(SnakesProto.GameConfig config, Keyboard adapter, int id){
        this.gamePanel = new MainPanel(config.getWidth(), config.getHeight());
        this.statsPanel = new StatsPanel();
        this.id = id;

        this.setTitle("Snake Game - Player " + id);
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        gamePanel.addKeyListener(adapter);

        this.setLocation(500, 0);
        this.setVisible(true);
        this.getContentPane().setLayout(new BoxLayout(this.getContentPane(), BoxLayout.X_AXIS));
        this.setResizable(false);
        this.setDefaultCloseOperation(EXIT_ON_CLOSE);

        this.getContentPane().add(statsPanel);
        this.getContentPane().add(gamePanel);
        this.pack();
    }

    @Override
    public void applyState(SnakesProto.GameState state) {
        statsPanel.setId(id);
        statsPanel.applyPlayersList(state.getPlayers().getPlayersList());
        gamePanel.applyScene(state);
    }

}
