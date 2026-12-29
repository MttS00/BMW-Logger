package it.mappab.logger;
import java.util.*;
import java.io.*;
public final class Protocol {
 public static String hex(byte[] b){final String digits="0123456789ABCDEF";char[] out=new char[b.length*2];for(int i=0;i<b.length;i++){int v=b[i]&255;out[2*i]=digits.charAt(v>>>4);out[2*i+1]=digits.charAt(v&15);}return new String(out);}
 public static byte[] unhex(String s){s=s.replaceAll("\\s+","");if(s.length()%2!=0||!s.matches("[0-9A-Fa-f]*"))throw new IllegalArgumentException("Hex non valido");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
 public static byte[] frame(byte... payload){if(payload.length>252)throw new IllegalArgumentException("Frame troppo lungo");byte[] b=new byte[payload.length+3]; b[0]=0x12;b[1]=(byte)b.length;System.arraycopy(payload,0,b,2,payload.length);for(int i=0;i<b.length-1;i++)b[b.length-1]^=b[i];return b;}
 public static boolean valid(byte[] b){if(b.length<4||b[0]!=0x12||(b[1]&255)!=b.length)return false;int x=0;for(byte v:b)x^=v&255;return x==0;}
 public static byte[] response(byte[] buffer,byte[] request){for(int i=0;i+3<buffer.length;i++){if(buffer[i]!=0x12)continue;int len=buffer[i+1]&255;if(len<4||i+len>buffer.length)continue;byte[] b=Arrays.copyOfRange(buffer,i,i+len);if(valid(b)&&!Arrays.equals(b,request)){int state=b[2]&255;if(state==0xA0||state==0xA1||state==0xFF)return b;}}return null;}
 public static byte[] requestTable(int[] addr,int[] sizes){if(addr.length!=sizes.length||addr.length>40||addr.length==0)throw new IllegalArgumentException("Lista DS2 non valida");ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(11);b.write(1);b.write(addr.length);for(int i=0;i<addr.length;i++){if(sizes[i]!=1&&sizes[i]!=2)throw new IllegalArgumentException("Dimensione DS2");b.write(sizes[i]-1);for(int j=3;j>=0;j--)b.write(addr[i]>>>(j*8));}return frame(b.toByteArray());}
 // First 16 columns preserve v0.1 CSV schema. Load % is distinct from mg/stroke.
 public static final String[] NAMES={"RPM","Velocità km/h","Carico %","Acqua °C","Aria °C","MAF g/s","Farfalla %","Anticipo °","STFT B1 %","LTFT B1 %","STFT B2 %","LTFT B2 %","Tensione V","Pedale °","Farfalla °","Olio °C",
 "Carico mg/ciclo","Carico filtrato mg/ciclo","Iniezione B1 ms","Iniezione B2 ms","Anticipo C1 °","Anticipo C2 °","Anticipo C3 °","Anticipo C4 °","Anticipo C5 °","Anticipo C6 °","Knock C1 °","Knock C2 °","Knock C3 °","Knock C4 °","Knock C5 °","Knock C6 °","VANOS IN °","VANOS EX °","MAP kPa","Pressione atmosferica kPa","Marcia","LTFT add B1 ms","LTFT add B2 ms","Carico iniezione mg/ciclo","Carico accensione mg/ciclo","Carico VANOS mg/ciclo","AFR target","Ethanol blend %","Boost duty %","MAP target kPa","RON factor %","Lambda post B1 V","Lambda post B2 V","Radiatore °C","Knock sensor 1 V","Knock sensor 2 V","Coppia indicizzata","Idle PWM %","Idle actuator %","VE table index","Lambda integrator B1 %","Lambda integrator B2 %","Knock (generico) °","Equivalence ratio target OBD","O2 B1S1 V","O2 B2S1 V","MAP OBD kPa","Pedale OBD %"};
 public static final int[] PIDS={12,13,4,5,15,16,17,14,6,7,8,9,66,92,68,20,24,11,73};
 static final int[] COLUMNS={0,1,2,3,4,5,6,7,8,9,10,11,12,15,59,60,61,62,63};
 public static int pidIndex(int p){for(int i=0;i<PIDS.length;i++)if(PIDS[i]==p)return COLUMNS[i];return -1;}
 public static byte[] obdData(String s,int pid){for(String line:s.toUpperCase(Locale.ROOT).split("[\r\n]")){String h=line.replaceAll("\\s","");String k=String.format(Locale.US,"41%02X",pid);if(!h.startsWith(k)||!h.matches("[0-9A-F]+")||h.length()%2!=0)continue;int n=(h.length()-4)/2;if(n<1||n>32)continue;byte[] d=new byte[n];for(int i=0;i<n;i++)d[i]=(byte)Integer.parseInt(h.substring(4+i*2,6+i*2),16);return d;}return null;}
 public static Double decode(int pid, byte[] d){if(d==null||d.length<1)return null;int a=d[0]&255,b=d.length>1?d[1]&255:0;switch(pid){case 12:return d.length<2?null:(a*256+b)/4.0;case 13:case 11:return (double)a;case 4:case 17:case 73:return a*100.0/255;case 5:case 15:case 92:return a-40.0;case 16:return d.length<2?null:(a*256+b)/100.0;case 14:return a/2.0-64;case 6:case 7:case 8:case 9:return (a-128)*100.0/128;case 66:return d.length<2?null:(a*256+b)/1000.0;case 68:return d.length<2?null:(a*256+b)/32768.0;case 20:case 24:return a/200.0;default:return null;}}
 public static boolean supports(byte[] bitmap,int offset){return bitmap!=null&&bitmap.length>=4&&offset>=1&&offset<=32&&(bitmap[(offset-1)/8]&(128>>((offset-1)%8)))!=0;}
 public static Double[] ds2Values(byte[] r){if(!valid(r)||r[2]!=(byte)0xA0||r.length!=16)throw new IllegalArgumentException("Lunghezza/stato telegramma inatteso");Double[] v=new Double[NAMES.length];int p=3;v[0]=(double)word(r,p);p+=2;v[1]=(double)(r[p++]&255);v[3]=(r[p++]&255)*.75-48;v[4]=(r[p++]&255)*.747-48;v[5]=word(r,p)*.06944445;p+=2;v[13]=word(r,p)*.0018310547;p+=2;v[14]=word(r,p)*.0073;p+=2;v[7]=72-(r[p++]&255)*.375;v[20]=v[7];return v;}
 static int word(byte[] r,int p){return (r[p]&255)*256+(r[p+1]&255);}
 public static int[] ds2Addresses(String id){boolean a=id.contains("7551615");boolean b=id.contains("7519308")||id.contains("7545150");if(!a&&!b)return null;return new int[]{0xE0E4,a?0x4047F:0x40463,a?0x40433:0x40423,a?0x40432:0x40422,a?0xE32E:0xE32C,a?0xE34A:0xE348,0xE14C,0xFBAB};}
 public static final int[] SIZES={2,1,1,1,2,2,2,1};
 public static boolean knownId(String id){return ds2Addresses(id)!=null;}
 public static final class Field{
  final int col,oldAddr,newAddr,n; final double mul,add;
  Field(int c,int old,int newer,int size,double m,double b){col=c;oldAddr=old;newAddr=newer;n=size;mul=m;add=b;}
  int addr(boolean newer){return newer?newAddr:oldAddr;}
 }
 // Stock address telegram. Addresses and conversions from the MS43 RomRaider metric v1.0.0 definition.
 public static final Field[] STOCK={
  new Field(0,0xE0E4,0xE0E4,2,1,0),new Field(1,0x40463,0x4047F,1,1,0),
  new Field(3,0x40423,0x40433,1,.75,-48),new Field(4,0x40422,0x40432,1,.747,-48),
  new Field(5,0xE32C,0xE32E,2,.25/3.6,0),new Field(13,0xE348,0xE34A,2,.0018310547,0),new Field(14,0xE14C,0xE14C,2,.0073,0),
  new Field(20,0xFBAB,0xFBAB,1,-.375,72),new Field(21,0xFBAF,0xFBAF,1,-.375,72),new Field(22,0xFBAD,0xFBAD,1,-.375,72),new Field(23,0xFBB0,0xFBB0,1,-.375,72),new Field(24,0xFBAC,0xFBAC,1,-.375,72),new Field(25,0xFBAE,0xFBAE,1,-.375,72),
  new Field(15,0x4041F,0x4042F,1,.79607843,-48),new Field(16,0xE32E,0xE330,2,.0212,0),new Field(17,0xE338,0xE33A,2,.0212,0),
  new Field(18,0x40D72,0x40DAA,2,.0053333333,0),new Field(32,0x40940,0x40212,1,.3745,60),new Field(33,0x40AEE,0x40AE0,1,-.3745,-60),new Field(36,0x401A7,0x401AC,1,1,0),
  new Field(9,0x40C50,0x40C82,2,100.0/65536,-50),new Field(11,0x40DAE,0x40DF0,2,100.0/65536,-50),new Field(37,0x40C4A,0x40C7C,2,.004,-131.072),new Field(38,0x40DA8,0x40DEA,2,.004,-131.072),new Field(56,0x40C4E,0x40C72,2,.0015258789,-50),new Field(57,0x40D9E,0x40DE0,2,.0015258789,-50),new Field(58,0xFB6E,0xFB6E,1,.375,-48)};
 public static List<Field> stockFields(boolean[] selected){List<Field> l=new ArrayList<>();for(Field f:STOCK)if(selected==null||f.col==0||selected[f.col])l.add(f);return l;}
 public static byte[] stockRequest(String id,List<Field> l){if(!knownId(id))throw new IllegalArgumentException("ID non supportato");int[] a=new int[l.size()],n=new int[l.size()];for(int j=0;j<a.length;j++){a[j]=l.get(j).addr(id.contains("7551615"));n[j]=l.get(j).n;}return requestTable(a,n);}
 public static Double[] stockDecode(byte[] b,List<Field> fields){int n=4;for(Field f:fields)n+=f.n;if(!valid(b)||b[2]!=(byte)0xA0||b.length!=n)throw new IllegalArgumentException("Lunghezza telegramma inattesa: "+b.length+" attesa "+n);Double[] v=new Double[NAMES.length];int p=3;for(Field f:fields){int x=f.n==1?b[p]&255:word(b,p);p+=f.n;v[f.col]=x*f.mul+f.add;}return v;}
 public static boolean[] profile(int p){boolean[] b=new boolean[NAMES.length];if(p==0){Arrays.fill(b,true);return b;}int[][] a={{},{0,1,2,5,6,7,13,14,16,17,18,19,20,34,36},{0,3,4,5,8,9,10,11,18,19,37,38,56,57,59,60,61},{0,3,4,15,49,12,5,18,8,10,56,57},{0,7,16,20,21,22,23,24,25,26,27,28,29,30,31,34,46,50,51,58},{0,5,16,17,32,33,41,13,14},{0,1,3,4,5,12,13,14,15,16,18,20,34}};for(int j:a[Math.max(1,Math.min(p,a.length-1))])b[j]=true;return b;}
}
