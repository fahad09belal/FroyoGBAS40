package com.froyo.gba;

/**
 * Compact GBA memory map. This first pass provides mapped RAM, ROM and
 * framebuffer regions; timing, BIOS protection, mirrors and IO side effects
 * are progressively implemented by the machine.
 */
public final class GbaMemory {
    public static final int EWRAM=0x02000000, IWRAM=0x03000000;
    public static final int IO=0x04000000, PALETTE=0x05000000;
    public static final int VRAM=0x06000000, OAM=0x07000000;
    public static final int ROM=0x08000000, SRAM=0x0e000000;
    private final byte[] ewram=new byte[256*1024];
    private final byte[] iwram=new byte[32*1024];
    private final byte[] io=new byte[1024];
    private final byte[] palette=new byte[1024];
    private final byte[] vram=new byte[96*1024];
    private final byte[] oam=new byte[1024];
    private final byte[] sram=new byte[32*1024];
    private byte[] rom;
    private final GbaInput input;
    public GbaMemory(GbaInput input) { this.input=input; }
    public void loadRom(byte[] data) {
        if(data==null || data.length<192) throw new IllegalArgumentException("Invalid GBA ROM");
        rom=data;
    }
    public boolean hasRom() { return rom!=null; }
    public int romSize() { return rom==null?0:rom.length; }
    public int read8(int address) {
        int a=address & 0x0fffffff;
        if(a>=0x02000000 && a<0x02040000) return ewram[(a-0x02000000)&0x3ffff]&255;
        if(a>=0x03000000 && a<0x03008000) return iwram[(a-0x03000000)&0x7fff]&255;
        if(a>=0x04000000 && a<0x04000400) {
            if(a==0x04000130) return input.readKeyInput()&255;
            if(a==0x04000131) return (input.readKeyInput()>>>8)&255;
            return io[a-0x04000000]&255;
        }
        if(a>=0x05000000 && a<0x05000400) return palette[(a-0x05000000)&1023]&255;
        if(a>=0x06000000 && a<0x06018000) return vram[vramOffset(a)]&255;
        if(a>=0x07000000 && a<0x07000400) return oam[(a-0x07000000)&1023]&255;
        if(a>=0x08000000 && a<0x0e000000 && rom!=null) return rom[(a-0x08000000)%rom.length]&255;
        if(a>=0x0e000000 && a<0x0e010000) return sram[(a-0x0e000000)&32767]&255;
        return 0;
    }
    public int read16(int a) { return read8(a) | (read8(a+1)<<8); }
    public int read32(int a) { return read16(a) | (read16(a+2)<<16); }
    public void write8(int address,int value) {
        int a=address & 0x0fffffff, v=value&255;
        if(a>=0x02000000 && a<0x02040000) ewram[(a-0x02000000)&0x3ffff]=(byte)v;
        else if(a>=0x03000000 && a<0x03008000) iwram[(a-0x03000000)&0x7fff]=(byte)v;
        else if(a>=0x04000000 && a<0x04000400) io[a-0x04000000]=(byte)v;
        else if(a>=0x05000000 && a<0x05000400) palette[(a-0x05000000)&1023]=(byte)v;
        else if(a>=0x06000000 && a<0x06018000) vram[vramOffset(a)]=(byte)v;
        else if(a>=0x07000000 && a<0x07000400) oam[(a-0x07000000)&1023]=(byte)v;
        else if(a>=0x0e000000 && a<0x0e010000) sram[(a-0x0e000000)&32767]=(byte)v;
    }
    public void write16(int a,int v) { write8(a,v); write8(a+1,v>>>8); }
    public void write32(int a,int v) { write16(a,v); write16(a+2,v>>>16); }
    public int readIo16(int offset) { return read16(0x04000000+offset); }
    public int readPalette16(int offset) { return read16(0x05000000+offset); }
    public int readVram16(int offset) { return read16(0x06000000+offset); }
    public int readOam16(int offset) { return read16(0x07000000+offset); }
    private int vramOffset(int a) {
        int o=(a-0x06000000)&0x1ffff;
        if(o>=0x18000) o-=0x8000;
        return o%vram.length;
    }
}
