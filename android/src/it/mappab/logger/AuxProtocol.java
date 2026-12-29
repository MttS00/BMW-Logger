package it.mappab.logger;
import java.util.*;
import java.util.function.Consumer;

/** AUX1 ASCII, receive-only. XOR covers all bytes before '*'. Empty channels are unavailable. */
public final class AuxProtocol {
 public static final String[] NAMES={"AUX Oil pressure (bar)","AUX Oil temperature (C)","AUX Fuel pressure (bar)","AUX Fuel temperature (C)","AUX Wideband lambda","AUX Age (ms)"};
 public static final long MAX_AGE_MS=500;
 public static final class Frame {
  public final long sequence,deviceMs; private final Double[] values;
  Frame(long s,long t,Double[] v){sequence=s;deviceMs=t;values=v.clone();}
  public Double[] values(){return values.clone();}
 }
 static int xor(String s){int x=0;for(int i=0;i<s.length();i++)x^=s.charAt(i);return x;}
 static long uint(String s){if(!s.matches("[0-9]{1,10}"))throw new IllegalArgumentException("Invalid counter");long v=Long.parseLong(s);if(v>0xffffffffL)throw new IllegalArgumentException("Counter overflow");return v;}
 public static Frame parse(String line){
  int k=line.lastIndexOf('*');if(k<0||line.length()!=k+3||!line.substring(k+1).matches("[0-9A-Fa-f]{2}"))throw new IllegalArgumentException("Checksum missing");
  String payload=line.substring(0,k);if(xor(payload)!=Integer.parseInt(line.substring(k+1),16))throw new IllegalArgumentException("Checksum mismatch");
  String[] p=payload.split(",",-1);if(p.length!=8||!p[0].equals("AUX1"))throw new IllegalArgumentException("Format");
  Double[] v=new Double[5];double[] min={0,-40,0,-40,.5},max={10,150,10,150,2.0};
  for(int j=0;j<v.length;j++){String s=p[j+3];if(s.isEmpty())continue;if(!s.matches("-?[0-9]{1,4}(\\.[0-9]{1,6})?"))throw new IllegalArgumentException("Numeric format");double d=Double.parseDouble(s);if(d<min[j]||d>max[j])throw new IllegalArgumentException("Out of range");v[j]=d;}
  return new Frame(uint(p[1]),uint(p[2]),v);
 }
 public static String encode(long seq,long ms,Double[] v){if(v.length!=5)throw new IllegalArgumentException();StringBuilder b=new StringBuilder("AUX1,"+seq+","+ms);for(Double d:v){b.append(',');if(d!=null)b.append(String.format(Locale.US,"%.3f",d));}String s=b.toString();return s+String.format(Locale.US,"*%02X",xor(s));}
 /** Length-limited CRLF decoder, resynchronises only on newline. */
 public static final class Decoder {
  private final StringBuilder line=new StringBuilder();private boolean discard;public long invalid;
  public void accept(byte[] bytes,int n,Consumer<Frame> consumer){for(int j=0;j<n;j++){int c=bytes[j]&255;if(c==10){if(discard){invalid++;}else if(line.length()>0){String s=line.toString();if(s.endsWith("\r"))s=s.substring(0,s.length()-1);Frame f=null;try{f=parse(s);}catch(IllegalArgumentException ex){invalid++;}if(f!=null)consumer.accept(f);}line.setLength(0);discard=false;}else if(!discard){if(line.length()>=160||c<32&&c!=13||c>126){discard=true;line.setLength(0);}else line.append((char)c);}}}
 }
 public static String[] appendNames(String[] base){String[] a=Arrays.copyOf(base,base.length+NAMES.length);System.arraycopy(NAMES,0,a,base.length,NAMES.length);return a;}
 public static Double[] merge(Double[] ecu,Frame frame,long age){Double[] a=Arrays.copyOf(ecu,ecu.length+NAMES.length);if(frame!=null&&age>=0&&age<=MAX_AGE_MS){System.arraycopy(frame.values,0,a,ecu.length,5);a[ecu.length+5]=(double)age;}return a;}
}
