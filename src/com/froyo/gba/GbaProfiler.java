package com.froyo.gba;

/** Allocation-free frame-time profiler for measurement on the target handset. */
public final class GbaProfiler {
 private long windowStart,windowTotal,windowMax,averageMs,maxMs;private int windowFrames,fps;
 public GbaProfiler(){windowStart=System.currentTimeMillis();}
 public void recordFrame(long durationMs){
  if(durationMs<0)durationMs=0;windowTotal+=durationMs;if(durationMs>windowMax)windowMax=durationMs;windowFrames++;
  long now=System.currentTimeMillis(),span=now-windowStart;
  if(span>=1000){fps=(int)(windowFrames*1000L/span);averageMs=windowFrames==0?0:windowTotal/windowFrames;maxMs=windowMax;windowFrames=0;windowTotal=0;windowMax=0;windowStart=now;}
 }
 public int framesPerSecond(){return fps;}
 public long averageFrameMs(){return averageMs;}
 public long maximumFrameMs(){return maxMs;}
 public void reset(){windowStart=System.currentTimeMillis();windowTotal=0;windowMax=0;averageMs=0;maxMs=0;windowFrames=0;fps=0;}
}