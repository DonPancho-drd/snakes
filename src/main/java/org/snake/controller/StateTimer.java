package org.snake.controller;

import lombok.AllArgsConstructor;
@AllArgsConstructor
public class StateTimer implements Runnable{

    private Core stateConstructor;
    private int delay;

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(delay);
                stateConstructor.releaseFreshState();

            }
        } catch (InterruptedException e) {
            System.out.println(e.getMessage());
        }
    }
}
