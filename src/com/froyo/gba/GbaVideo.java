package com.froyo.gba;

/** Software PPU: bitmap modes 3-5 and first-pass 4bpp/8bpp text BG0. */
public final class GbaVideo {
 public static final int WIDTH=240,HEIGHT=160;
 private final GbaMemory mem; private final int[] pixels=new int[WIDTH*HEIGHT];
 public GbaVideo(GbaMemory m){mem=m;}
 public int[] renderFrame(){int dc=mem.readIo16(0),mode=dc&7;
  if(mode==3)mode3();else if(mode==4)mode4((dc&0x10)!=0);else if(mode==5)mode5((dc&0x10)!=0);
  else if((mode==0||mode==1)&&(dc&0x0100)!=0)textBg0();
  else clear();
  return pixels;
 }
 private void mode3(){for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readVram16(i<<1));}
 private void mode4(boolean page){int start=page?0xa000:0;for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readPalette16(mem.read8(0x06000000+start+i)<<1));}
 private void mode5(boolean page){int start=page?0xa000:0;for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){if(x<160&&y<128)pixels[y*WIDTH+x]=color(mem.readVram16(start+((y*160+x)<<1)));else pixels[y*WIDTH+x]=0xff000000;}}
 private void textBg0(){
  int cnt=mem.readIo16(8),charBase=((cnt>>>2)&3)*0x4000,screenBase=((cnt>>>8)&31)*0x800;
  boolean eight=(cnt&0x80)!=0;int size=(cnt>>>14)&3;
  int width=(size==1||size==3)?512:256,height=(size==2||size==3)?512:256;
  int hofs=mem.readIo16(0x10)&511,vofs=mem.readIo16(0x12)&511;
  int backdrop=color(mem.readPalette16(0));
  for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){
   int sx=(x+hofs)%width,sy=(y+vofs)%height,tx=sx>>>3,ty=sy>>>3;
   int block=(ty>>>5)*(width>>>8)+(tx>>>5);
   int map=screenBase+block*0x800+(((ty&31)*32+(tx&31))<<1);
   int entry=mem.readVram16(map),tile=entry&1023;
   int px=sx&7,py=sy&7;if((entry&0x400)!=0)px=7-px;if((entry&0x800)!=0)py=7-py;
   int index;
   if(eight)index=mem.read8(0x06000000+charBase+tile*64+py*8+px);
   else{int packed=mem.read8(0x06000000+charBase+tile*32+py*4+(px>>>1));index=(px&1)==0?packed&15:(packed>>>4)&15;index+=((entry>>>12)&15)*16;}
   pixels[y*WIDTH+x]=index==0?backdrop:color(mem.readPalette16(index<<1));
  }
 }
 private int color(int c){int r=(c&31)<<3,g=((c>>>5)&31)<<3,b=((c>>>10)&31)<<3;return 0xff000000|(r<<16)|(g<<8)|b;}
 private void clear(){for(int i=0;i<pixels.length;i++)pixels[i]=0xff000000;}
}
