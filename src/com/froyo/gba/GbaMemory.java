package com.froyo.gba;
/** Compact GBA address-space backing store; some bus and IO timing remains approximate. */
public final class GbaMemory {
 public static final int EWRAM=0x02000000,IWRAM=0x03000000,IO=0x04000000,PALETTE=0x05000000,VRAM=0x06000000,OAM=0x07000000,ROM=0x08000000,SRAM=0x0e000000;
 private final byte[] ewram=new byte[262144],iwram=new byte[32768],io=new byte[1024],palette=new byte[1024],vram=new byte[98304],oam=new byte[1024],sram=new byte[32768];
 private byte[] rom; private final GbaInput input;
 public GbaMemory(GbaInput keys){input=keys;}
 public void loadRom(byte[] data){if(data==null||data.length<192)throw new IllegalArgumentException("Invalid GBA ROM");rom=data;}
 public void resetForBoot(){clear(ewram);clear(iwram);clear(io);clear(palette);clear(vram);clear(oam);} public boolean hasRom(){return rom!=null;} public int romSize(){return rom==null?0:rom.length;}
 public int detectSaveType(){if(rom==null)return 0;if(contains("FLASH1M_V"))return 4;if(contains("FLASH512_V")||contains("FLASH_V"))return 3;if(contains("EEPROM_V"))return 2;if(contains("SRAM_V"))return 1;return 0;}
 private boolean contains(String marker){byte[] key=marker.getBytes();for(int i=0;i<=rom.length-key.length;i++){int j=0;while(j<key.length&&rom[i+j]==key[j])j++;if(j==key.length)return true;}return false;}
 public String cartridgeKey(){int h=1;if(rom!=null){for(int i=0xa0;i<0xb0&&i<rom.length;i++)h=31*h+(rom[i]&255);}return "FGBA_"+Integer.toHexString(h);}
 public int read8(int address){int a=address&0x0fffffff;
  if(a>=0x02000000&&a<0x03000000)return ewram[(a-0x02000000)&0x3ffff]&255;
  if(a>=0x03000000&&a<0x04000000)return iwram[(a-0x03000000)&0x7fff]&255;
  if(a>=0x04000000&&a<0x04000400){if(a==0x04000130)return input.readKeyInput()&255;if(a==0x04000131)return(input.readKeyInput()>>>8)&255;return io[a-0x04000000]&255;}
  if(a>=0x05000000&&a<0x06000000)return palette[(a-0x05000000)&1023]&255;
  if(a>=0x06000000&&a<0x07000000)return vram[vramOffset(a)]&255;
  if(a>=0x07000000&&a<0x08000000)return oam[(a-0x07000000)&1023]&255;
  if(a>=0x08000000&&a<0x0e000000&&rom!=null)return rom[(a-0x08000000)%rom.length]&255;
  if(a>=0x0e000000&&a<0x10000000)return sram[(a-0x0e000000)&32767]&255;
  return 0;
 }
 public int read16(int a){return read8(a)|(read8(a+1)<<8);} public int read32(int a){return read16(a)|(read16(a+2)<<16);}
 public void write8(int address,int value){int a=address&0x0fffffff,v=value&255;
  if(a>=0x02000000&&a<0x03000000)ewram[(a-0x02000000)&0x3ffff]=(byte)v;
  else if(a>=0x03000000&&a<0x04000000)iwram[(a-0x03000000)&0x7fff]=(byte)v;
  else if(a>=0x04000000&&a<0x04000400){int o=a-0x04000000;if(o==0x202||o==0x203)io[o]=(byte)((io[o]&255)&~v);else if(o!=0x130&&o!=0x131)io[o]=(byte)v;}
  else if(a>=0x05000000&&a<0x06000000){int o=((a-0x05000000)&1023)&~1;palette[o]=(byte)v;palette[o+1]=(byte)v;}
  else if(a>=0x06000000&&a<0x07000000){int o=vramOffset(a)&~1;vram[o]=(byte)v;vram[o+1]=(byte)v;}
  else if(a>=0x0e000000&&a<0x10000000)sram[(a-0x0e000000)&32767]=(byte)v;
  // GBA ignores byte writes to OAM.
 }
 public void write16(int a,int v){int ad=a&0x0fffffff;
  if(ad>=0x02000000&&ad<0x03000000){int o=(ad-0x02000000)&0x3ffff;ewram[o]=(byte)v;ewram[(o+1)&0x3ffff]=(byte)(v>>>8);return;}
  if(ad>=0x03000000&&ad<0x04000000){int o=(ad-0x03000000)&0x7fff;iwram[o]=(byte)v;iwram[(o+1)&0x7fff]=(byte)(v>>>8);return;}
  if(ad>=0x04000000&&ad<0x04000400){int o=ad-0x04000000;if(o==0x202){io[o]=(byte)((io[o]&255)&~v);io[o+1]=(byte)((io[o+1]&255)&~(v>>>8));}else if(o==4){io[o]=(byte)((io[o]&7)|(v&0xf8));io[o+1]=(byte)(v>>>8);}else if(o!=6&&o!=0x130&&o!=0x131){io[o]=(byte)v;io[o+1]=(byte)(v>>>8);}return;}
  if(ad>=0x05000000&&ad<0x06000000){int o=(ad-0x05000000)&1023;palette[o]=(byte)v;palette[(o+1)&1023]=(byte)(v>>>8);return;}
  if(ad>=0x06000000&&ad<0x07000000){int o=vramOffset(ad);vram[o]=(byte)v;vram[(o+1)%vram.length]=(byte)(v>>>8);return;}
  if(ad>=0x07000000&&ad<0x08000000){int o=(ad-0x07000000)&1023;oam[o]=(byte)v;oam[(o+1)&1023]=(byte)(v>>>8);return;}
  if(ad>=0x0e000000&&ad<0x10000000){int o=(ad-0x0e000000)&32767;sram[o]=(byte)v;sram[(o+1)&32767]=(byte)(v>>>8);}
 }
 public void write32(int a,int v){write16(a,v);write16(a+2,v>>>16);}
 public int readIo16(int o){return read16(IO+o);} public void writeIo16(int o,int v){write16(IO+o,v);} public void setIo16(int o,int v){io[o]=(byte)v;io[o+1]=(byte)(v>>>8);}
 public int readPalette16(int o){return read16(PALETTE+o);} public int readVram16(int o){return read16(VRAM+o);} public int readOam16(int o){return read16(OAM+o);}
 public void resetMemory(int flags){
  if((flags&1)!=0)clear(ewram);
  if((flags&2)!=0)clear(iwram);
  if((flags&4)!=0)clear(palette);
  if((flags&8)!=0)clear(vram);
  if((flags&16)!=0)clear(oam);
 }
 private void clear(byte[] data){for(int i=0;i<data.length;i++)data[i]=0;}
 public void copySram(byte[] out){if(out==null||out.length<sram.length)throw new IllegalArgumentException("SRAM buffer too small");System.arraycopy(sram,0,out,0,sram.length);}
 public void loadSram(byte[] in){if(in==null)throw new IllegalArgumentException("SRAM data missing");System.arraycopy(in,0,sram,0,in.length<sram.length?in.length:sram.length);}
 private int vramOffset(int a){int o=(a-0x06000000)&0x1ffff;if(o>=0x18000)o-=0x8000;return o%vram.length;}
}