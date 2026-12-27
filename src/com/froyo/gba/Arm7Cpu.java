package com.froyo.gba;

/**
 * ARM7TDMI interpreter foundation. Implements condition evaluation, ARM
 * data-processing and branch instructions plus a small Thumb subset.
 * Unimplemented encodings are counted and treated as NOPs during bring-up.
 * This is not yet a complete or timing-accurate ARM7TDMI core.
 */
public final class Arm7Cpu {
    private final GbaMemory mem;
    private final int[] r=new int[16];
    private int cpsr;
    private int thumb;
    private int unsupported;
    public Arm7Cpu(GbaMemory memory) { mem=memory; reset(); }
    public void reset() {
        for(int i=0;i<16;i++) r[i]=0;
        cpsr=0xd3; thumb=0; unsupported=0;
        r[15]=0x08000000;
    }
    public int register(int n) { return r[n&15]; }
    public int unsupportedCount() { return unsupported; }
    public void runInstructions(int count) {
        for(int i=0;i<count;i++) {
            if(thumb!=0) stepThumb(); else stepArm();
        }
    }
    private boolean condition(int c) {
        boolean n=(cpsr&0x80000000)!=0, z=(cpsr&0x40000000)!=0;
        boolean carry=(cpsr&0x20000000)!=0, v=(cpsr&0x10000000)!=0;
        switch(c) {
            case 0:return z; case 1:return !z; case 2:return carry;
            case 3:return !carry; case 4:return n; case 5:return !n;
            case 6:return v; case 7:return !v; case 8:return carry&&!z;
            case 9:return !carry||z; case 10:return n==v;
            case 11:return n!=v; case 12:return !z&&(n==v);
            case 13:return z||(n!=v); case 14:return true; default:return false;
        }
    }
    private void stepArm() {
        int pc=r[15], op=mem.read32(pc); r[15]=pc+4;
        if(!condition(op>>>28)) return;
        if((op&0x0ffffff0)==0x012fff10) {
            int target=r[op&15]; thumb=target&1; r[15]=target&~1; return;
        }
        if((op&0x0e000000)==0x0a000000) {
            int off=op&0x00ffffff; if((off&0x00800000)!=0) off|=0xff000000;
            if((op&0x01000000)!=0) r[14]=r[15];
            r[15]=r[15]+(off<<2); return;
        }
        if((op&0x0c000000)==0) {
            int opcode=(op>>>21)&15, rn=(op>>>16)&15, rd=(op>>>12)&15;
            int a=r[rn], b=operand2(op), result=0, write=true;
            switch(opcode) {
                case 0:result=a&b;break; case 1:result=a^b;break;
                case 2:result=a-b;break; case 3:result=b-a;break;
                case 4:result=a+b;break; case 5:result=a+b+((cpsr>>>29)&1);break;
                case 8:result=a&b;write=false;break; case 9:result=a^b;write=false;break;
                case 10:result=a-b;write=false;break; case 11:result=a+b;write=false;break;
                case 12:result=a|b;break; case 13:result=b;break;
                case 14:result=a&~b;break; case 15:result=~b;break;
                default:unsupported++;return;
            }
            if((op&0x00100000)!=0 || !write) setNZ(result);
            if(write) { if(rd==15) r[15]=result&~3; else r[rd]=result; }
            return;
        }
        unsupported++;
    }
    private int operand2(int op) {
        if((op&0x02000000)!=0) return rotate(op&255,((op>>>8)&15)*2);
        int rm=op&15, shift=(op>>>7)&31, type=(op>>>5)&3, value=r[rm];
        if((op&0x10)!=0) { unsupported++; return value; }
        if(type==0) return value<<shift;
        if(type==1) return shift==0?0:value>>>shift;
        if(type==2) return shift==0?(value>>31):value>>shift;
        return shift==0?value:((value>>>shift)|(value<<(32-shift)));
    }
    private int rotate(int v,int n) { return n==0?v:(v>>>n)|(v<<(32-n)); }
    private void setNZ(int v) {
        cpsr=(cpsr&0x3fffffff)|(v&0x80000000);
        if(v==0)cpsr|=0x40000000;
    }
    private void stepThumb() {
        int pc=r[15], op=mem.read16(pc); r[15]=pc+2;
        if((op&0xf800)==0xe000) {
            int off=op&0x7ff; if((off&0x400)!=0)off|=~0x7ff;
            r[15]=r[15]+(off<<1); return;
        }
        if((op&0xf800)==0x2000) {
            int rd=(op>>>8)&7, imm=op&255; r[rd]=imm; setNZ(imm); return;
        }
        if((op&0xf800)==0x2800) {
            int rd=(op>>>8)&7; setNZ(r[rd]-(op&255)); return;
        }
        if((op&0xf800)==0x3000) {
            int rd=(op>>>8)&7; r[rd]+=op&255; setNZ(r[rd]); return;
        }
        if((op&0xf800)==0x3800) {
            int rd=(op>>>8)&7; r[rd]-=op&255; setNZ(r[rd]); return;
        }
        if((op&0xf000)==0xd000 && ((op>>>8)&15)<14) {
            int cond=(op>>>8)&15;
            if(condition(cond)) { int off=op&255; if((off&128)!=0)off|=~255; r[15]=r[15]+(off<<1); }
            return;
        }
        if((op&0xff00)==0x4700) {
            int target=r[(op>>>3)&15]; thumb=target&1; r[15]=target&~1; return;
        }
        unsupported++;
    }
}
