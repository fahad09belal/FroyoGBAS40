package com.froyo.gba;

/** First software renderer pass: bitmap modes 3, 4 and 5. */
public final class GbaVideo {
    public static final int WIDTH=240, HEIGHT=160;
    private final GbaMemory memory;
    private final int[] pixels=new int[WIDTH*HEIGHT];
    public GbaVideo(GbaMemory memory) { this.memory=memory; }
    public int[] renderFrame() {
        int dispcnt=memory.readIo16(0);
        int mode=dispcnt&7;
        int base=0; // Bitmap page select is DISPCNT bit 4 only.
        if(mode==3) renderMode3();
        else if(mode==4) renderMode4(base,(dispcnt&0x10)!=0);
        else if(mode==5) renderMode5(base,(dispcnt&0x10)!=0);
        else clear();
        return pixels;
    }
    private void renderMode3() {
        for(int i=0;i<pixels.length;i++) pixels[i]=color(memory.readVram16(i<<1));
    }
    private void renderMode4(int base,boolean page) {
        int start=base+(page?0xa000:0);
        for(int i=0;i<pixels.length;i++) {
            int index=memory.read8(0x06000000+start+i);
            pixels[i]=color(memory.readPalette16(index<<1));
        }
    }
    private void renderMode5(int base,boolean page) {
        int start=base+(page?0xa000:0);
        for(int y=0;y<HEIGHT;y++) for(int x=0;x<WIDTH;x++) {
            if(x<160 && y<128) pixels[y*WIDTH+x]=color(memory.readVram16(start+((y*160+x)<<1)));
            else pixels[y*WIDTH+x]=0xff000000;
        }
    }
    private int color(int bgr) {
        int r=(bgr&31)<<3, g=((bgr>>>5)&31)<<3, b=((bgr>>>10)&31)<<3;
        return 0xff000000|(r<<16)|(g<<8)|b;
    }
    private void clear() { for(int i=0;i<pixels.length;i++) pixels[i]=0xff000000; }
}
