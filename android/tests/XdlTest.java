package it.mappab.logger;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

public final class XdlTest {
 static int n;
 static void ok(boolean b,String what){n++;if(!b)throw new AssertionError(what);}
 static long u32(byte[] a,int i){return (a[i]&255L)|((a[i+1]&255L)<<8)|((a[i+2]&255L)<<16)|((a[i+3]&255L)<<24);}
 static void expectBad(File j,File x,int len,long expected,String what)throws Exception{
  boolean rejected=false;try{XdlExport.write(j,x,len,expected,new Date());}catch(IOException e){rejected=true;}
  ok(rejected&&!x.exists()&&!new File(x.getPath()+".part").exists(),what);
 }
 public static void main(String[] args)throws Exception{
  File dir=Files.createTempDirectory("xdl-test").toFile();
  try{
   for(boolean x:new boolean[]{true,false}){
    int len=x?77:86;File journal=new File(dir,"test.frames.csv"), target=new File(dir,"test.xdl");
    byte[] a=Extended.testFrame(x,1500,32),b=Extended.testFrame(x,4200,85);
    String lines=XdlExport.JOURNAL_HEADER+"\n"+XdlExport.journalLine(125,aRequest(),a,null,true)+"\n"+XdlExport.journalLine(525,aRequest(),b,null,true)+"\n";
    Files.write(journal.toPath(),lines.getBytes(StandardCharsets.US_ASCII));
    ok(XdlExport.write(journal,target,len,2,new Date(1730000000000L))==2,"record count");
    byte[] data=Files.readAllBytes(target.toPath());int next=95+12+len-4;
    ok(u32(data,0)==3&&u32(data,4)==95,"version/header");
    ok(u32(data,8)==data.length+1&&u32(data,36)==2&&u32(data,40)==1,"length/count/streams");
    ok(u32(data,44)==0xDAA83ACDL&&u32(data,68)==len-4&&u32(data,72)==len-4,"hash and payload size");
    ok(u32(data,95)==next&&u32(data,next)==data.length,"absolute offsets");
    ok(u32(data,99)==0&&u32(data,next+4)==400,"relative timestamps, pause retained");
    ok(Arrays.equals(Arrays.copyOfRange(data,107,next),Arrays.copyOfRange(a,3,len-1)),"first data unchanged");
    ok(Arrays.equals(Arrays.copyOfRange(data,next+12,data.length),Arrays.copyOfRange(b,3,len-1)),"second data unchanged");
    ok(Extended.decode(b,x)[0]==4200.0,"known sample RPM");
    target.delete();
    expectBad(journal,target,len,3,"mismatched count rejected");
    expectBad(journal,target,x?86:77,2,"wrong layout rejected");
    Files.write(journal.toPath(),lines.replace("525,","100,").getBytes(StandardCharsets.US_ASCII));expectBad(journal,target,len,2,"decreasing time rejected");
    byte[] corrupt=b.clone();corrupt[5]^=1;Files.write(journal.toPath(),lines.replace(Protocol.hex(b),Protocol.hex(corrupt)).getBytes(StandardCharsets.US_ASCII));expectBad(journal,target,len,2,"CRC rejected");
    Files.write(journal.toPath(),lines.replace(Protocol.hex(aRequest()),Protocol.hex(Protocol.frame((byte)11,(byte)0))).getBytes(StandardCharsets.US_ASCII));expectBad(journal,target,len,2,"wrong monitor rejected");
   }
   for(String path:args){try(InputStream in=new FileInputStream(path)){Adx a=Adx.parse(in);ok(a.xdlEligible,"reference ADX matches DATAREPLY stream");}}
   System.out.println("XdlTest: "+n+" checks passed");
  }finally{for(File f:dir.listFiles())f.delete();dir.delete();}
 }
 static byte[] aRequest(){return Extended.REQUEST;}
}
