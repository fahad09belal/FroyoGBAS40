package com.froyo.gba;
import javax.microedition.rms.RecordStore;
/** Stores physical key assignments in MIDP RMS. */
public final class KeyMapStore {
 private static final String NAME="FroyoGBA-Keys";
 private KeyMapStore(){}
 public static void load(int[] keys){
  RecordStore rs=null;try{rs=RecordStore.openRecordStore(NAME,true);if(rs.getNumRecords()>0){byte[] b=rs.getRecord(1);for(int i=0;i<keys.length&&i*4+3<b.length;i++){int p=i*4;keys[i]=(b[p]&255)|((b[p+1]&255)<<8)|((b[p+2]&255)<<16)|(b[p+3]<<24);}}}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
 public static void save(int[] keys){
  byte[] b=new byte[keys.length*4];for(int i=0;i<keys.length;i++){int v=keys[i],p=i*4;b[p]=(byte)v;b[p+1]=(byte)(v>>>8);b[p+2]=(byte)(v>>>16);b[p+3]=(byte)(v>>>24);}
  RecordStore rs=null;try{rs=RecordStore.openRecordStore(NAME,true);if(rs.getNumRecords()>0)rs.setRecord(1,b,0,b.length);else rs.addRecord(b,0,b.length);}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
}
