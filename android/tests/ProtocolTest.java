package it.mappab.logger;
import java.util.*;
public class ProtocolTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  byte[] q=Protocol.frame((byte)0);check(Protocol.hex(q).equals("12040016"),"ID frame");
  byte[] r=Protocol.frame((byte)0xA0,(byte)1);byte[] combined=new byte[q.length+r.length];System.arraycopy(q,0,combined,0,q.length);System.arraycopy(r,0,combined,q.length,r.length);
  check(Arrays.equals(Protocol.response(combined,q),r),"echo handling");
  r[3]^=1;check(!Protocol.valid(r),"bad checksum");
  check(Protocol.decode(12,Protocol.obdData("410C1F40\r>",12))==2000,"RPM");
  check(Protocol.decode(5,new byte[]{(byte)130})==90,"coolant");
  check(Protocol.obdData("NO DATA",12)==null,"no fabricated data");
  check(Protocol.decode(12,new byte[]{0})==null,"short RPM");
  check(Protocol.supports(new byte[]{(byte)0x80,0,0,1},1)&&Protocol.supports(new byte[]{(byte)0x80,0,0,1},32),"PID bitmap");
  check(Protocol.ds2Addresses("unknown")==null,"unknown firmware blocked");
  int[] a=Protocol.ds2Addresses("7551615");byte[] t=Protocol.requestTable(a,Protocol.SIZES);check(Protocol.valid(t)&&t.length==46,"telegram table");
  byte[] b=Protocol.frame((byte)0xA0,(byte)0x07,(byte)0xD0,(byte)30,(byte)184,(byte)100,(byte)0,(byte)120,(byte)0,(byte)100,(byte)0,(byte)50,(byte)128);
  check(Protocol.ds2Values(b)[0]==2000.0,"DS2 RPM");
  System.out.println("10 protocol checks passed");
 }
}
