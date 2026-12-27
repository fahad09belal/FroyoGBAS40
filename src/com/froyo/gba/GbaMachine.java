package com.froyo.gba;

/**
 * Hardware coordinator. The current CPU is an instruction-core foundation;
 * full cycle timing, interrupts, DMA, audio and tile/sprite PPU are not yet
 * complete, so commercial game compatibility is not claimed.
 */
public final class GbaMachine {
    private final GbaInput input=new GbaInput();
    private final GbaMemory memory=new GbaMemory(input);
    private final GbaVideo video=new GbaVideo(memory);
    private final Arm7Cpu cpu=new Arm7Cpu(memory);
    private boolean loaded;
    public void loadRom(byte[] rom) {
        memory.loadRom(rom);
        cpu.reset();
        loaded=true;
    }
    public boolean isLoaded() { return loaded; }
    public GbaInput input() { return input; }
    public int[] frame() {
        if(!loaded) return video.renderFrame();
        // A frame budget placeholder. Replace with cycle-accurate scanline scheduler.
        cpu.runInstructions(12000);
        return video.renderFrame();
    }
}
