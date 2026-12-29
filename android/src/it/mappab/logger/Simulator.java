package it.mappab.logger;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
final class Simulator implements Transport{
 final String type;final Random random=new Random(43);int cycle;byte[] pending=new byte[0];int read;List<Integer> lengths=new ArrayList<>(),cols=new ArrayList<>();boolean closed;
 Simulator(String t){type=t;}
 static double value(int col,double rpm,double load,double elapsed){switch(col){case 0:return rpm;case 1:return Math.max(0,(rpm-750)/48);case 2:return load;case 3:return Math.min(93,45+elapsed*.8);case 4:return 28+load*.03;case 5:return 4+load*rpm/3300;case 6:return load*.85;case 7:return 12+load*.22;case 8:case 10:case 56:case 57:return Math.sin(rpm/400)*2;case 9:case 11:return 1.5;case 12:return 13.9;case 13:case 14:return load*.75;case 15:return Math.min(102,40+elapsed*.65);case 16:case 17:case 39:case 40:case 41:return 90+load*4;case 18:case 19:return 2+load*.07;case 20:case 21:case 22:case 23:case 24:case 25:return 12+load*.22+(col-20)*.1;case 26:case 27:case 28:case 29:case 30:case 31:case 58:return -(rpm>4000&&col%2==0?1.5:0);case 32:return 82+load*.18;case 33:return -90+load*.1;case 34:case 62:return 28+load*.7;case 35:return 100;case 36:return 3;case 37:case 38:return .1;case 42:return load>70?12.8:14.7;case 43:return 0;case 44:return 0;case 45:return 100;case 46:return 50;case 47:case 48:case 60:case 61:return .45;case 49:return 75;case 50:case 51:return 1;case 52:return 50+load;case 53:case 54:return 31;case 55:return 1;case 59:return load>70?.88:1;case 63:return load;default:return 0;}}
 double rpm(){int c=cycle%240;return c<40?800+35*Math.sin(c*.3):c<160?800+(c-40)*39:c<200?5480-(c-160)*105:900;}
 double load(){return Math.max(12,Math.min(96,(rpm()-750)/45));}
 public void write(byte[] req)throws IOException{
  if(closed)throw new IOException("Simulatore chiuso");read=0;
  if(type.equals("elm")){String c=new String(req,StandardCharsets.US_ASCII).trim();String out="OK";if(c.equals("ATZ")||c.equals("ATI"))out="ELM327 SIMULATO";else if(c.equals("AT@1"))out="SIMULATORE APP";else if(c.equals("ATRV"))out="13.9V";else if(c.equals("ATDP"))out="SIMULAZIONE ISO 9141";else if(c.startsWith("01")&&c.length()==4){int pid=Integer.parseInt(c.substring(2),16);if(pid==0||pid==32||pid==64){byte[] map=new byte[4];for(int p:Protocol.PIDS)if(p>pid&&p<=pid+32)map[(p-pid-1)/8]|=(byte)(128>>((p-pid-1)%8));if(pid<64)map[3]|=1;out=c.replaceFirst("01","41")+Protocol.hex(map);}else{int idx=Protocol.pidIndex(pid);double v=value(idx,rpm(),load(),cycle*.02);int a;boolean two=false;switch(pid){case 12:a=(int)(v*4);two=true;break;case 16:a=(int)(v*100);two=true;break;case 66:a=(int)(v*1000);two=true;break;case 68:a=(int)(v*32768);two=true;break;case 4:case 17:case 73:a=(int)(v*255/100);break;case 5:case 15:case 92:a=(int)v+40;break;case 14:a=(int)((v+64)*2);break;case 6:case 7:case 8:case 9:a=(int)(v*128/100+128);break;case 20:case 24:a=(int)(v*200);break;default:a=(int)v;}
     out=String.format(Locale.US,"41%02X%0"+(two?4:2)+"X",pid,a);if(pid==12)cycle++;}}
   pending=(out+"\r>").getBytes(StandardCharsets.US_ASCII);return;}
  if(!Protocol.valid(req))throw new IOException("Frame simulatore non valido");byte[] reply;
  if(req[2]==0){byte[] ascii="7551615 SIMULATORE".getBytes(StandardCharsets.US_ASCII);byte[] payload=new byte[ascii.length+1];payload[0]=(byte)0xA0;System.arraycopy(ascii,0,payload,1,ascii.length);reply=Protocol.frame(payload);}
  else if(req[2]==11&&req[3]==1){lengths.clear();cols.clear();int count=req[4]&255;for(int j=0;j<count;j++){int p=5+j*5;int len=(req[p]&255)+1;int addr=0;for(int k=1;k<=4;k++)addr=(addr<<8)|(req[p+k]&255);lengths.add(len);int col=-1;for(Protocol.Field f:Protocol.STOCK)if(f.newAddr==addr&&f.n==len){col=f.col;break;}cols.add(col);}reply=Protocol.frame((byte)0xA0);}
  else if(req[2]==11&&req[3]==0){ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(0xA0);for(int j=0;j<cols.size();j++){int col=cols.get(j);Protocol.Field def=null;for(Protocol.Field f:Protocol.STOCK)if(f.col==col){def=f;break;}int x=def==null?0:(int)((value(col,rpm(),load(),cycle*.05)-def.add)/def.mul);x=Math.max(0,Math.min(lengths.get(j)==1?255:65535,x));if(lengths.get(j)==2)b.write(x>>8);b.write(x);}reply=Protocol.frame(b.toByteArray());cycle++;}
  else if(req[2]==11&&req[3]==(byte)0xB0){reply=Extended.testFrame(type.equals("x"),rpm(),load());cycle++;}else if(req[2]==(byte)0x91)reply=Protocol.frame((byte)0xA0);else reply=Protocol.frame((byte)0xFF);
  pending=new byte[req.length+reply.length];System.arraycopy(req,0,pending,0,req.length);System.arraycopy(reply,0,pending,req.length,reply.length);
 }
 public int read(byte[] b)throws IOException{if(closed)throw new IOException("Simulatore chiuso");int n=Math.min(Math.min(b.length,1+random.nextInt(32)),pending.length-read);if(n>0){System.arraycopy(pending,read,b,0,n);read+=n;}return n;}
 public void close(){closed=true;}
}
