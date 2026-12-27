package com.froyo.gba;

/**
 * GBA software PPU foundation: text BG0-3, affine BG2/3, bitmap modes,
 * window masks, color effects, and regular/affine OBJ rendering.
 * Some edge cases (mosaic, OBJ-window composition and exact fetch timing) remain approximate.
 */
public final class GbaVideo {
 public static final int WIDTH=240,HEIGHT=160;
 private final GbaMemory mem;
 private final int[] pixels=new int[WIDTH*HEIGHT];
 private final int[] top=new int[WIDTH*HEIGHT], second=new int[WIDTH*HEIGHT], topLayer=new int[WIDTH*HEIGHT], secondLayer=new int[WIDTH*HEIGHT];
 private int dispcnt,mode;
 private static final int[] SIZE_W={8,16,32,64};
 private static final int[] OBJ_W={16,32,32,64},OBJ_H={8,8,16,32};
 private static final int[] OBJ_VW={8,8,16,32},OBJ_VH={16,32,32,64};
 public GbaVideo(GbaMemory m){mem=m;}
 public int[] renderFrame(){
  dispcnt=mem.readIo16(0);mode=dispcnt&7;
  if(mode==3)mode3();else if(mode==4)mode4((dispcnt&0x10)!=0);else if(mode==5)mode5((dispcnt&0x10)!=0);
  else if(mode<=2)renderLayered();else clear();
  return pixels;
 }
 private void mode3(){for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readVram16(i<<1));}
 private void mode4(boolean page){int start=page?0xa000:0;for(int i=0;i<pixels.length;i++)pixels[i]=color(mem.readPalette16(mem.read8(0x06000000+start+i)<<1));}
 private void mode5(boolean page){int start=page?0xa000:0;for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++)pixels[y*WIDTH+x]=(x<160&&y<128)?color(mem.readVram16(start+((y*160+x)<<1))):0xff000000;}
 private void renderLayered(){
  int backdrop=color(mem.readPalette16(0));
  for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){
   int win=windowMask(x,y),best=backdrop,prio=4,layer=5,secondColor=backdrop,secondPrio=5,secondId=5;
   for(int bg=0;bg<4;bg++){
    if((win&(1<<bg))==0||(dispcnt&(0x100<<bg))==0)continue;
    if((mode==0)||(mode==1&&bg<2)||(mode==1&&bg==2)||(mode==2&&bg>=2)){
     int c=bg==2&&mode>=1?affinePixel(bg,x,y):((bg==3&&mode==2)?affinePixel(bg,x,y):textPixel(bg,x,y));
     if(c!=-1){int p=mem.readIo16(8+bg*2)&3;if(p<prio||(p==prio&&bg<layer)){secondColor=best;secondPrio=prio;secondId=layer;best=c;prio=p;layer=bg;}else if(p<secondPrio){secondColor=c;secondPrio=p;secondId=bg;}}
    }
   }
   int obj=objPixel(x,y,win);
   if(obj>=0){int op=obj>>>24,oc=obj&0xffffff;if(op<prio||(op==prio&&layer==5)){secondColor=best;secondPrio=prio;secondId=layer;best=0xff000000|oc;prio=op;layer=4;}else if(op<secondPrio){secondColor=oc;secondPrio=op;secondId=4;}}
   top[y*WIDTH+x]=best;second[y*WIDTH+x]=secondColor;topLayer[y*WIDTH+x]=layer;secondLayer[y*WIDTH+x]=secondId;
   pixels[y*WIDTH+x]=applyEffects(best,secondColor,layer,secondId,win);
  }
 }
 private int windowMask(int x,int y){
  if((dispcnt&0xe000)==0)return 0x3f;
  int w0=0x3f,w1=0x3f,out=0x3f;
  if((dispcnt&0x2000)!=0&&insideWindow(x,y,0x044,0x040)){int v=mem.readIo16(0x48);return v&0x3f;}
  if((dispcnt&0x4000)!=0&&insideWindow(x,y,0x046,0x042)){int v=mem.readIo16(0x4a);return v&0x3f;}
  if((dispcnt&0x8000)!=0){int v=mem.readIo16(0x4c);out=v&0x3f;}
  return out;
 }
 private boolean insideWindow(int x,int y,int yReg,int xReg){int yr=mem.readIo16(yReg),xr=mem.readIo16(xReg);int topY=(yr>>>8)&255,bottom=yr&255,left=(xr>>>8)&255,right=xr&255;boolean yy=topY<=bottom?(y>=topY&&y<bottom):(y>=topY||y<bottom);boolean xx=left<=right?(x>=left&&x<right):(x>=left||x<right);return yy&&xx;}
 private int textPixel(int bg,int x,int y){
  int cnt=mem.readIo16(8+bg*2),size=(cnt>>>14)&3,w=(size==1||size==3)?512:256,h=(size>=2)?512:256;
  int hx=mem.readIo16(0x10+bg*4)&511,vy=mem.readIo16(0x12+bg*4)&511;
  int sx=(x+hx)%w,sy=(y+vy)%h,tx=sx>>>3,ty=sy>>>3;
  int block=(ty>>>5)*(w>>>8)+(tx>>>5),map=((cnt>>>8)&31)*0x800+block*0x800+(((ty&31)*32+(tx&31))<<1);
  int entry=mem.readVram16(map),tile=entry&1023,px=sx&7,py=sy&7;
  if((entry&0x400)!=0)px=7-px;if((entry&0x800)!=0)py=7-py;
  int charBase=((cnt>>>2)&3)*0x4000,index;
  if((cnt&0x80)!=0)index=mem.read8(0x06000000+charBase+tile*64+py*8+px);
  else{int packed=mem.read8(0x06000000+charBase+tile*32+py*4+(px>>>1));index=((px&1)==0?packed&15:(packed>>>4)&15)+(((entry>>>12)&15)*16);}
  return index==0?-1:color(mem.readPalette16(index<<1));
 }
 private int affinePixel(int bg,int x,int y){
  int cnt=mem.readIo16(8+bg*2),sizeCode=(cnt>>>14)&3,size=128<<sizeCode;
  int base=bg==2?0x20:0x30,pa=(short)mem.readIo16(base),pb=(short)mem.readIo16(base+2),pc=(short)mem.readIo16(base+4),pd=(short)mem.readIo16(base+6);
  int refX=sign28(readReg32(base+8)),refY=sign28(readReg32(base+12));
  int sx=(refX+pa*x+pb*y)>>8,sy=(refY+pc*x+pd*y)>>8;
  if((cnt&0x2000)!=0){sx&=size-1;sy&=size-1;}else if(sx<0||sy<0||sx>=size||sy>=size)return -1;
  int map=((cnt>>>8)&31)*0x800+(sy>>>3)*(size>>>3)+(sx>>>3),tile=mem.read8(0x06000000+map);
  int index=mem.read8(0x06000000+(((cnt>>>2)&3)*0x4000)+tile*64+(sy&7)*8+(sx&7));
  return index==0?-1:color(mem.readPalette16(index<<1));
 }
 private int readReg32(int o){return mem.readIo16(o)|(mem.readIo16(o+2)<<16);}
 private int sign28(int v){return (v<<4)>>4;}
 private int objPixel(int x,int y,int win){
  if((dispcnt&0x1000)==0||(win&0x10)==0)return -1;
  int chosen=-1,chosenP=4,chosenMode=0;
  for(int n=0;n<128;n++){
   int a=n*8,a0=mem.readOam16(a),a1=mem.readOam16(a+2),a2=mem.readOam16(a+4);
   boolean affine=(a0&0x0100)!=0,doubleSize=affine&&(a0&0x0200)!=0;
   if(!affine&&(a0&0x0200)!=0)continue;
   int shape=(a0>>>14)&3;if(shape==3)continue;int sz=(a1>>>14)&3,w,h;
   if(shape==0){w=SIZE_W[sz];h=w;}else if(shape==1){w=OBJ_W[sz];h=OBJ_H[sz];}else{w=OBJ_VW[sz];h=OBJ_VH[sz];}
   int bw=doubleSize?w*2:w,bh=doubleSize?h*2:h;
   int ox=a1&511,oy=a0&255;if(ox>=256)ox-=512;if(oy>=160)oy-=256;
   if(x<ox||x>=ox+bw||y<oy||y>=oy+bh)continue;
   int p=(a2>>>10)&3;if(p>chosenP)continue;
   int lx=x-ox,ly=y-oy,tx,ty;
   if(affine){int cx=bw/2,cy=bh/2,dx=lx-cx,dy=ly-cy,mat=(a1>>>9)&31,pa=(short)mem.readOam16(mat*32+6),pb=(short)mem.readOam16(mat*32+14),pc=(short)mem.readOam16(mat*32+22),pd=(short)mem.readOam16(mat*32+30);int u=((pa*dx+pb*dy)>>8)+w/2,v=((pc*dx+pd*dy)>>8)+h/2;if(u<0||v<0||u>=w||v>=h)continue;tx=u;ty=v;}
   else{if((a1&0x1000)!=0)lx=w-1-lx;if((a1&0x2000)!=0)ly=h-1-ly;tx=lx;ty=ly;}
   boolean eight=(a0&0x2000)!=0;int tile=a2&1023,tw=w>>>3,tn;
   if((dispcnt&0x40)!=0)tn=tile+((ty>>>3)*tw+(tx>>>3))*(eight?2:1);else tn=tile+(ty>>>3)*32+(tx>>>3)*(eight?2:1);
   int pix;if(eight)pix=mem.read8(0x06010000+tn*32+(ty&7)*8+(tx&7));else{int q=mem.read8(0x06010000+tn*32+(ty&7)*4+((tx&7)>>>1));pix=((tx&1)==0?q&15:(q>>>4)&15)+(((a2>>>12)&15)*16);}
   if(pix==0)continue;
   int pal=eight?0x200+(pix<<1):0x200+(pix<<1),rgb=color(mem.readPalette16(pal));
   chosen=(p<<24)|(rgb&0xffffff);chosenP=p;chosenMode=(a0>>>10)&3;
  }
  return chosen;
 }
 private int applyEffects(int c,int under,int layer,int underLayer,int win){
  if((win&0x20)==0)return c;
  int control=mem.readIo16(0x50),effect=(control>>>6)&3;boolean first=(control&(1<<layer))!=0,secondTarget=(control&(1<<(8+underLayer)))!=0;
  if(effect==1&&first&&secondTarget)return blend(c,under,mem.readIo16(0x52)&31,(mem.readIo16(0x52)>>>8)&31);
  if(effect==2&&first)return brighten(c,mem.readIo16(0x54)&31);
  if(effect==3&&first)return darken(c,mem.readIo16(0x54)&31);
  return c;
 }
 private int blend(int a,int b,int eva,int evb){if(eva>16)eva=16;if(evb>16)evb=16;int r=Math.min(31,(((a>>>19)&31)*eva+((b>>>19)&31)*evb)>>4),g=Math.min(31,(((a>>>11)&31)*eva+((b>>>11)&31)*evb)>>4),bl=Math.min(31,(((a>>>3)&31)*eva+((b>>>3)&31)*evb)>>4);return 0xff000000|(r<<19)|(g<<11)|(bl<<3);}
 private int brighten(int c,int k){if(k>16)k=16;int r=(c>>>16)&255,g=(c>>>8)&255,b=c&255;r+=((255-r)*k)>>4;g+=((255-g)*k)>>4;b+=((255-b)*k)>>4;return 0xff000000|(r<<16)|(g<<8)|b;}
 private int darken(int c,int k){if(k>16)k=16;int r=(c>>>16)&255,g=(c>>>8)&255,b=c&255;r-=((r*k)>>4);g-=((g*k)>>4);b-=((b*k)>>4);return 0xff000000|(r<<16)|(g<<8)|b;}
 private int color(int c){int r=(c&31)<<3,g=((c>>>5)&31)<<3,b=((c>>>10)&31)<<3;return 0xff000000|(r<<16)|(g<<8)|b;}
 private void clear(){for(int i=0;i<pixels.length;i++)pixels[i]=0xff000000;}
}
