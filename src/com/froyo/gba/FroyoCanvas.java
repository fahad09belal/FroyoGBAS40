package com.froyo.gba;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/** Speed-first phone display, keypad adapter and emulation loop. */
public final class FroyoCanvas extends Canvas implements Runnable {
    private final GbaMachine machine;
    private final GbaProfiler profiler=new GbaProfiler();
    private Thread loopThread;
    private volatile boolean running, paused;
    private int[] phonePixels=new int[128*160];
    private int frameCounter;
    public FroyoCanvas(GbaMachine gba) { machine=gba;setFullScreenMode(true); }
    public synchronized void start() {
        if(loopThread==null){running=true;paused=false;loopThread=new Thread(this);loopThread.start();}
        else{paused=false;notifyAll();}
    }
    public synchronized void pause(){paused=true;}
    public synchronized void shutdown(){running=false;paused=false;notifyAll();loopThread=null;}
    public void run(){
        while(running){
            long frameStart=System.currentTimeMillis();
            if(paused){synchronized(this){try{wait(100);}catch(InterruptedException e){}}continue;}
            boolean drawFrame=(frameCounter&1)==0;
            if(machine.isLoaded()){
                int[] source=machine.step(drawFrame);
                if(drawFrame&&source!=null){
                    int w=getWidth(),h=getHeight();
                    if(w>0&&h>0){
                        int outW=w<128?w:128,outH=h<160?h:160;
                        if(phonePixels.length!=outW*outH)phonePixels=new int[outW*outH];
                        for(int y=0;y<outH;y++){int sy=y*160/outH;for(int x=0;x<outW;x++)phonePixels[y*outW+x]=source[sy*240+(x*240/outW)];}
                    }
                }
            }
            frameCounter++;
            if(drawFrame){long elapsed=System.currentTimeMillis()-frameStart;profiler.recordFrame(elapsed);repaint();serviceRepaints();}
            long elapsed=System.currentTimeMillis()-frameStart,delay=17-elapsed;
            if(delay>0)try{Thread.sleep(delay);}catch(InterruptedException e){}
        }
    }
    protected void paint(Graphics g){
        int w=getWidth(),h=getHeight();g.setColor(0);g.fillRect(0,0,w,h);
        if(machine.isLoaded()){
            int dw=w<128?w:128,dh=h<160?h:160;
            if(phonePixels.length>=dw*dh)g.drawRGB(phonePixels,0,dw,(w-dw)/2,(h-dh)/2,dw,dh,false);
            g.setColor(0xffffff);g.drawString("FroyoGBA",2,2,Graphics.LEFT|Graphics.TOP);
            g.drawString("FPS "+profiler.framesPerSecond()+" U"+machine.unsupportedInstructions(),2,18,Graphics.LEFT|Graphics.TOP);
        }else{
            g.setColor(0xffffff);g.drawString("FroyoGBA S40",w/2,h/2-18,Graphics.HCENTER|Graphics.TOP);
            g.drawString("No game loaded",w/2,h/2+2,Graphics.HCENTER|Graphics.TOP);
            g.drawString("ROM loader: next stage",w/2,h/2+20,Graphics.HCENTER|Graphics.TOP);
        }
    }
    private int keyMask(int keyCode){
        int action=getGameAction(keyCode);
        if(action==LEFT)return GbaInput.LEFT;if(action==RIGHT)return GbaInput.RIGHT;
        if(action==UP)return GbaInput.UP;if(action==DOWN)return GbaInput.DOWN;
        if(action==FIRE)return GbaInput.A;
        if(keyCode=='5')return GbaInput.B;if(keyCode=='1')return GbaInput.SELECT;
        if(keyCode=='3')return GbaInput.START;if(keyCode=='7')return GbaInput.L;
        if(keyCode=='9')return GbaInput.R;return 0;
    }
    protected void keyPressed(int keyCode){int mask=keyMask(keyCode);if(mask!=0)machine.input().press(mask);}
    protected void keyReleased(int keyCode){int mask=keyMask(keyCode);if(mask!=0)machine.input().release(mask);}
}