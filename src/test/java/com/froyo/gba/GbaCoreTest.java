package com.froyo.gba;
import org.junit.Test;
import static org.junit.Assert.*;
public final class GbaCoreTest {
 @Test public void cpuFetchesAndExecutesCartridgeInstruction(){
  byte[] rom=new byte[256];
  rom[0]=(byte)0x2a;rom[1]=0x00;rom[2]=(byte)0xa0;rom[3]=(byte)0xe3;
  GbaMemory mem=new GbaMemory(new GbaInput());mem.loadRom(rom);
  Arm7Cpu cpu=new Arm7Cpu(mem);cpu.runInstructions(1);
  assertEquals(42,cpu.register(0));
 }
 @Test public void cpuStartsCartridgeInSystemModeWithStack(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.loadRom(new byte[256]);
  Arm7Cpu cpu=new Arm7Cpu(mem);
  assertEquals(0x08000000,cpu.register(15));
  assertEquals(0x03007f00,cpu.register(13));
  assertEquals(0x1f,cpu.cpsr()&31);
 }
 @Test public void loadingRomProducesInitialBackdropFrame(){
  GbaMachine machine=new GbaMachine();byte[] rom=new byte[256];
  machine.loadRom(rom);
  assertEquals(0xff000000, machine.frame()[0]);
 }
 @Test public void keypadUsesActiveLowBits(){
  GbaInput keys=new GbaInput();assertEquals(0x03ff,keys.readKeyInput());keys.press(GbaInput.A|GbaInput.LEFT);assertEquals(0x03ff&~(GbaInput.A|GbaInput.LEFT),keys.readKeyInput());keys.release(GbaInput.A);assertFalse(keys.isPressed(GbaInput.A));
 }
 @Test public void workRamMirrors(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.write32(0x02000000,0x12345678);assertEquals(0x12345678,mem.read32(0x02040000));mem.write16(0x03000000,0xabcd);assertEquals(0xabcd,mem.read16(0x03008000));
 }
 @Test public void videoHalfwordAndTilePixel(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.writeIo16(0,0x0100);mem.writeIo16(8,0x0100);
  mem.write16(0x05000002,0x001f);mem.write16(0x06000000,0x0001);mem.write16(0x06000800,0);
  assertEquals(0xfff80000,new GbaVideo(mem).renderFrame()[0]);
 }
 @Test public void spriteLayerRendersWhenObjIsEnabled(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.writeIo16(0,0x1000);
  mem.write16(0x05000202,0x001f);mem.write16(0x06010000,0x0001);
  mem.write16(0x07000000,0);mem.write16(0x07000002,0);mem.write16(0x07000004,0);
  assertEquals(0xfff80000,new GbaVideo(mem).renderFrame()[0]);
 }
 @Test public void timerOverflowRaisesPendingInterrupt(){
  GbaMemory mem=new GbaMemory(new GbaInput());GbaTiming timing=new GbaTiming(mem);
  mem.setIo16(0x100,0xfffe);mem.writeIo16(0x102,0xc0);mem.setIo16(0x200,8);mem.setIo16(0x208,1);
  timing.advanceCycles(2);assertEquals(8,mem.readIo16(0x202)&8);
 }
 @Test public void immediateDmaCopiesHalfword(){
  GbaMemory mem=new GbaMemory(new GbaInput());GbaTiming timing=new GbaTiming(mem);
  mem.write16(0x02000000,0x5aa5);
  mem.setIo16(0x0b0,0);mem.setIo16(0x0b2,0x0200);mem.setIo16(0x0b4,0);mem.setIo16(0x0b6,0x0300);
  mem.setIo16(0x0b8,1);mem.setIo16(0x0ba,0x8000);
  timing.advanceCycles(1);assertEquals(0x5aa5,mem.read16(0x03000000));
 }
 @Test public void skippedRenderStillAdvancesMachine(){
  GbaMachine machine=new GbaMachine();machine.loadRom(new byte[192]);
  assertNull(machine.step(false));assertNotNull(machine.step(true));
 }
 @Test public void saveTypeDetectionRecognizesSram(){
  byte[] rom=new byte[256];byte[] marker="SRAM_V".getBytes();System.arraycopy(marker,0,rom,0xa0,marker.length);
  GbaMachine machine=new GbaMachine();machine.loadRom(rom);assertTrue(machine.hasSramSave());assertTrue(machine.saveKey().startsWith("FGBA_"));
 }
 @Test public void saveTypeDetectionDoesNotPretendEepromIsSram(){
  byte[] rom=new byte[256];byte[] marker="EEPROM_V".getBytes();System.arraycopy(marker,0,rom,0xa0,marker.length);
  GbaMachine machine=new GbaMachine();machine.loadRom(rom);assertFalse(machine.hasSramSave());
 }
 @Test public void sramCanBeExportedAndRestored(){
  GbaMemory a=new GbaMemory(new GbaInput());a.write8(0x0e000123,0x5a);byte[] saved=new byte[32768];a.copySram(saved);
  GbaMemory b=new GbaMemory(new GbaInput());b.loadSram(saved);assertEquals(0x5a,b.read8(0x0e000123));
 }
}