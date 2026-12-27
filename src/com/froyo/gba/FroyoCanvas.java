package com.froyo.gba;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/**
 * Lightweight display/input shell.
 * No GBA emulation is implemented in this class yet.
 */
public final class FroyoCanvas extends Canvas implements Runnable {
    private Thread loopThread;
    private volatile boolean running;
    private volatile boolean paused;
    private int frameCounter;
    private int paintCounter;

    public FroyoCanvas() {
        setFullScreenMode(true);
    }

    public synchronized void start() {
        if (loopThread == null) {
            running = true;
            paused = false;
            loopThread = new Thread(this);
            loopThread.start();
        } else {
            paused = false;
            notifyAll();
        }
    }

    public synchronized void pause() {
        paused = true;
    }

    public synchronized void shutdown() {
        running = false;
        paused = false;
        notifyAll();
        loopThread = null;
    }

    public void run() {
        while (running) {
            if (paused) {
                synchronized (this) {
                    try {
                        wait(100);
                    } catch (InterruptedException ignored) {
                    }
                }
                continue;
            }

            // TODO: Advance the GBA core by emulated time here.
            frameCounter++;

            // Presentation is deliberately decoupled from emulation.
            // Later frame-skip settings will control repaint frequency only.
            if ((frameCounter & 1) == 0) {
                repaint();
                serviceRepaints();
            }

            try {
                Thread.sleep(1);
            } catch (InterruptedException ignored) {
            }
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        g.setColor(0x000000);
        g.fillRect(0, 0, w, h);
        g.setColor(0xFFFFFF);
        g.drawString("FroyoGBA S40", w / 2, h / 2 - 8,
                Graphics.HCENTER | Graphics.TOP);
        g.drawString("Performance shell", w / 2, h / 2 + 8,
                Graphics.HCENTER | Graphics.TOP);
        paintCounter++;
    }

    protected void keyPressed(int keyCode) {
        int gameAction = getGameAction(keyCode);
        // TODO: Map phone keys to GBA controls:
        // arrows = D-pad; FIRE = A; softkeys/number keys = B, Start, Select.
        // Store key state in a fixed primitive bit mask (no per-key objects).
    }

    protected void keyReleased(int keyCode) {
        // TODO: Clear the corresponding GBA key bit.
    }
}
