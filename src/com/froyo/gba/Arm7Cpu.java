package com.froyo.gba;
/** ARM7TDMI interpreter bring-up core; this is a subset, not a complete or cycle-accurate CPU. */
public final class Arm7Cpu {
 private final GbaMemory mem; private final GbaBios bios; private final int[] r=new int[16]; private int cpsr,thumb,unsupported;
 public Arm7Cpu(GbaMemory m){mem=m;bios=new GbaBios(m);reset();}
 public void reset(){cpsr=0x1f;thumb=0;unsupported=0;bios.initialize(r);}
 public int register(int n){return r[n&15];} public int cpsr(){return cpsr;} public int unsupportedCount(){return unsupported;}
 public void runInstructions(int count){for(int i=0;i<count;i++){if(thumb!=0)stepThumb();else stepArm();}}
 private boolean cond(int c){boolean n=(cpsr&0x80000000)!=0,z=(cpsr&0x40000000)!=0,cy=(cpsr&0x20000000)!=0,v=(cpsr&0x10000000)!=0;
 switch(c){case 0:return z;case 1:return !z;case 2:return cy;case 3:return !cy;case 4:return n;case 5:return !n;case 6:return v;case 7:return !v;case 8:return cy&&!z;case 9:return !cy||z;case 10:return n==v;case 11:return n!=v;case 12:return !z&&(n==v);case 13:return z||(n!=v);case 14:return true;default:return false;}}
 private void stepArm(){int pc=r[15],op=mem.read32(pc);r[15]=pc+4;if(!cond(op>>>28))return;
 if((op&0x0ffffff0)==0x012fff10){int t=reg(op&15);thumb=t&1;r[15]=thumb!=0?(t&~1):(t&~3);return;}
 if((op&0x0f000000)==0x0f000000){if(!bios.execute(op&255,r))unsupported++;return;}
 if((op&0x0e000000)==0x0a000000){int off=op&0xffffff;if((off&0x800000)!=0)off|=0xff000000;if((op&0x01000000)!=0)r[14]=r[15];r[15]=r[15]+4+(off<<2);return;}
 if((op&0x0c000000)==0x04000000){loadStore(op);return;}
 if((op&0x0e000000)==0x08000000){blockTransfer(op);return;}
 if((op&0x0fb00ff0)==0x01000090){int rn=(op>>>16)&15,rd=(op>>>12)&15,rm=op&15,ad=reg(rn),v=mem.read32(ad);mem.write32(ad,reg(rm));r[rd]=v;return;}
 if((op&0x0f8000f0)==0x00800090){boolean signed=(op&0x00400000)!=0,acc=(op&0x00200000)!=0,set=(op&0x00100000)!=0;int hi=(op>>>16)&15,lo=(op>>>12)&15,rs=(op>>>8)&15,rm=op&15;long product=(signed?(long)reg(rm):(reg(rm)&0xffffffffL))*(signed?(long)reg(rs):(reg(rs)&0xffffffffL));if(acc)product+=((long)r[hi]<<32)|(r[lo]&0xffffffffL);r[lo]=(int)product;r[hi]=(int)(product>>>32);if(set){cpsr&=0x3fffffff;if(product==0)cpsr|=0x40000000;if(product<0)cpsr|=0x80000000;}return;}

 if((op&0x0e000090)==0x00000090){if((op&0x0fc000f0)==0x00000090)multiply(op);else halfTransfer(op);return;}
 if((op&0x0c000000)==0){int code=(op>>>21)&15,rn=(op>>>16)&15,rd=(op>>>12)&15,a=reg(rn),b=operand2(op),v=0;boolean wr=true;
 switch(code){case 0:v=a&b;break;case 1:v=a^b;break;case 2:v=a-b;break;case 3:v=b-a;break;case 4:v=a+b;break;case 5:v=a+b+((cpsr>>>29)&1);break;case 8:v=a&b;wr=false;break;case 9:v=a^b;wr=false;break;case 10:v=a-b;wr=false;break;case 11:v=a+b;wr=false;break;case 12:v=a|b;break;case 13:v=b;break;case 14:v=a&~b;break;case 15:v=~b;break;default:unsupported++;return;}
 if((op&0x00100000)!=0||!wr)setNZ(v);if(wr){if(rd==15)r[15]=v&~3;else r[rd]=v;}return;}unsupported++;}
 private void multiply(int op){int rm=reg(op&15),rs=reg((op>>>8)&15),rd=(op>>>16)&15,rn=(op>>>12)&15;int value=rm*rs;if((op&0x00200000)!=0)value+=reg(rn);r[rd]=value;if((op&0x00100000)!=0)setNZ(value);}
 private void halfTransfer(int op){boolean pre=(op&0x01000000)!=0,up=(op&0x00800000)!=0,imm=(op&0x00400000)!=0,wb=(op&0x00200000)!=0,load=(op&0x00100000)!=0;int rn=(op>>>16)&15,rd=(op>>>12)&15,kind=(op>>>5)&3,off=imm?(((op>>>8)&15)<<4)|(op&15):reg(op&15),base=reg(rn),adjusted=up?base+off:base-off,address=pre?adjusted:base,value=0;
 if(load){if(kind==1)value=mem.read16(address);else if(kind==2)value=(byte)mem.read8(address);else if(kind==3)value=(short)mem.read16(address);else{unsupported++;return;}if(rd==15)r[15]=value&~1;else r[rd]=value;}
 else if(kind==1)mem.write16(address,reg(rd));else{unsupported++;return;}
 if(wb||!pre)r[rn]=adjusted;
 }
 private void blockTransfer(int op){boolean pre=(op&0x01000000)!=0,up=(op&0x00800000)!=0,wb=(op&0x00200000)!=0,load=(op&0x00100000)!=0;int rn=(op>>>16)&15,list=op&65535,count=0;for(int i=0;i<16;i++)if((list&(1<<i))!=0)count++;if(count==0){unsupported++;return;}int base=reg(rn),address;if(up)address=base+(pre?4:0);else address=base-count*4+(pre?0:4);for(int i=0;i<16;i++)if((list&(1<<i))!=0){if(load){int value=mem.read32(address);if(i==15)r[15]=value&~3;else r[i]=value;}else mem.write32(address,i==15?r[15]+4:r[i]);address+=4;}if(wb)r[rn]=up?base+count*4:base-count*4;}
 private int reg(int n){return n==15?r[15]+4:r[n];}
 private int operand2(int op){if((op&0x02000000)!=0)return rotate(op&255,((op>>>8)&15)*2);int v=reg(op&15),s=(op>>>7)&31,t=(op>>>5)&3;if((op&16)!=0){unsupported++;return v;}if(t==0)return v<<s;if(t==1)return s==0?0:v>>>s;if(t==2)return s==0?v>>31:v>>s;return s==0?v:(v>>>s)|(v<<(32-s));}
 private int rotate(int v,int n){return n==0?v:(v>>>n)|(v<<(32-n));}
 private void loadStore(int op){boolean pre=(op&0x01000000)!=0,up=(op&0x00800000)!=0,bt=(op&0x00400000)!=0,wb=(op&0x00200000)!=0,load=(op&0x00100000)!=0;int rn=(op>>>16)&15,rd=(op>>>12)&15,base=reg(rn),off;
 if((op&0x02000000)==0)off=op&4095;else{int v=reg(op&15),s=(op>>>7)&31,t=(op>>>5)&3;off=t==0?v<<s:(t==1?(s==0?0:v>>>s):(t==2?(s==0?v>>31:v>>s):(s==0?v:(v>>>s)|(v<<(32-s)))));}
 int adjusted=up?base+off:base-off,address=pre?adjusted:base;
 if(load){int value=bt?mem.read8(address):mem.read32(address&~3);if(!bt&&(address&3)!=0)value=rotate(value,(address&3)*8);if(rd==15)r[15]=value&~3;else r[rd]=value;}
 else{int value=rd==15?r[15]+4:r[rd];if(bt)mem.write8(address,value);else mem.write32(address&~3,value);}
 if(wb||!pre)r[rn]=adjusted;}
 private void setNZ(int v){cpsr&=0x3fffffff;cpsr|=v&0x80000000;if(v==0)cpsr|=0x40000000;}
 private void stepThumb(){int pc=r[15],op=mem.read16(pc);r[15]=pc+2;
 if((op&0xf800)==0xe000){int off=op&2047;if((off&1024)!=0)off|=~2047;r[15]=r[15]+2+(off<<1);return;}
 if((op&0xf800)==0xb400){int list=op&255,address=r[13];for(int i=0;i<8;i++)if((list&(1<<i))!=0){address-=4;mem.write32(address,r[i]);}if((op&0x100)!=0){address-=4;mem.write32(address,r[14]);}r[13]=address;return;}
 if((op&0xf800)==0xbc00){int list=op&255,address=r[13];for(int i=0;i<8;i++)if((list&(1<<i))!=0){r[i]=mem.read32(address);address+=4;}if((op&0x100)!=0){r[15]=mem.read32(address)&~1;address+=4;}r[13]=address;return;}
 if((op&0xf000)==0xc000){boolean load=(op&0x0800)!=0;int rb=(op>>>8)&7,list=op&255,address=r[rb];for(int i=0;i<8;i++)if((list&(1<<i))!=0){if(load)r[i]=mem.read32(address);else mem.write32(address,r[i]);address+=4;}if(!load||list==0)r[rb]=address;return;}
 if((op&0xf000)==0x9000){boolean load=(op&0x0800)!=0;int rd=(op>>>8)&7,address=r[13]+((op&255)<<2);if(load)r[rd]=mem.read32(address);else mem.write32(address,r[rd]);return;}
 if((op&0xf000)==0xa000){int rd=(op>>>8)&7,base=(op&0x0800)!=0?r[13]:((r[15]+2)&~3);r[rd]=base+((op&255)<<2);return;}
 if((op&0xf800)==0xb000){int amount=(op&127)<<2;if((op&0x80)!=0)r[13]-=amount;else r[13]+=amount;return;}
 if((op&0xf000)==0xd000&&((op>>>8)&15)<14){int off=op&255;if((off&128)!=0)off|=~255;if(cond((op>>>8)&15))r[15]=r[15]+2+(off<<1);return;}
 if((op&0xf800)==0x4800){int rd=(op>>>8)&7,ad=((r[15]+2)&~3)+((op&255)<<2);r[rd]=mem.read32(ad);return;}
 if((op&0xf000)==0x6000){boolean byteOp=(op&0x1000)!=0,load=(op&0x0800)!=0;int imm=(op>>>6)&31,rb=(op>>>3)&7,rd=op&7,ad=r[rb]+(byteOp?imm:imm<<2);if(load)r[rd]=byteOp?mem.read8(ad):mem.read32(ad&~3);else if(byteOp)mem.write8(ad,r[rd]);else mem.write32(ad&~3,r[rd]);return;}
 if((op&0xf200)==0x5000){int kind=(op>>>9)&7,ro=(op>>>6)&7,rb=(op>>>3)&7,rd=op&7,ad=r[rb]+r[ro];switch(kind){case 0:mem.write32(ad&~3,r[rd]);break;case 1:mem.write16(ad,r[rd]);break;case 2:mem.write8(ad,r[rd]);break;case 3:r[rd]=(byte)mem.read8(ad);break;case 4:r[rd]=mem.read32(ad&~3);break;case 5:r[rd]=(short)mem.read16(ad);break;case 6:r[rd]=mem.read8(ad);break;case 7:r[rd]=mem.read16(ad);break;}return;}
 if((op&0xf000)==0x8000){boolean load=(op&0x0800)!=0;int ad=r[(op>>>3)&7]+(((op>>>6)&31)<<1),rd=op&7;if(load)r[rd]=mem.read16(ad);else mem.write16(ad,r[rd]);return;}
 if((op&0xf800)==0x1800){int rd=op&7,rs=(op>>>3)&7,rn=(op>>>6)&7;int operand=(op&0x0400)!=0?(op>>>6)&7:r[rn];if((op&0x0200)!=0)r[rd]=r[rs]-operand;else r[rd]=r[rs]+operand;setNZ(r[rd]);return;}
 if((op&0xe000)==0x0000){int kind=(op>>>11)&3;if(kind<3){int amount=(op>>>6)&31,rs=(op>>>3)&7,rd=op&7,value=r[rs];if(kind==0)r[rd]=value<<amount;else if(kind==1)r[rd]=amount==0?0:value>>>amount;else r[rd]=amount==0?(value>>31):value>>amount;setNZ(r[rd]);return;}}
 if((op&0xfc00)==0x4000){int kind=(op>>>6)&15,rs=(op>>>3)&7,rd=op&7,a=r[rd],b=r[rs],v=a;switch(kind){case 0:v=a&b;break;case 1:v=a^b;break;case 2:v=a<<(b&255);break;case 3:v=a>>>(b&255);break;case 4:v=a>>(b&255);break;case 5:v=a+b+((cpsr>>>29)&1);break;case 6:v=a-b-(((cpsr>>>29)&1)^1);break;case 7:v=(a>>>(b&31))|(a<<((32-(b&31))&31));break;case 8:v=a&b;setNZ(v);return;case 9:v=-b;break;case 10:v=a-b;setNZ(v);return;case 11:v=a+b;setNZ(v);return;case 12:v=a|b;break;case 13:v=a*b;break;case 14:v=a&~b;break;case 15:v=~b;break;}r[rd]=v;setNZ(v);return;}
 if((op&0xfc00)==0x4400){int kind=(op>>>8)&3,rd=(op&7)|((op>>>4)&8),rs=(op>>>3)&15;if(kind==0){int v=reg(rd)+reg(rs);if(rd==15)r[15]=v&~1;else r[rd]=v;}else if(kind==1)setNZ(reg(rd)-reg(rs));else if(kind==2){int v=reg(rs);if(rd==15)r[15]=v&~1;else r[rd]=v;}else{int v=reg(rs);thumb=v&1;r[15]=thumb!=0?(v&~1):(v&~3);}return;}
 if((op&0xf800)==0x2000){int rd=(op>>>8)&7;r[rd]=op&255;setNZ(r[rd]);return;}
 if((op&0xf800)==0x2800){int rd=(op>>>8)&7;setNZ(r[rd]-(op&255));return;}
 if((op&0xf800)==0x3000){int rd=(op>>>8)&7;r[rd]+=op&255;setNZ(r[rd]);return;}
 if((op&0xf800)==0x3800){int rd=(op>>>8)&7;r[rd]-=op&255;setNZ(r[rd]);return;}
 if((op&0xff00)==0x4700){int t=r[(op>>>3)&15];thumb=t&1;r[15]=thumb!=0?(t&~1):(t&~3);return;}
 if((op&0xf800)==0xf000){int off=op&0x7ff;if((off&0x400)!=0)off|=~0x7ff;r[14]=r[15]+(off<<12);return;}
 if((op&0xf800)==0xf800){int target=r[14]+((op&0x7ff)<<1);r[14]=(r[15]-2)|1;r[15]=target&~1;return;}
 if((op&0xff00)==0xbe00){return;}
 if((op&0xff00)==0xdf00){if(!bios.execute(op&255,r))unsupported++;return;}
 unsupported++;}
}