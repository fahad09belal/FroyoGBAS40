package com.froyo.gba;
import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;
/** Java ME application entry point. */
public final class FroyoGBAMidlet extends MIDlet {
    private FroyoCanvas canvas;
    private GbaMachine machine;
    public void startApp() {
        if(machine==null) {
            machine=new GbaMachine();
            byte[] rom=RomLoader.loadBundled(this);
            if(rom!=null) try { machine.loadRom(rom); GbaSaveStore.load(machine); } catch(Exception ignored) { }
        }
        if(canvas==null) canvas=new FroyoCanvas(machine);
        Display.getDisplay(this).setCurrent(canvas);
        canvas.start();
    }
    public void pauseApp() { if(canvas!=null) canvas.pause(); if(machine!=null&&machine.isLoaded())GbaSaveStore.save(machine); }
    public void destroyApp(boolean unconditional) {
        if(machine!=null&&machine.isLoaded())GbaSaveStore.save(machine);
        if(canvas!=null) { canvas.shutdown(); canvas=null; }
        machine=null;
    }
}