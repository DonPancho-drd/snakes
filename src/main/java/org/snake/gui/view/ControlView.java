package org.snake.gui.view;

import org.snake.protocol.GameInfo;

import java.util.HashSet;

public interface ControlView {
    void updateGames(HashSet<GameInfo> games);
}
