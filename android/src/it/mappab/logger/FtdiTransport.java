package it.mappab.logger;
import android.hardware.usb.*;
import java.io.*;
class FtdiTransport implements Transport {
 final UsbDeviceConnection c; final UsbInterface iface; final UsbEndpoint in,out;
 FtdiTransport(UsbManager manager,UsbDevice d)throws IOException{
  if(d.getVendorId()!=0x0403 || d.getProductId()!=0x6001)throw new IOException("Beta: supporto FTDI FT232R (0403:6001). Chip diverso: inviare VID/PID.");
  UsbInterface found=null;UsbEndpoint a=null,b=null;
  for(int j=0;j<d.getInterfaceCount();j++){UsbInterface f=d.getInterface(j);UsbEndpoint x=null,y=null;for(int k=0;k<f.getEndpointCount();k++){UsbEndpoint e=f.getEndpoint(k);if(e.getType()!=UsbConstants.USB_ENDPOINT_XFER_BULK)continue;if(e.getDirection()==UsbConstants.USB_DIR_IN)x=e;else y=e;}if(x!=null&&y!=null){found=f;a=x;b=y;break;}}
  if(found==null)throw new IOException("Endpoint USB non trovati");iface=found;in=a;out=b;c=manager.openDevice(d);
  if(c==null)throw new IOException("Permesso USB mancante");
  try{if(!c.claimInterface(iface,true))throw new IOException("Interfaccia USB occupata");ctrl(0,0);ctrl(3,0x4138);ctrl(4,0x0208);ctrl(2,0);ctrl(1,0x0303);ctrl(9,2);ctrl(0,1);ctrl(0,2);}catch(IOException e){close();throw e;}
 }
 void baud(int rate)throws IOException{int divisor=rate==9600?0x4138:rate==125000?24:-1;if(divisor<0)throw new IOException("Baud non supportato");ctrl(3,divisor);}
 void ctrl(int req,int v)throws IOException{if(c.controlTransfer(0x40,req,v,0,null,0,1000)<0)throw new IOException("FTDI config "+req);}
 public void write(byte[] b)throws IOException{if(c.bulkTransfer(out,b,b.length,1000)!=b.length)throw new IOException("USB TX fallita");}
 public int read(byte[] b){byte[] raw=new byte[Math.min(b.length,in.getMaxPacketSize()*8)];int n=c.bulkTransfer(in,raw,raw.length,50);if(n<=2)return 0;int pos=0;for(int off=0;off<n;off+=in.getMaxPacketSize()){int k=Math.min(n-off,in.getMaxPacketSize());if(k>2){System.arraycopy(raw,off+2,b,pos,k-2);pos+=k-2;}}return pos;}
 public void close(){c.releaseInterface(iface);c.close();}
}
