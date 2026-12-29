package it.mappab.logger;
import android.bluetooth.*;
import android.content.Context;
import android.os.Build;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
/** Two common BLE serial layouts. No guessing at arbitrary write characteristics. */
final class BleTransport implements Transport {
 static final UUID CCC=uuid("00002902-0000-1000-8000-00805f9b34fb");
 static UUID uuid(String s){return UUID.fromString(s);}
 final CountDownLatch ready=new CountDownLatch(1);
 final LinkedBlockingQueue<byte[]> incoming=new LinkedBlockingQueue<>(128);
 volatile BluetoothGatt gatt;
 volatile BluetoothGattCharacteristic tx,rx;
 volatile String error;
 volatile boolean closed;
 volatile CountDownLatch written;
 byte[] pending; int pos;
 final BluetoothGattCallback callback=new BluetoothGattCallback(){
  @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){
   if(status==0&&state==BluetoothProfile.STATE_CONNECTED){if(!g.discoverServices())fail("Impossibile scoprire servizi GATT");}
   else fail("BLE disconnesso ("+status+")");
  }
  @Override public void onServicesDiscovered(BluetoothGatt g,int status){
   if(status!=0){fail("Ricerca servizi BLE fallita");return;}
   BluetoothGattService s=g.getService(uuid("0000ffe0-0000-1000-8000-00805f9b34fb"));
   if(s!=null){tx=s.getCharacteristic(uuid("0000ffe1-0000-1000-8000-00805f9b34fb"));rx=tx;}
   if(tx==null||rx==null){s=g.getService(uuid("6e400001-b5a3-f393-e0a9-e50e24dcca9e"));if(s!=null){tx=s.getCharacteristic(uuid("6e400002-b5a3-f393-e0a9-e50e24dcca9e"));rx=s.getCharacteristic(uuid("6e400003-b5a3-f393-e0a9-e50e24dcca9e"));}}
   if(tx==null||rx==null){fail("Profilo BLE non supportato (FFE0/FFE1 o Nordic UART richiesto)");return;}
   int p=tx.getProperties();if((p&(BluetoothGattCharacteristic.PROPERTY_WRITE|BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE))==0){fail("BLE TX non scrivibile");return;}
   int r=rx.getProperties();if((r&(BluetoothGattCharacteristic.PROPERTY_NOTIFY|BluetoothGattCharacteristic.PROPERTY_INDICATE))==0){fail("BLE RX senza notifiche");return;}
   BluetoothGattDescriptor d=rx.getDescriptor(CCC);
   if(d==null||!g.setCharacteristicNotification(rx,true)){fail("Notifiche BLE non disponibili");return;}
   byte[] enable=(r&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
   d.setValue(enable);if(!g.writeDescriptor(d))fail("Abilitazione notifiche BLE fallita");
  }
  @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){if(status!=0)fail("Notifiche BLE rifiutate");else ready.countDown();}
  @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){if(rx!=null&&c.getUuid().equals(rx.getUuid()))receive(c.getValue());}
  @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){if(rx!=null&&c.getUuid().equals(rx.getUuid()))receive(value);}
  @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int status){if(status!=0)fail("BLE TX errore "+status);CountDownLatch l=written;if(l!=null)l.countDown();}
 };
 void receive(byte[] b){if(b!=null&&!incoming.offer(b.clone()))fail("Buffer BLE pieno");}
 void fail(String s){error=s;ready.countDown();CountDownLatch l=written;if(l!=null)l.countDown();}
 BleTransport(Context context,BluetoothDevice d)throws IOException{
  try{gatt=d.connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE);if(gatt==null||!ready.await(12,TimeUnit.SECONDS))throw new IOException("Timeout connessione BLE");check();}
  catch(Exception e){close();throw new IOException(e.getMessage(),e);}
 }
 void check()throws IOException{if(closed||error!=null)throw new IOException(error==null?"BLE chiuso":error);}
 public void write(byte[] b)throws IOException{
  check();for(int off=0;off<b.length;off+=20){byte[] chunk=Arrays.copyOfRange(b,off,Math.min(off+20,b.length));
   boolean response=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0;
   tx.setWriteType(response?BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);tx.setValue(chunk);written=new CountDownLatch(1);
   if(!gatt.writeCharacteristic(tx))throw new IOException("Impossibile inviare dati BLE");
   try{if(!written.await(3,TimeUnit.SECONDS))throw new IOException("Timeout scrittura BLE");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("Interrotto");}check();
  }
 }
 public int read(byte[] b)throws IOException{check();if(pending==null||pos==pending.length){pending=incoming.poll();pos=0;}if(pending==null)return 0;int len=Math.min(b.length,pending.length-pos);System.arraycopy(pending,pos,b,0,len);pos+=len;return len;}
 public void close(){closed=true;BluetoothGatt g=gatt;if(g!=null){try{g.disconnect();}finally{g.close();}}ready.countDown();}
}
