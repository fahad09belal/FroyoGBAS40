package com.froyo.gba;

/** Small BIOS-call compatibility layer; unsupported SWIs remain unimplemented. */
public final class GbaBios {
 private final GbaMemory mem;
 public GbaBios(GbaMemory m){mem=m;}
 public void initialize(int[] r){
  for(int i=0;i<16;i++)r[i]=0;
  r[13]=0x03007f00;
  r[14]=0;
  r[15]=0x08000000;
  mem.writeIo16(0x000,0x0000);
  mem.writeIo16(0x004,0x0000);
  mem.writeIo16(0x006,0x0000);
  mem.writeIo16(0x008,0x0000);mem.writeIo16(0x00a,0x0000);
  mem.writeIo16(0x00c,0x0000);mem.writeIo16(0x00e,0x0000);
  mem.writeIo16(0x100,0x0000);mem.writeIo16(0x104,0x0000);
  mem.writeIo16(0x108,0x0000);mem.writeIo16(0x10c,0x0000);
  mem.writeIo16(0x200,0x0000);mem.writeIo16(0x202,0xffff);
  mem.writeIo16(0x204,0x0000);mem.writeIo16(0x208,0x0000);
  mem.writeIo16(0x130,0x03ff);
  mem.writeIo16(0x300,0x0001);
 }
 public boolean execute(int swi,int[] r){
  switch(swi&255){
   case 0x01: mem.resetMemory(r[0]); return true;
   case 0x02: case 0x03: return true; // HALT/STOP are currently non-blocking placeholders.
   case 0x04: case 0x05: {int mask=swi==5?1:r[1];mem.writeIo16(0x202,mask);return true;}
   case 0x06: case 0x07: {
    int a=swi==7?r[1]:r[0],b=swi==7?r[0]:r[1];if(b==0){r[0]=a>=0?0x7fffffff:0x80000000;r[1]=a;}
    else{r[0]=a/b;r[1]=a%b;}r[3]=r[0]<0?-r[0]:r[0];return true;
   }
   case 0x08: r[0]=(int)Math.sqrt(r[0]&0xffffffffL);return true;
   case 0x0b: transfer(r[0],r[1],r[2],false);return true;
   case 0x0c: transfer(r[0],r[1],r[2],true);return true;
   default:return false;
  }
 }
 private void transfer(int source,int dest,int control,boolean fast){
  boolean word=(control&0x04000000)!=0||fast,fill=(control&0x01000000)!=0;
  int count=control&0x001fffff;if(fast)count=(count+7)&~7;
  if(count>0x100000)count=0x100000;
  if(word){int value=mem.read32(source);for(int i=0;i<count;i++){mem.write32(dest,value);if(!fill)source+=4;dest+=4;}}
  else{int value=mem.read16(source);for(int i=0;i<count;i++){mem.write16(dest,value);if(!fill)source+=2;dest+=2;}}
 }
}
