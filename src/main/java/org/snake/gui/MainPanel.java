package org.snake.gui;

import me.ippolitov.fit.snakes.SnakesProto;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class MainPanel extends JPanel {

    private static final int SCALE = 25;
    private static final String LOADING_MSG = "Waiting ...";
    private final int w;
    private final int h;

    public MainPanel(int w, int h) {
        this.h = h;
        this.w = w;
        this.setPreferredSize(new Dimension(w * SCALE + 5, h * SCALE + 5));
        this.setBackground(Color.BLACK);
        this.setFocusable(true);
        this.requestFocus();
        this.requestFocusInWindow();
    }

    private List<SnakesProto.GameState.Snake> snakes;
    private List<SnakesProto.GameState.Coord> foods;

    public void applyScene(SnakesProto.GameState state) {

        snakes = state.getSnakesList();
        foods = state.getFoodsList();
        this.repaint();
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        GradientPaint gradient = new GradientPaint(0, 0, new Color(10, 10, 30),
                w * SCALE, h * SCALE, new Color(30, 30, 50));
        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, w * SCALE, h * SCALE);

        if (snakes == null || foods == null) {
            paintLoadingScreen(g);
            return;
        }
        paintField(g);
        paintSnakes(g);
        paintFoods(g);
    }

    private void paintLoadingScreen(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(new Color(255, 255, 255, 180));
        Font font = new Font("Arial", Font.BOLD, 16);
        g2d.setFont(font);

        int strW = g2d.getFontMetrics().stringWidth(LOADING_MSG);
        int x = (w * SCALE - strW) / 2;
        int y = h / 2 * SCALE;

        // Фон для текста
        g2d.setColor(new Color(0, 0, 0, 150));
        g2d.fillRoundRect(x - 10, y - 20, strW + 20, 40, 10, 10);

        // Текст
        g2d.setColor(Color.WHITE);
        g2d.drawString(LOADING_MSG, x, y);
    }

    private final Colors colors = new Colors();

    private void paintSnakes(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (SnakesProto.GameState.Snake snake : snakes) {
            int id = snake.getPlayerId();
            Color snakeColor = colors.getColor(id % 10);

            GradientPaint gradient = new GradientPaint(0, 0, snakeColor.brighter(),
                    0, SCALE, snakeColor.darker());
            g2d.setPaint(gradient);
            int x = 0;
            int y = 0;
            boolean isHead = true;

            for (SnakesProto.GameState.Coord point : snake.getPointsList()) {
                x += point.getX();
                y += point.getY();
                if (x < 0) x += w;
                if (x >= w) x %= w;
                if (y < 0) y += h;
                if (y >= h) y %= h;
                if (isHead) {

                    g2d.fillOval(x*SCALE - 1, y*SCALE - 1, SCALE + 2, SCALE + 2);
                    g2d.setColor(Color.WHITE);
                    g2d.drawOval(x*SCALE - 1, y*SCALE - 1, SCALE + 2, SCALE + 2);
                    g2d.setPaint(gradient);

                    isHead = false;
                } else {
                    // Тело - обычные овалы
                    g2d.fillOval(x*SCALE, y*SCALE, SCALE, SCALE);
                }
            }
        }
    }

    private void paintFoods(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (SnakesProto.GameState.Coord food : foods) {

            GradientPaint foodGradient = new GradientPaint(
                    food.getX()*SCALE, food.getY()*SCALE, Color.RED.brighter(),
                    food.getX()*SCALE + SCALE, food.getY()*SCALE + SCALE, Color.RED.darker()
            );
            g2d.setPaint(foodGradient);
            g2d.fillOval(food.getX()*SCALE, food.getY()*SCALE, SCALE, SCALE);

            g2d.setColor(new Color(255, 255, 255, 100));
            g2d.fillOval(food.getX()*SCALE + 3, food.getY()*SCALE + 3, SCALE/3, SCALE/3);
        }
    }

    private void paintField(Graphics g){
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(new Color(100, 100, 100, 50));
        g2d.setStroke(new BasicStroke(0.5f));

        for (int i = 0; i <= w; i++) {
            g2d.drawLine(i*SCALE, 0, i*SCALE, h*SCALE);
        }
        for (int j = 0; j <= h; j++) {
            g2d.drawLine(0, j*SCALE, w*SCALE, j*SCALE);
        }
    }
}
