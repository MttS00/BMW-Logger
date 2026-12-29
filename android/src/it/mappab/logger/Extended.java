package it.mappab.logger;
import java.util.*;
/** Curated, separately typed packet layouts from MS4X 2.9 M54B25 / MS43X001 ADX. */
public final class Extended {
 static final byte[] REQUEST=Protocol.frame((byte)11,(byte)0xB0);
 static final class F {final int col,off,n,mask;final double m,b;F(int c,int o,int z,double m,double b){this(c,o,z,m,b,65535);}F(int c,int o,int z,double m,double b,int mask){col=c;off=o;n=z;this.m=m;this.b=b;this.mask=mask;}
  double value(byte[] p,boolean le){int x=p[off]&255;if(n==2)x=le?x+((p[off+1]&255)<<8):(x<<8)+(p[off+1]&255);return (x&mask)*m+b;}}
 static final F[] LEGACY={
  new F(0,6,2,1,0),new F(1,8,1,1,0),new F(13,9,2,.001831055,0),new F(14,13,2,.0018310547,0),new F(4,15,1,.747058824,-48),new F(3,16,1,.747058824,-48),new F(15,17,1,.796078431,-48),new F(49,18,1,.747058824,-48),
  new F(5,19,2,.25/3.6,0),new F(16,21,2,.021194781,0),new F(17,11,2,.021194781,0),new F(40,23,2,.021194781,0),new F(36,25,1,1,0),
  new F(20,26,1,-.375,72),new F(21,27,1,-.375,72),new F(22,28,1,-.375,72),new F(23,29,1,-.375,72),new F(24,30,1,-.375,72),new F(25,31,1,-.375,72),
  new F(34,32,2,.0082921489,0),new F(55,34,2,.00390625,0),new F(39,36,2,.021194781,0),new F(18,38,2,.0053333333,0),new F(56,40,2,.0015258789,-50),new F(19,42,2,.0053333333,0),new F(57,44,2,.0015258789,-50),new F(41,46,2,.021194781,0),
  new F(32,48,1,.375,60),new F(33,49,1,-.375,-60),new F(53,50,2,.0015258793,0),new F(54,52,2,.0015258789,0),new F(50,54,2,.000077821,0),new F(51,56,2,.000077821,0),new F(12,60,1,.10196078,0),
  new F(35,61,2,.0082921489,0),new F(46,63,1,100.0/255,0),new F(52,64,2,1,0),new F(47,66,2,.00488,0),new F(48,68,2,.00488,0)};
 static final F[] X={
  new F(0,4,2,1,0,8191),new F(36,5,1,1.0/32,0,224),new F(1,6,1,1,0),new F(35,7,1,2.1227901184,0),new F(34,8,2,.0082921489,0),new F(4,10,1,.747058824,-48),new F(3,11,1,.747058824,-48),new F(15,12,1,.796078431,-48),new F(49,13,1,.747058824,-48),
  new F(52,14,2,1,0,8191),new F(55,16,2,.00390625,0),new F(39,18,2,.04239,0),new F(40,20,2,.04239,0),new F(41,22,2,.04239,0),new F(17,24,2,.04239,0),new F(16,26,2,.04239,0),new F(5,28,2,.25/3.6,0),
  new F(8,30,1,.3906249984,-50),new F(10,31,1,.3906249984,-50),new F(9,32,1,.3906249984,-50),new F(11,33,1,.3906249984,-50),new F(37,34,2,.004,-131.072),new F(38,36,2,.004,-131.072),new F(18,38,2,.0053333333,0),new F(19,40,2,.0053333333,0),new F(13,42,1,.46875008,0),new F(14,43,1,.46875008,0),
  new F(20,44,1,-.375,72),new F(21,45,1,-.375,72),new F(22,46,1,-.375,72),new F(23,47,1,-.375,72),new F(24,48,1,-.375,72),new F(25,49,1,-.375,72),
  new F(26,50,1,.375,-48),new F(27,51,1,.375,-48),new F(28,52,1,.375,-48),new F(29,53,1,.375,-48),new F(30,54,1,.375,-48),new F(31,55,1,.375,-48),new F(32,56,1,.375,60),new F(33,57,1,-.375,-60),new F(53,58,1,.3906251008,0),new F(54,59,1,.3906251008,0),new F(44,60,2,.016,0),new F(45,62,1,2.1227901184,0),new F(12,63,1,.10196078,0),new F(46,64,1,.39215686,0),new F(43,65,1,.39215686,0),new F(42,66,1,.1,0),new F(47,67,1,.01953125,0),new F(48,68,1,.01953125,0)};
 public static Double[] decode(byte[] frame,boolean ms43x){int len=ms43x?77:86;if(!Protocol.valid(frame)||frame.length!=len||frame[2]!=(byte)0xA0)throw new IllegalArgumentException("Frame esteso non coerente: "+frame.length+" byte; attesi "+len+" (controllare il firmware)");byte[] p=Arrays.copyOfRange(frame,3,frame.length-1);Double[] v=new Double[Protocol.NAMES.length];for(F f:ms43x?X:LEGACY)v[f.col]=f.value(p,ms43x);return v;}
 public static byte[] testFrame(boolean x,double rpm,double load){byte[] p=new byte[x?73:82];F[] defs=x?X:LEGACY;for(F f:defs){double v=Simulator.value(f.col,rpm,load,0);int val=(int)Math.round((v-f.b)/f.m);val=Math.max(0,Math.min(f.n==1?255:65535,val));int mask=f.mask&(f.n==1?255:65535);if(f.n==1)p[f.off]=(byte)((p[f.off]&~mask)|(val&mask));else{int low=x?f.off:f.off+1,high=x?f.off+1:f.off;int prior=(p[high]&255)*256+(p[low]&255);val=(prior&~mask)|(val&mask);p[low]=(byte)val;p[high]=(byte)(val>>8);}}
 byte[] payload=new byte[p.length+1];payload[0]=(byte)0xA0;System.arraycopy(p,0,payload,1,p.length);return Protocol.frame(payload);}
}
