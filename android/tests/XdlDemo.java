package it.mappab.logger;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
public final class XdlDemo {
 public static void main(String[] args)throws Exception{
  File dir=new File(args[0]);dir.mkdirs();
  for(boolean x:new boolean[]{true,false}){
   String name=x?"SIM-MS43X001":"SIM-MS4X-2.9";
   File journal=new File(dir,name+".frames.csv");
   try(PrintWriter j=new PrintWriter(journal,"US-ASCII");PrintWriter csv=new PrintWriter(new File(dir,name+".csv"),"UTF-8")){
    j.println(XdlExport.JOURNAL_HEADER);csv.println("elapsed_ms,RPM,Coolant_C,Ignition_C1_deg,simulation_flag");
    Simulator sim=new Simulator(x?"x":"legacy");
    for(int i=0;i<240;i++){byte[] f=OfflineTest.exchange(sim,Extended.REQUEST);long ms=50L*i;
     j.println(XdlExport.journalLine(ms,Extended.REQUEST,f,null,true));Double[] d=Extended.decode(f,x);
     csv.printf(Locale.US,"%d,%.4f,%.4f,%.4f,1%n",ms,d[0],d[3],d[20]);}
   }
   XdlExport.write(journal,new File(dir,name+".xdl"),x?77:86,240,new Date(1730000000000L));
  }
 }
}
