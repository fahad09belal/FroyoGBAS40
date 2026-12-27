package com.froyo.gba;
import javax.microedition.rms.RecordStore;
/** Per-cartridge MIDP RMS persistence for detected SRAM cartridges only. */
public final class GbaSaveStore {
 private GbaSaveStore(){}
 public static void load(GbaMachine machine){
  if(!machine.hasSramSave())return;
  RecordStore rs=null;try{rs=RecordStore.openRecordStore(machine.saveKey(),true);if(rs.getNumRecords()>0)machine.importSram(rs.getRecord(1));}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
 public static void save(GbaMachine machine){
  if(!machine.hasSramSave())return;
  byte[] data=new byte[32768];machine.exportSram(data);RecordStore rs=null;
  try{rs=RecordStore.openRecordStore(machine.saveKey(),true);if(rs.getNumRecords()>0)rs.setRecord(1,data,0,data.length);else rs.addRecord(data,0,data.length);}
  catch(Exception ignored){}finally{if(rs!=null)try{rs.closeRecordStore();}catch(Exception ignored){}}
 }
}