package com.froyo.gba;

/** Software PPU: bitmap modes 3-5, text BG0 and basic non-affine OBJ sprites. */
public final class GbaVideo {
 public static final int WIDTH=240,HEIGHT=160;
 private final GbaMemory mem;private final int[] pixels=new int[WIDTH*HEIGHT];
 private int mode,dispcnt,bg0cnt,charBase,screenBase,bgWidth,bgHeight,hofs,vofs;private boolean bg0Enabled,bg8;
 public GbaVideo(GbaMemory m){mem=m;}
 public int[] renderFrame(){dispcnt=mem.readIo16(0);mode=dispcnt&7;bg0Enabled=false;
  if(mode==3)mode3();else if(mode==4)mode4((dispcnt&0x10)!=0);else if(mode==5)mode5((dispcnt&0x10)!=0);
  else if(mode==0||mode==1){bg0Enabled=(dispcnt&0x0100)!=0;if(bg0Enabled)textBg0();else clear();}
  else clear();
  if(mode<=5)drawObjects();
  return pixels;
 }
 private void mode3(){for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readVram16(i<<1));}
 private void mode4(boolean page){int start=page?0xa000:0;for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readPalette16(mem.read8(0x06000000+start+i)<<1));}
 private void mode5(boolean page){int start=page?0xa000:0;for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){if(x<160&&y<128)pixels[y*WIDTH+x]=color(mem.readVram16(start+((y*160+x)<<1)));else pixels[y*WIDTH+x]=0xff000000;}}
 private void setupBg(){bg0cnt=mem.readIo16(8);charBase=((bg0cnt>>>2)&3)*0x4000;screenBase=((bg0cnt>>>8)&31)*0x800;bg8=(bg0cnt&0x80)!=0;int size=(bg0cnt>>>14)&3;bgWidth=(size==1||size==3)?512:256;bgHeight=(size==2||size==3)?512:256;hofs=mem.readIo16(0x10)&511;vofs=mem.readIo16(0x12)&511;}
 private int bgIndexAt(int x,int y){int sx=(x+hofs)%bgWidth,sy=(y+vofs)%bgHeight,tx=sx>>>3,ty=sy>>>3,block=(ty>>>5)*(bgWidth>>>8)+(tx>>>5),map=screenBase+block*0x800+(((ty&31)*32+(tx&31))<<1),entry=mem.readVram16(map),tile=entry&1023,px=sx&7,py=sy&7;if((entry&0x400)!=0)px=7-px;if((entry&0x800)!=0)py=7-py;
  if(bg8)return mem.read8(0x06000000+charBase+tile*64+py*8+px);
  int packed=mem.read8(0x06000000+charBase+tile*32+py*4+(px>>>1));int index=(px&1)==0?packed&15:(packed>>>4)&15;return index+(((entry>>>12)&15)*16);
 }
 private void textBg0(){setupBg();int backdrop=color(mem.readPalette16(0));for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){int index=bgIndexAt(x,y);pixels[y*WIDTH+x]=index==0?backdrop:color(mem.readPalette16(index<<1));}}
 private void drawObjects(){
  if((dispcnt&0x1000)==0)return;
  int bgPriority=bg0Enabled?(bg0cnt&3):4;
  for(int priority=3;priority>=0;priority--)for(int n=127;n>=0;n--){
   int base=n*8,a0=mem.readOam16(base),a1=mem.readOam16(base+2),a2=mem.readOam16(base+4);
   if((a0&0x0100)!=0||(a0&0x0200)!=0)continue;
   int shape=(a0>>>14)&3;if(shape==3)continue;
   int size=(a1>>>14)&3,w,h;
   if(shape==0){int[] d={8,16,32,64};w=d[size];h=d[size];}
   else if(shape==1){int[] ws={16,32,32,64},hs={8,8,16,32};w=ws[size];h=hs[size];}
   else{int[] ws={8,8,16,32},hs={16,32,32,64};w=ws[size];h=hs[size];}
   int x=a1&511,y=a0&255;if(x>=256)x-=512;if(y>=160)y-=256;
   int objMode=(a0>>>10)&3;if(objMode==2)continue;
   int p=(a2>>>10)&3;if(p!=priority)continue;
   boolean eight=(a0&0x2000)!=0,flipX=(a1&0x1000)!=0,flipY=(a1&0x2000)!=0;
   int tile=a2&1023,tilesWide=w>>>3,baseOffset=0x06010000;
   for(int sy=0;sy<h;sy++){int dy=y+sy;if(dy<0||dy>=HEIGHT)continue;int py=flipY?h-1-sy:sy;
    for(int sx=0;sx<w;sx++){int dx=x+sx;if(dx<0||dx>=WIDTH)continue;
     if(bg0Enabled&&p>bgPriority&&bgIndexAt(dx,dy)!=0)continue;
     int px=flipX?w-1-sx:sx,tx=px>>>3,ty=py>>>3,ix=px&7,iy=py&7;
     int tileNumber;
     if((dispcnt&0x40)!=0)tileNumber=tile+(ty*tilesWide+tx)*(eight?2:1);
     else tileNumber=tile+ty*32+tx*(eight?2:1);
     int index;
     if(eight)index=mem.read8(baseOffset+tileNumber*32+iy*8+ix);
     else{int packed=mem.read8(baseOffset+tileNumber*32+iy*4+(ix>>>1));index=(ix&1)==0?packed&15:(packed>>>4)&15;index+=((a2>>>12)&15)*16;}
     if(index!=0){int palOffset=(eight?0x200:0x200)+(index<<1);pixels[dy*WIDTH+dx]=color(mem.readPalette16(palOffset));}
    }
   }
  }
 }
 private int color(int c){int r=(c&31)<<3,g=((c>>>5)&31)<<3,b=((c>>>10)&31)<<3;return 0xff000000|(r<<16)|(g<<8)|b;}
 private void clear(){for(int i=0;i<pixels.length;i++)pixels[i]=0xff000000;}
}
