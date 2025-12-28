package org.snake.gui;

import java.awt.*;

public class Colors {
    private final Color[] colors = {
            new Color(255, 105, 180),
            new Color(255, 165, 0),
            new Color(255, 215, 0),
            new Color(50, 205, 50),
            new Color(0, 191, 255),
            new Color(138, 43, 226),
            new Color(255, 20, 147),
            new Color(0, 255, 255),
            new Color(100, 10, 50),
            new Color(144, 238, 144)
    };


    public Color getColor(int i) {
        if (i > 9 || i < 0) {
            return colors[0];
        }
        return colors[i];
    }

}