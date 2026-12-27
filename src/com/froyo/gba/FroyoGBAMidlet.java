package com.froyo.gba;

import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;

/** Entry point for FroyoGBA S40. */
public final class FroyoGBAMidlet extends MIDlet {
    private FroyoCanvas canvas;

    public void startApp() {
        if (canvas == null) {
            canvas = new FroyoCanvas();
        }
        Display.getDisplay(this).setCurrent(canvas);
        canvas.start();
    }

    public void pauseApp() {
        if (canvas != null) {
            canvas.pause();
        }
    }

    public void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.shutdown();
            canvas = null;
        }
    }
}
