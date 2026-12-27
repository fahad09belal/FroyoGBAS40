package com.froyo.gba;
import javax.microedition.rms.RecordStore;

/** Small MIDP RMS-backed SRAM persistence helper. */
public final class GbaSaveStore {
 private static final String STORE="FroyoGBA_SRAM";
 private GbaSaveStore(){}
 public static void load(GbaMachine machine){
  RecordStore rs=null;try{rs=RecordStore.openRecordStore(STORE,true);if(rs.getNumRecords()>0)machine.importSram(rs.getRecord(1));}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
 public static void save(GbaMachine machine){
  byte[] data=new byte[32768];machine.exportSram(data);RecordStore rs=null;
  try{rs=RecordStore.openRecordStore(STORE,true);if(rs.getNumRecords()>0)rs.setRecord(1,data,0,data.length);else rs.addRecord(data,0,data.length);}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
}
