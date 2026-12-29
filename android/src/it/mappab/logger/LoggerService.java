package it.mappab.logger;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.bluetooth.*;
import android.hardware.usb.*;
import android.net.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

public class LoggerService extends Service {
 public static volatile boolean running,simulated,recording,paused;
 public static volatile String status="Disconnesso",detail="",filename="",lastEvent="",activeMode="";
 public static volatile String[] names=Protocol.NAMES;
 public static volatile Double[] values=new Double[Protocol.NAMES.length];
 public static volatile long samples,errors,reconnects,elapsed,sessionSerial;
 public static volatile double hz,latency;
 public static final List<Point> history=new ArrayList<>();
 public static final class Point{public final long t;public final Double[] v;Point(long t,Double[] v){this.t=t;this.v=v.clone();}}
 public static List<Point> historyCopy(){synchronized(history){return new ArrayList<>(history);}}
 volatile AuxReceiver aux; int ecuCount;
 public static volatile String auxStatus="AUX disattivato";
 public static volatile String ecu="ms43";volatile LogEngine engine;
 volatile boolean stop;volatile Transport link;volatile Closeable connecting;volatile boolean highBaud,baudAttempted;
 long firstSample;Thread thread;PrintWriter raw,csv,events,frames;File frameFile;String xdlState="not-applicable";Date sessionDate;long start;PowerManager.WakeLock wake;
 boolean[] selected;String logMode;int trigger,limitHz;boolean rawEnabled;Adx custom;final java.util.concurrent.ConcurrentLinkedQueue<String> pendingMarkers=new java.util.concurrent.ConcurrentLinkedQueue<>();
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null)return START_NOT_STICKY;
  String action=i.getAction();
  if("stop".equals(action)){halt();if(!running)stopSelf();return START_NOT_STICKY;}
  if("pause".equals(action)){if(running){paused=!paused;pendingMarkers.offer(paused?"PAUSA":"RIPRESA");}return START_NOT_STICKY;}
  if("mark".equals(action)){if(running&&i.getStringExtra("text")!=null){pendingMarkers.offer(i.getStringExtra("text"));LogEngine current=engine;if(current!=null)current.marker++;}return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  auxStatus="AUX disattivato";stop=false;highBaud=false;baudAttempted=false;firstSample=0;running=true;samples=errors=reconnects=elapsed=0;hz=latency=0;paused=false;pendingMarkers.clear();lastEvent="";recording=false;ecu="sw914".equals(i.getStringExtra("ecu"))?"sw914":"ms43";names="sw914".equals(ecu)?Sw914.NAMES:Protocol.NAMES;values=new Double[names.length];detail="";status="Connessione…";activeMode=i.getStringExtra("mode");simulated="sim".equals(activeMode);
  synchronized(history){history.clear();}
  sessionSerial++;
  NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("log","Logging ECU",NotificationManager.IMPORTANCE_LOW));
  Intent end=new Intent(this,LoggerService.class).setAction("stop");Intent show=new Intent(this,MainActivity.class);
  Notification notification=new Notification.Builder(this,"log").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("BMW Logger · "+("sw914".equals(ecu)?"SW914":"MS43")+(simulated?" · SIMULAZIONE":"")).setContentText("Acquisizione attiva").setOngoing(true).setContentIntent(PendingIntent.getActivity(this,0,show,PendingIntent.FLAG_IMMUTABLE)).addAction(new Notification.Action.Builder(null,"Termina",PendingIntent.getService(this,1,end,PendingIntent.FLAG_IMMUTABLE)).build()).build();
  if(Build.VERSION.SDK_INT>=29)startForeground(43,notification,simulated?ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC:ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);else startForeground(43,notification);
  wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"MS43:logger");wake.acquire();
  thread=new Thread(()->run(i),"ECU logger");thread.start();return START_NOT_STICKY;
 }
 void halt(){stop=true;LogEngine current=engine;if(current!=null){current.requestStop();return;}Closeable pending=connecting;if(pending!=null)try{pending.close();}catch(Exception ignored){} if(!highBaud&&link!=null&&!(link instanceof FtdiTransport))try{link.close();}catch(Exception ignored){} if(thread!=null)thread.interrupt();}
 public void onDestroy(){halt();super.onDestroy();}
 private static String safe(String s){return s==null?"":s.replace("\n"," ").replace("\r"," ");}
 void metadata(File file,Intent i,String result){Properties p=new Properties();p.setProperty("app","0.8.1-beta");p.setProperty("ecu",ecu);p.setProperty("mode",safe(activeMode));p.setProperty("dataSource",simulated?"SIMULATED":"ECU");p.setProperty("firmwareLabel",safe(i.getStringExtra("fw")));p.setProperty("definition",safe(logMode));p.setProperty("vehicle",safe(i.getStringExtra("vehicle")));p.setProperty("map",safe(i.getStringExtra("map")));p.setProperty("fuel",safe(i.getStringExtra("fuel")));p.setProperty("note",safe(i.getStringExtra("note")));p.setProperty("result",safe(result));p.setProperty("detail",safe(detail));p.setProperty("sampleCount",String.valueOf(samples));p.setProperty("errors",String.valueOf(errors));p.setProperty("reconnects",String.valueOf(reconnects));p.setProperty("elapsedMs",String.valueOf(elapsed));p.setProperty("xdl",xdlState);p.setProperty("aux",aux==null?"disabled":auxStatus);if(aux!=null){p.setProperty("auxAccepted",String.valueOf(aux.accepted));p.setProperty("auxInvalid",String.valueOf(aux.invalid));}try(FileOutputStream out=new FileOutputStream(file)){p.store(out,"MS43 Logger session");}catch(IOException e){lastEvent="Metadati non salvati";}}
 void run(Intent i){start=SystemClock.elapsedRealtime();sessionDate=new Date();File meta=null;rawEnabled=i.getBooleanExtra("raw",true);selected=i.getBooleanArrayExtra("channels");if(selected==null||selected.length!=Protocol.NAMES.length)selected=Protocol.profile(i.getIntExtra("profile",0));trigger=i.getIntExtra("trigger",0);limitHz=i.getIntExtra("hz",0);logMode=i.getStringExtra("protocol");if(logMode==null)logMode="stock";boolean reconnect=i.getBooleanExtra("reconnect",true);
  try{
   if("adx".equals(logMode)){try(InputStream in=new FileInputStream(new File(getFilesDir(),"definition.adx"))){custom=Adx.parse(in);}names=custom.names();values=new Double[names.length];}else custom=null;
   File dir=new File(getFilesDir(),"logs");dir.mkdirs();filename=new SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.US).format(new Date())+"-"+activeMode+(simulated?"-"+safe(logMode):"");
   ecuCount=names.length;boolean useAux=i.getBooleanExtra("aux",false);if(useAux){names=AuxProtocol.appendNames(names);values=new Double[names.length];}
   if(!"elm".equals(logMode)&&!"sw914".equals(ecu)){
    frameFile=new File(dir,filename+".frames.csv");frames=new PrintWriter(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(frameFile),StandardCharsets.US_ASCII)));frames.println(XdlExport.JOURNAL_HEADER);frames.flush();
    if(custom!=null){File source=new File(getFilesDir(),"definition.adx");try(InputStream in=new FileInputStream(source);OutputStream out=new FileOutputStream(new File(dir,filename+".adx"))){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}}
    xdlState="pending";
   }
   if(rawEnabled){raw=new PrintWriter(new BufferedWriter(new FileWriter(new File(dir,filename+".raw.txt"))));raw.println("# Mode="+activeMode+" | "+new Date()+" | BMW Logger 0.8.1-beta | "+ecu+" | "+(simulated?"SIMULATED NOT ECU":"REAL ECU"));raw.println("# SW="+safe(i.getStringExtra("fw"))+" | note="+safe(i.getStringExtra("note")));raw.flush();}
   csv=new PrintWriter(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File(dir,filename+".csv")),StandardCharsets.UTF_8)));events=new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir,filename+".events.csv")),StandardCharsets.UTF_8));
   csv.print("elapsed_ms");for(String name:names)csv.print(","+name);csv.println(",simulation_flag");csv.flush();events.println("elapsed_ms,event");events.flush();
   meta=new File(dir,filename+".meta.properties");metadata(meta,i,"RUNNING");event(simulated?"SIMULATION START":"SESSION START");
   if(useAux){aux=new AuxReceiver(this,i.getStringExtra("auxDevice"),simulated,start,new File(dir,filename+".aux.csv"),()->recording&&!paused&&!stop);aux.start();auxStatus=aux.status;}
   if("sw914".equals(ecu))sw914(i,dir);
   else for(int attempt=0;!stop;attempt++){
    try{open(i);if(stop)break;if("elm".equals(logMode))elm(i);else ds2(i);break;}
    catch(DefinitionException e){if(!stop){errors++;status=e.getMessage();trace("ERROR",status);event(status);}break;}
    catch(Exception e){if(stop)break;errors++;status="Errore: "+safe(e.getMessage());trace("ERROR",String.valueOf(e));event(status);values=new Double[names.length];if(!reconnect||attempt>=3||baudAttempted||e instanceof IllegalStateException)break;reconnects++;status="Riconnessione "+reconnects+"/3…";event(status);}
    finally{closeLink();}
    if(stop)break;Thread.sleep(1500L*(attempt+1));
   }
  }catch(Exception e){if(!stop){status="Errore: "+safe(e.getMessage());errors++;trace("ERROR",String.valueOf(e));}}
  finally{if(aux!=null){auxStatus=aux.display();boolean interrupted=Thread.interrupted();aux.close();if(interrupted)Thread.currentThread().interrupt();}closeLink();elapsed=SystemClock.elapsedRealtime()-start;if(stop)status=samples==0?"Sessione terminata senza campioni":"Registrazione terminata";if(simulated&&!status.startsWith("SIM"))status="SIM • "+status;flushMarkers();event(status);if(csv!=null)csv.close();if(raw!=null)raw.close();if(frames!=null){frames.close();int frameSize="x".equals(logMode)?77:"legacy".equals(logMode)?86:custom!=null&&custom.xdlEligible?custom.frameSize:0;
    if(frameSize==0)xdlState="unsupported-layout";else if(samples==0)xdlState="no-samples";else try{XdlExport.write(frameFile,new File(frameFile.getParentFile(),filename+".xdl"),frameSize,samples,sessionDate);xdlState="experimental";event("XDL sperimentale esportato");}catch(IOException ex){xdlState="failed: "+safe(ex.getMessage());event("XDL non creato: "+safe(ex.getMessage()));}}
   if(events!=null)events.close();if(meta!=null)metadata(meta,i,status);if(wake!=null&&wake.isHeld())wake.release();aux=null;running=false;recording=false;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 }
 /** M1.7.2 SW914: la lettura è gestita da LogEngine, che scrive anche il CSV compatibile con il LogViewer. */
 void sw914(Intent i,File dir)throws Exception{
  ByteLink wire;
  if(simulated)wire=new Sw914Simulator("stream".equals(logMode)?19:26);
  else{final UsbManager um=getSystemService(UsbManager.class);final String chosen=i.getStringExtra("device");UsbDevice d=um.getDeviceList().get(chosen);if(d==null)throw new IOException("Cavo USB scollegato");if(!um.hasPermission(d))throw new IOException("Permesso USB non più disponibile: riconnetti dall'app");if(d.getVendorId()!=FtdiLink.VENDOR_ID||d.getProductId()!=FtdiLink.PRODUCT_ID)throw new IOException("Serve un cavo K+DCAN con FTDI FT232R (0403:6001)");
   wire=i.getBooleanExtra("reconnect",true)?new ReopeningLink(usbPort(um,chosen)):new FtdiLink(um,d);}
  final String connected=(simulated?"SIM • ":"")+"SW914 K-line • 9600 baud";
  engine=new LogEngine(new LogEngine.Listener(){
   long previous;
   public void message(String text){event(text);if(!stop)status=text;}
   public void sessionStarted(){status=connected;previous=0;}
   public void connectionLost(){reconnects++;errors++;values=new Double[names.length];status="Collegamento perso: nuovo tentativo tra poco.";}
   public void sample(Map<Integer,Integer> read,int count,long millis){if(previous>0)latency=millis-previous;previous=millis;LoggerService.this.sample(Sw914.convert(read));if(recording)status=connected;}
  });
  try(Writer log=new OutputStreamWriter(new FileOutputStream(new File(dir,filename+".sw914.csv")),StandardCharsets.UTF_8);Writer lost=new OutputStreamWriter(new FileOutputStream(new File(dir,filename+".trace.txt")),StandardCharsets.UTF_8)){
   engine.stream="stream".equals(logMode)||"full".equals(logMode);engine.stoppedThrottle="full".equals(logMode);
   if(stop)return;
   detail="Bosch Motronic M1.7.2 SW914 • "+logMode;
   if(!engine.run(wire,Sw914.ranges(logMode),false,0,i.getBooleanExtra("reconnect",true)?1000:0,log,lost))status="Collegamento non riuscito: controlla quadro, motore spento e cavo.";
  }finally{engine=null;if(wire instanceof Closeable)((Closeable)wire).close();}
 }
 /** Dopo un distacco il cavo ricompare con un altro nome: si cerca per identificativo FTDI. */
 ReopeningLink.Port usbPort(final UsbManager um,final String chosen){return new ReopeningLink.Port(){
  String asked="";
  public ByteLink open()throws IOException{
   UsbDevice found=um.getDeviceList().get(chosen);
   if(found==null)for(UsbDevice d:um.getDeviceList().values())if(d.getVendorId()==FtdiLink.VENDOR_ID&&d.getProductId()==FtdiLink.PRODUCT_ID){found=d;break;}
   if(found==null)throw new IOException("Cavo USB scollegato");
   if(!um.hasPermission(found)){if(!found.getDeviceName().equals(asked)){asked=found.getDeviceName();um.requestPermission(found,PendingIntent.getBroadcast(LoggerService.this,8,new Intent("it.mappab.logger.USB_RETRY").setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE));}throw new IOException("Permesso USB mancante");}
   return new FtdiLink(um,found);
  }
  public boolean stopRequested(){return stop;}
  public void lost(String reason){event("Cavo USB perso: "+reason);status="Cavo USB perso: in attesa che torni.";}
  public void restored(){event("Cavo USB ricollegato.");status="Cavo USB ricollegato.";}
 };}
 void closeLink(){if(link!=null){if(highBaud&&link instanceof FtdiTransport){try{Thread.interrupted();byte[] ret=Protocol.frame((byte)0x91,(byte)0,(byte)0x25,(byte)0x80,(byte)0);trace("TX_RESTORE_9600",Protocol.hex(ret));link.write(ret);Thread.sleep(100);((FtdiTransport)link).baud(9600);}catch(Exception e){trace("ERROR","Ripristino baud non confermato: "+e);lastEvent="Se DS2 non risponde, spegnere e riaccendere il quadro a vettura ferma.";}highBaud=false;}else if(baudAttempted){lastEvent="Se DS2 non risponde ripetere il ciclo quadro a vettura ferma.";}try{link.close();}catch(Exception ignored){}link=null;}connecting=null;}
 void open(Intent i)throws Exception{
  if(simulated){link=new Simulator("adx".equals(logMode)?(custom.frameSize==77?"x":"legacy"):logMode);return;}
  if("usb".equals(activeMode)){UsbManager um=getSystemService(UsbManager.class);UsbDevice d=um.getDeviceList().get(i.getStringExtra("device"));if(d==null)throw new IOException("Cavo USB scollegato");if(!um.hasPermission(d))throw new DefinitionException("Permesso USB non più disponibile: riconnetti dall'app");link=new FtdiTransport(um,d);}
  else if("wifi".equals(activeMode)){Socket socket=null;ConnectivityManager cm=getSystemService(ConnectivityManager.class);for(Network net:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(net);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){socket=net.getSocketFactory().createSocket();break;}}if(socket==null)throw new IOException("Collegare il telefono al Wi-Fi dell'adattatore");connecting=socket;try{socket.connect(new InetSocketAddress(i.getStringExtra("host"),i.getIntExtra("port",35000)),4500);link=new StreamTransport(socket,socket.getInputStream(),socket.getOutputStream());connecting=null;}catch(Exception e){socket.close();throw e;}}
  else if("bt".equals(activeMode)){BluetoothAdapter ba=getSystemService(BluetoothManager.class).getAdapter();if(ba==null)throw new DefinitionException("Bluetooth non disponibile");BluetoothSocket s=ba.getRemoteDevice(i.getStringExtra("device")).createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"));connecting=s;try{s.connect();link=new StreamTransport(s,s.getInputStream(),s.getOutputStream());connecting=null;}catch(Exception e){s.close();throw e;}}
  else if("ble".equals(activeMode)){BluetoothAdapter ba=getSystemService(BluetoothManager.class).getAdapter();link=new BleTransport(this,ba.getRemoteDevice(i.getStringExtra("device")));}else throw new DefinitionException("Trasporto sconosciuto");
 }
 static final class DefinitionException extends IOException{DefinitionException(String m){super(m);}}
 void trace(String d,String v){if(raw!=null){raw.println((SystemClock.elapsedRealtime()-start)+" "+d+" "+v.replace("\r","\\r").replace("\n","\\n"));raw.flush();if(raw.checkError())lastEvent="Scrittura RAW fallita";}}
 void event(String e){lastEvent=safe(e);if(events!=null){events.println((SystemClock.elapsedRealtime()-start)+",\""+lastEvent.replace("\"","\"\"")+"\"");events.flush();}}
 void flushMarkers(){String m;while((m=pendingMarkers.poll())!=null)event(m);}
 void sample(Double[] v){sample(v,null,null,null);}
 void sample(Double[] v,byte[] req,byte[] response,byte[] setup){long now=SystemClock.elapsedRealtime();elapsed=now-start;if(aux!=null){auxStatus=aux.display();v=aux.merge(v,now);}values=v; synchronized(history){history.add(new Point(elapsed,v));while(history.size()>360)history.remove(0);}
  flushMarkers();
  if(!recording){if(trigger>0&&custom!=null){status="Trigger RPM non disponibile con ADX";return;}if(trigger>0&&(v[0]==null||v[0]<trigger)){status=(simulated?"SIM • ":"")+"In attesa di "+trigger+" RPM";return;}recording=true;event("RECORD START");}
  if(paused)return;
  if(frames!=null&&req!=null){frames.println(XdlExport.journalLine(elapsed,req,response,setup,simulated));frames.flush();if(frames.checkError())throw new IllegalStateException("Scrittura journal DS2 fallita");}
  samples++;if(firstSample==0)firstSample=now;hz=samples>1?(samples-1)*1000.0/Math.max(1,now-firstSample):0;csv.print(elapsed);for(int j=0;j<v.length;j++){Double d=v[j];boolean enabled=j>=ecuCount||custom!=null||"sw914".equals(ecu)||selected[j]||j==0;csv.print(d==null||!enabled?",":String.format(Locale.US,",%.4f",d));}csv.println(simulated?",1":",0");csv.flush();if(csv.checkError())throw new IllegalStateException("Scrittura CSV fallita");
 }
 void delay(long cycleStart,int min)throws InterruptedException{int wait=limitHz>0?Math.max(min,(int)(1000.0/limitHz-(SystemClock.elapsedRealtime()-cycleStart))):min;if(wait>0)Thread.sleep(wait);}
 byte[] dsRequest(byte[] req)throws Exception {long t=SystemClock.elapsedRealtime();trace("TX",Protocol.hex(req));link.write(req);ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] b=new byte[512];while(!stop&&SystemClock.elapsedRealtime()-t<1500){int n=link.read(b);if(n>0){buf.write(b,0,n);trace("RX",Protocol.hex(Arrays.copyOf(b,n)));if(buf.size()>4096)throw new IOException("Buffer DS2 troppo lungo");byte[] resp=Protocol.response(buf.toByteArray(),req);if(resp!=null){latency=SystemClock.elapsedRealtime()-t;if(resp[2]!=(byte)0xA0)throw new IOException("DS2 risposta "+Protocol.hex(resp));return resp;}}else Thread.sleep(3);}throw new IOException("Timeout DS2");}
 void ds2(Intent i)throws Exception{
  byte[] id=dsRequest(Protocol.frame((byte)0));String ascii=new String(id,3,id.length-4,StandardCharsets.US_ASCII).replaceAll("[^ -~]","?");detail="DME: "+ascii;trace("ID",ascii);
  boolean stock="stock".equals(logMode),x="x".equals(logMode);
  if(stock&&!Protocol.knownId(ascii))throw new DefinitionException("DME risponde; ID non riconosciuto. Solo traccia ID.");
  if(!stock&&!simulated&&!Protocol.knownId(ascii))throw new DefinitionException("ID DME non riconosciuto: nessun comando esteso inviato");
  if(i.getBooleanExtra("fastbaud",false)&&!stock&&!simulated&&link instanceof FtdiTransport){baudAttempted=true;dsRequest(Protocol.frame((byte)0x91,(byte)1,(byte)0xE8,(byte)0x48,(byte)0));((FtdiTransport)link).baud(125000);highBaud=true;trace("BAUD","125000");}
  List<Protocol.Field> fields=null;byte[] setup=null;
  if(stock){fields=Protocol.stockFields(selected);try{setup=Protocol.stockRequest(ascii,fields);dsRequest(setup);}catch(Exception first){if(fields.size()<=8||stop)throw first;trace("FALLBACK","Lista completa non accettata: ritento con 8 canali");event("Lista DS2 ridotta per compatibilità");fields=new ArrayList<>(fields.subList(0,8));setup=Protocol.stockRequest(ascii,fields);dsRequest(setup);}}
  String connected=(simulated?"SIM • ":"")+"DS2 "+(stock?"telegramma standard ("+fields.size()+" canali)":x?"MS43X001":custom!=null?"ADX "+custom.desc:"MS4X 2.9")+" • "+(highBaud?"125000":"9600")+" baud";
  status=connected;int fails=0;
  while(!stop){long t=SystemClock.elapsedRealtime();try{byte[] req=stock?Protocol.frame((byte)11,(byte)0):Extended.REQUEST;byte[] resp=dsRequest(req);Double[] v;try{v=stock?Protocol.stockDecode(resp,fields):custom!=null?custom.decode(resp):Extended.decode(resp,x);}catch(IllegalArgumentException ex){throw new DefinitionException("Formato risposta diverso dalla definizione: "+ex.getMessage());}sample(v,req,resp,setup);if(recording)status=connected;fails=0;}catch(DefinitionException e){throw e;}catch(Exception e){if(stop)break;errors++;trace("ERROR",String.valueOf(e));values=new Double[names.length];if(++fails>=3)throw e;}delay(t,simulated?50:highBaud?5:25);}
 }
 String command(String cmd,int timeout)throws Exception {long t=SystemClock.elapsedRealtime();trace("TX",cmd);link.write((cmd+"\r").getBytes(StandardCharsets.US_ASCII));ByteArrayOutputStream q=new ByteArrayOutputStream();byte[] b=new byte[512];while(!stop&&SystemClock.elapsedRealtime()-t<timeout){int n=link.read(b);if(n>0){q.write(b,0,n);String s=q.toString("US-ASCII");if(s.contains(">")){latency=SystemClock.elapsedRealtime()-t;trace("RX",s);return s.substring(0,s.indexOf('>'));}if(q.size()>32768)throw new IOException("Risposta ELM troppo lunga");}Thread.sleep(5);}trace("RX_INCOMPLETE",q.toString("US-ASCII"));throw new IOException("Timeout ELM: "+cmd);}
 void elm(Intent i)throws Exception{
  command("ATZ",3500);command("ATE0",1500);command("ATL0",1500);command("ATS0",1500);command("ATH0",1500);String id=command("ATI",1500).trim();String desc=command("AT@1",1500).trim();String volt=command("ATRV",1500).trim();command("ATSP0",1500);String b0=command("0100",15000);byte[] bitmap=Protocol.obdData(b0,0);if(bitmap==null||bitmap.length<4)throw new IOException("ECU non risponde al PID 0100: "+b0.trim());
  String proto=command("ATDP",1500).trim();detail=id+" • "+proto+" • "+volt+" • "+desc;ArrayList<Integer> available=new ArrayList<>();byte[] b20=null,b40=null;
  if(Protocol.supports(bitmap,32))b20=Protocol.obdData(command("0120",3000),32);if(Protocol.supports(b20,32))b40=Protocol.obdData(command("0140",3000),64);
  for(int p:Protocol.PIDS)if((p<=32?Protocol.supports(bitmap,p):p<=64?Protocol.supports(b20,p-32):Protocol.supports(b40,p-64))&&(selected[Protocol.pidIndex(p)]||p==12))available.add(p);
  if(available.isEmpty())throw new DefinitionException("Nessun PID selezionato supportato");String connected=(simulated?"SIM • ":"")+"ELM • "+available.size()+" PID";status=connected;trace("PIDS",available.toString());int fails=0;
  while(!stop){long t=SystemClock.elapsedRealtime();Double[] v=new Double[ecuCount];int ok=0;for(int p:available){if(stop)break;try{Double x=Protocol.decode(p,Protocol.obdData(command(String.format(Locale.US,"01%02X",p),2500),p));if(x!=null){v[Protocol.pidIndex(p)]=x;ok++;}else errors++;}catch(Exception e){if(stop)break;errors++;trace("ERROR",String.valueOf(e));throw e;}}if(!stop){if(ok==0){if(++fails>=3)throw new IOException("Nessun valore valido");}else{fails=0;sample(v);if(recording)status=connected;}}delay(t,50);}
 }
}
