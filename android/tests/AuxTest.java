package it.mappab.logger;
import java.util.*;
import java.nio.charset.StandardCharsets;
public class AuxTest{
 static int n;static void check(boolean b){n++;if(!b)throw new AssertionError("AUX check "+n);}
 public static void main(String[] args){
  Double[] d={4.25,95.0,3.5,40.5,null};String s=AuxProtocol.encode(4294967295L,123,d);AuxProtocol.Frame f=AuxProtocol.parse(s);
  check(f.sequence==4294967295L);check(f.deviceMs==123);check(Arrays.equals(f.values(),d));
  for(String bad:new String[]{s.replace("4.250","4.251"),"junk",AuxProtocol.encode(0,0,new Double[]{11.0,null,null,null,null}),AuxProtocol.encode(4294967296L,0,d)}){boolean fail=false;try{AuxProtocol.parse(bad);}catch(IllegalArgumentException ex){fail=true;}check(fail);}
  AuxProtocol.Decoder decoder=new AuxProtocol.Decoder();List<AuxProtocol.Frame> frames=new ArrayList<>();
  byte[] bytes=(s+"\r\n"+s+"\n").getBytes(StandardCharsets.US_ASCII);for(byte b:bytes)decoder.accept(new byte[]{b},1,frames::add);check(frames.size()==2);check(decoder.invalid==0);
  byte[] bad=new byte[300];Arrays.fill(bad,(byte)'x');decoder.accept(bad,bad.length,frames::add);byte[] next=("\n"+s+"\n").getBytes(StandardCharsets.US_ASCII);decoder.accept(next,next.length,frames::add);check(frames.size()==3);check(decoder.invalid==1);
  Double[] m=AuxProtocol.merge(new Double[]{3000.0},f,500);check(m.length==7);check(m[0]==3000);check(m[1]==4.25);check(m[5]==null);check(m[6]==500);
  check(AuxProtocol.merge(new Double[]{3000.0},f,501)[1]==null);check(AuxProtocol.merge(new Double[]{3000.0},null,0)[6]==null);check(AuxProtocol.merge(new Double[]{3000.0},f,-1)[1]==null);
  check(AuxProtocol.appendNames(new String[]{"RPM"}).length==7);System.out.println(n+" AUX checks passed");
 }
}
