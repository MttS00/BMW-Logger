package it.mappab.logger;
import android.bluetooth.*;
import android.content.Context;
import android.os.SystemClock;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BooleanSupplier;

/** One separate, read-only SPP connection; never sends bytes to the AUX device. */
final class AuxReceiver implements AutoCloseable {
 static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
 static final class Received {final AuxProtocol.Frame frame;final long time;Received(AuxProtocol.Frame f,long t){frame=f;time=t;}}
 volatile Received latest;volatile String status="AUX in attesa";volatile long accepted,invalid;volatile boolean stop;volatile BluetoothSocket socket;volatile int connection;Thread worker;
 final Context context;final String address;final boolean sim;final long start;final File file;final BooleanSupplier record;
 AuxReceiver(Context c,String a,boolean s,long t,File f,BooleanSupplier r){context=c;address=a;sim=s;start=t;file=f;record=r;}
 void start(){worker=new Thread(this::run,"AUX SPP receiver");worker.start();}
 Double[] merge(Double[] ecu,long now){Received v=latest;return AuxProtocol.merge(ecu,v==null?null:v.frame,v==null?-1:now-v.time);}
 String display(){Received v=latest;return v!=null&&SystemClock.elapsedRealtime()-v.time>AuxProtocol.MAX_AGE_MS?"AUX: dati scaduti • "+status:status;}
 void receive(AuxProtocol.Frame f,PrintWriter out){if(stop)return;long now=SystemClock.elapsedRealtime();latest=new Received(f,now);accepted++;status=sim?"AUX SIM":"AUX connesso";if(record.getAsBoolean()){out.print((now-start)+","+connection+","+f.sequence+","+f.deviceMs);for(Double d:f.values())out.print(d==null?",":String.format(Locale.US,",%.3f",d));out.println(sim?",1":",0");out.flush();if(out.checkError())throw new IllegalStateException("Scrittura AUX fallita");}}
 void run(){try(PrintWriter out=new PrintWriter(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file),StandardCharsets.UTF_8)))){out.println("elapsed_ms,connection,sequence,device_ms,oil_pressure_bar,oil_temperature_c,fuel_pressure_bar,fuel_temperature_c,wideband_lambda,simulation_flag");out.flush();
  if(sim){connection=1;long seq=0;while(!stop){long t=SystemClock.elapsedRealtime()-start;Double[] d={3.5+Math.sin(t/900.0),96.0+t*.00003,3.5-.8*Math.max(0,Math.sin(t/1700.0)),35.0+t*.00005,.95+Math.sin(t/2300.0)*.05};d[1]=Math.min(149,d[1]);d[3]=Math.min(149,d[3]);receive(AuxProtocol.parse(AuxProtocol.encode(seq++ & 0xffffffffL,t & 0xffffffffL,d)),out);Thread.sleep(20);}return;}
  for(int attempt=0;!stop&&attempt<4;attempt++){latest=null;status="AUX connessione "+(attempt+1)+"/4";AuxProtocol.Decoder decoder=new AuxProtocol.Decoder();BluetoothSocket local=null;
   try{BluetoothAdapter adapter=context.getSystemService(BluetoothManager.class).getAdapter();if(adapter==null)throw new IOException("Bluetooth assente");local=adapter.getRemoteDevice(address).createRfcommSocketToServiceRecord(SPP);socket=local;if(stop)break;local.connect();connection++;status="AUX attesa pacchetti";InputStream in=local.getInputStream();byte[] b=new byte[512];while(!stop){int n=in.read(b);if(n<0)throw new EOFException("SPP chiuso");decoder.accept(b,n,f->receive(f,out));invalid+=decoder.invalid;decoder.invalid=0;}}
   catch(IllegalStateException ex){throw ex;}catch(Exception ex){if(!stop)status="AUX: "+ex.getClass().getSimpleName()+" • "+ex.getMessage();}finally{latest=null;socket=null;if(local!=null)try{local.close();}catch(IOException ignored){}}
   if(!stop&&attempt<3)Thread.sleep(1500L*(attempt+1));
  }
 }catch(Exception e){if(!stop)status="AUX terminato: "+e.getMessage();}finally{latest=null;}}
 public void close(){stop=true;BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(Exception ignored){}if(worker!=null){worker.interrupt();try{worker.join(1500);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}}latest=null;}
}
