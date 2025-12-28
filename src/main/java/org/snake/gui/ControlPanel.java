package org.snake.gui;

import org.snake.controller.MainController;
import org.snake.gui.view.ControlView;
import org.snake.protocol.GameInfo;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.HashSet;

public class ControlPanel extends JPanel implements ControlView {

    private JPanel buttons;
    private JPanel otherBoards;
    private JCheckBox isViewer = new JCheckBox();

    private MainController masterController;

    public ControlPanel(MainController controller) {
        this.masterController = controller;

        this.setPreferredSize(new Dimension(400, 400));

        initButtonsPanel();
        initOtherBoardsPanel();

        this.add(buttons);
        this.add(otherBoards);


        isViewer.setText("Connect as viewer");
        this.add(isViewer);


    }

    private void initButtonsPanel() {
        buttons = new JPanel();
        buttons.setBorder(new LineBorder(Color.LIGHT_GRAY));
        buttons.setPreferredSize(new Dimension(325, 40));

        JButton start = new JButton("New Game");
        JButton quit = new JButton("Quit");

        start.addActionListener(actionEvent -> {
            masterController.startGame();
        });

        quit.addActionListener(actionEvent -> {
            masterController.stopGame();
        });

        buttons.add(start);
        buttons.add(quit);
    }


    private JList<GameInfo> otherGames;

    private void initOtherBoardsPanel() {
        otherBoards = new JPanel();
        otherBoards.setLayout(new BorderLayout());
        otherBoards.setBorder(new LineBorder(Color.LIGHT_GRAY));
        otherBoards.setPreferredSize(new Dimension(325, 200));

        otherGames = new JList<>();
        otherGames.setFixedCellWidth(300);
        otherGames.setDragEnabled(false);
        otherGames.addListSelectionListener(e -> {
                    if(!otherGames.getValueIsAdjusting()) {
                        masterController.connect(otherGames.getSelectedValue(), isViewer.isSelected());
                    }
                }
        );
        otherBoards.add(otherGames, BorderLayout.NORTH);

    }

    @Override
    public void updateGames(HashSet<GameInfo> games) {
        GameInfo[] gamesArr = games.toArray(new GameInfo[0]);
        otherGames.setListData(gamesArr);
    }
}
