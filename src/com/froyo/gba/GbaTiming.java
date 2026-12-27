package com.froyo.gba;

/**
 * Scanline/timer/interrupt/DMA scheduler. CPU cycle input is currently an
 * estimate supplied by the interpreter; exact per-opcode timings are pending.
 */
public final class GbaTiming {
 public static final int CYCLES_PER_LINE=1232,LINES_PER_FRAME=228,VISIBLE_LINES=160,CYCLES_PER_FRAME=280896,HBLANK_START=960;
 private final GbaMemory mem; private final int[] timer=new int[4],prescale=new int[4]; private final boolean[] timerStarted=new boolean[4],dmaRan=new boolean[4];
 private int line,lineCycles; private boolean inHblank,inVblank;
 public GbaTiming(GbaMemory m){mem=m;reset();}
 public void reset(){for(int i=0;i<4;i++){timer[i]=0;prescale[i]=0;timerStarted[i]=false;dmaRan[i]=false;}line=0;lineCycles=0;inHblank=false;inVblank=false;mem.setIo16(4,0);mem.setIo16(6,0);mem.setIo16(0x202,0);mem.setIo16(0x200,0);mem.setIo16(0x208,0);}
 public void advanceCycles(int cycles){
  if(cycles<0)return;
  runDma(0);
  while(cycles>0){
   int next= inHblank?CYCLES_PER_LINE-lineCycles:(line<VISIBLE_LINES?HBLANK_START-lineCycles:CYCLES_PER_LINE-lineCycles);
   if(next<=0)next=CYCLES_PER_LINE-lineCycles;
   int step=cycles<next?cycles:next;
   tickTimers(step);lineCycles+=step;cycles-=step;
   if(line<VISIBLE_LINES&&!inHblank&&lineCycles>=HBLANK_START){
    inHblank=true;mem.setIo16(4,mem.readIo16(4)|2);runDma(2);
    if((mem.readIo16(4)&0x10)!=0)raiseIrq(1);
   }
   if(lineCycles>=CYCLES_PER_LINE)nextLine();
  }
 }
 private void nextLine(){
  lineCycles=0;inHblank=false;mem.setIo16(4,mem.readIo16(4)&~2);line++;
  if(line>=LINES_PER_FRAME){line=0;inVblank=false;mem.setIo16(4,mem.readIo16(4)&~1);}
  if(line==VISIBLE_LINES){inVblank=true;mem.setIo16(4,mem.readIo16(4)|1);if((mem.readIo16(4)&8)!=0)raiseIrq(0);runDma(1);}
  mem.setIo16(6,line);
  int ds=mem.readIo16(4)&~4;int compare=(ds>>>8)&255;
  if(line==compare){ds|=4;if((ds&0x20)!=0)raiseIrq(2);}
  mem.setIo16(4,ds);
 }
 private void raiseIrq(int bit){mem.setIo16(0x202,mem.readIo16(0x202)|(1<<bit));if((mem.readIo16(0x200)&(1<<bit))!=0&&(mem.readIo16(0x208)&1)!=0)mem.setIo16(0x300,1);}
 private void tickTimers(int cycles){int[] div={1,64,256,1024};for(int i=0;i<4;i++){
  int ctl=mem.readIo16(0x102+i*4);if((ctl&0x80)==0){timerStarted[i]=false;continue;}
  if(!timerStarted[i]){timer[i]=mem.readIo16(0x100+i*4);prescale[i]=0;timerStarted[i]=true;}
  if(i>0&&(ctl&4)!=0)continue;
  prescale[i]+=cycles;int d=div[ctl&3];
  while(prescale[i]>=d){prescale[i]-=d;if(++timer[i]>65535){timer[i]=mem.readIo16(0x100+i*4);if((ctl&0x40)!=0)raiseIrq(3+i);if(i<3)tickCascade(i+1);}}
  mem.setIo16(0x100+i*4,timer[i]);
 }}
 private void tickCascade(int i){if(i>=4)return;int ctl=mem.readIo16(0x102+i*4);if((ctl&0x84)!=0x84)return;if(++timer[i]>65535){timer[i]=mem.readIo16(0x100+i*4);if((ctl&0x40)!=0)raiseIrq(3+i);tickCascade(i+1);}mem.setIo16(0x100+i*4,timer[i]);}
 private void runDma(int timing){for(int ch=0;ch<4;ch++){
  int b=0x0b0+ch*12,ctl=mem.readIo16(b+10);boolean on=(ctl&0x8000)!=0;if(!on){dmaRan[ch]=false;continue;}
  int mode=(ctl>>>12)&3;if(mode!=timing)continue;if(mode==0&&dmaRan[ch])continue;
  int src=mem.readIo16(b)|(mem.readIo16(b+2)<<16),dst=mem.readIo16(b+4)|(mem.readIo16(b+6)<<16),count=mem.readIo16(b+8);
  if(count==0)count=ch==3?65536:16384;
  boolean word=(ctl&0x0400)!=0;int step=word?4:2,sm=(ctl>>>7)&3,dm=(ctl>>>5)&3;
  for(int n=0;n<count;n++){if(word)mem.write32(dst,mem.read32(src));else mem.write16(dst,mem.read16(src));if(sm==0)src+=step;else if(sm==1)src-=step;if(dm==0||dm==3)dst+=step;else if(dm==1)dst-=step;}
  mem.setIo16(b,src&65535);mem.setIo16(b+2,src>>>16);if(dm!=3){mem.setIo16(b+4,dst&65535);mem.setIo16(b+6,dst>>>16);}
  if((ctl&0x4000)!=0)raiseIrq(8+ch);
  if(mode==0&&(ctl&0x0200)==0)mem.setIo16(b+10,ctl&0x7fff);
  dmaRan[ch]=true;
 }}
}
