package com.froyo.gba;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
/** Loads an optional ROM bundled at /game.gba. No ROM is included. */
public final class RomLoader {
    private static final int MAX_ROM_BYTES=8*1024*1024;
    private RomLoader() { }
    public static byte[] loadBundled(Object owner) {
        InputStream in=null;
        try {
            in=owner.getClass().getResourceAsStream("/game.gba");
            if(in==null) return null;
            ByteArrayOutputStream out=new ByteArrayOutputStream(512*1024);
            byte[] block=new byte[2048];
            int total=0, n;
            while((n=in.read(block))!=-1) {
                total+=n;
                if(total>MAX_ROM_BYTES) return null;
                out.write(block,0,n);
            }
            byte[] data=out.toByteArray();
            if(data.length<192) return null;
            return data;
        } catch(Exception e) { return null; }
        finally { if(in!=null) try { in.close(); } catch(Exception ignored) { } }
    }
}