package com.froyo.gba;

/** GBA subsystem coordinator. Frame timing remains an approximation. */
public final class GbaMachine {
 private final GbaInput input=new GbaInput();
 private final GbaMemory memory=new GbaMemory(input);
 private final GbaVideo video=new GbaVideo(memory);
 private final Arm7Cpu cpu=new Arm7Cpu(memory);
 private final GbaTiming timing=new GbaTiming(memory);
 private boolean loaded;
 public void loadRom(byte[] rom){memory.loadRom(rom);cpu.reset();timing.reset();loaded=true;}
 public boolean isLoaded(){return loaded;} public GbaInput input(){return input;}
 public int[] frame(){if(!loaded)return video.renderFrame();cpu.runInstructions(12000);timing.advanceCycles(48000);return video.renderFrame();}
 public int romSize(){return memory.romSize();}
 public int unsupportedInstructions(){return cpu.unsupportedCount();}
 public void exportSram(byte[] out){memory.copySram(out);}
 public void importSram(byte[] in){memory.loadSram(in);}
}
