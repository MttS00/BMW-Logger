package it.mappab.logger;
import java.io.*;
public final class SimFixture{
 public static void main(String[] args)throws Exception{
  // Exactly the same deterministic mock frames as used on Android.
  for(String p:new String[]{"x","legacy"}){
   try(PrintWriter w=new PrintWriter(new File(args[0],p+".frames.txt"),"US-ASCII")){
    Simulator s=new Simulator(p);
    for(int i=0;i<240;i++){byte[] f=OfflineTest.exchange(s,Extended.REQUEST);w.println(Protocol.hex(f));}
   }
  }
 }
}
