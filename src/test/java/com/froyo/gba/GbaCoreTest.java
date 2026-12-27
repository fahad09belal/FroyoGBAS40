package com.froyo.gba;
import org.junit.Test;
import static org.junit.Assert.*;
public final class GbaCoreTest {
 @Test public void keypadUsesActiveLowBits(){
  GbaInput keys=new GbaInput();assertEquals(0x03ff,keys.readKeyInput());keys.press(GbaInput.A|GbaInput.LEFT);assertEquals(0x03ff&~(GbaInput.A|GbaInput.LEFT),keys.readKeyInput());keys.release(GbaInput.A);assertFalse(keys.isPressed(GbaInput.A));
 }
 @Test public void workRamMirrors(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.write32(0x02000000,0x12345678);assertEquals(0x12345678,mem.read32(0x02040000));mem.write16(0x03000000,0xabcd);assertEquals(0xabcd,mem.read16(0x03008000));
 }
 @Test public void videoHalfwordAndTilePixel(){
  GbaMemory mem=new GbaMemory(new GbaInput());mem.writeIo16(0,0x0100);mem.writeIo16(8,0x0100);
  mem.write16(0x05000002,0x001f);mem.write16(0x06000000,0x0001);mem.write16(0x06000800,0);
  GbaVideo video=new GbaVideo(mem);assertEquals(0xfff80000,video.renderFrame()[0]);
 }
 @Test public void sramCanBeExportedAndRestored(){
  GbaMemory a=new GbaMemory(new GbaInput());a.write8(0x0e000123,0x5a);byte[] saved=new byte[32768];a.copySram(saved);
  GbaMemory b=new GbaMemory(new GbaInput());b.loadSram(saved);assertEquals(0x5a,b.read8(0x0e000123));
 }
}
