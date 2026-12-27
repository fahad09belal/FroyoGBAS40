package com.froyo.gba;

/** GBA subsystem coordinator. Frame timing remains an approximation. */
public final class GbaMachine {
 private final GbaInput input=new GbaInput();
 private final GbaMemory memory=new GbaMemory(input);
 private final GbaVideo video=new GbaVideo(memory);
 private final Arm7Cpu cpu=new Arm7Cpu(memory);
 private final GbaTiming timing=new GbaTiming(memory);
 private boolean loaded;
 public void loadRom(byte[] rom){memory.loadRom(rom);memory.resetForBoot();cpu.reset();timing.reset();loaded=true;}
 public boolean isLoaded(){return loaded;} public GbaInput input(){return input;}
 public int[] frame(){return step(true);}
 /** CPU/timers always advance; render=false skips only PPU drawing work. */
 public int[] step(boolean render){if(!loaded)return render?video.renderFrame():null;cpu.runInstructions(12000);timing.advanceCycles(48000);return render?video.renderFrame():null;}
 public int romSize(){return memory.romSize();}
 public int unsupportedInstructions(){return cpu.unsupportedCount();}
 public boolean hasSramSave(){return memory.detectSaveType()==1;}
 public String saveKey(){return memory.cartridgeKey();}
 public void exportSram(byte[] out){memory.copySram(out);}
 public void importSram(byte[] in){memory.loadSram(in);}
}