package it.mappab.logger;
import java.io.*;
interface Transport extends Closeable {void write(byte[] b)throws IOException;int read(byte[] b)throws IOException;}
class StreamTransport implements Transport{
 final Closeable socket;final InputStream in;final OutputStream out;
 StreamTransport(Closeable s,InputStream i,OutputStream o){socket=s;in=i;out=o;}
 public void write(byte[] b)throws IOException{out.write(b);out.flush();}
 public int read(byte[] b)throws IOException{int n=in.available();return n>0?in.read(b,0,Math.min(n,b.length)):0;}
 public void close()throws IOException{socket.close();}
}
