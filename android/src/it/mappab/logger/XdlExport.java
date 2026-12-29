package it.mappab.logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Experimental single DATAREPLY stream, based on the observed TunerPro XDL v3 layout.
 * No external template bytes, calibration reconstruction, or arbitrary ADX commands. */
public final class XdlExport {
    static final String JOURNAL_HEADER="elapsed_ms,request_hex,response_hex,setup_hex,simulation_flag";
    static final int HEADER=95, HASH=0xDAA83ACD;
    static final long U32=0xffffffffL;
    static String journalLine(long ms,byte[] req,byte[] response,byte[] setup,boolean simulated) {
        if(ms<0 || !Protocol.valid(req)||!Protocol.valid(response)||response[2]!=(byte)0xA0)
            throw new IllegalArgumentException("Frame DS2 non valido");
        return ms+","+Protocol.hex(req)+","+Protocol.hex(response)+","+(setup==null?"":Protocol.hex(setup))+","+(simulated?"1":"0");
    }
    static void le(RandomAccessFile out,long x,int bytes)throws IOException{
        for(int i=0;i<bytes;i++)out.write((int)(x>>>(i*8))&255);
    }
    static void header(RandomAccessFile out,int payload,Date date)throws IOException{
        le(out,3,4);le(out,HEADER,4);le(out,0,4);
        Calendar c=Calendar.getInstance();c.setTime(date);
        for(int v:new int[]{c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_WEEK)-1,
            c.get(Calendar.DAY_OF_MONTH),c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),
            c.get(Calendar.SECOND),c.get(Calendar.MILLISECOND)})le(out,v,2);
        le(out,0,8);le(out,0,4);le(out,1,4);le(out,HASH,4);
        byte[] name="DATAREPLY".getBytes(StandardCharsets.US_ASCII);out.write(name);
        for(int i=name.length;i<18;i++)out.write(0);
        le(out,8,2);le(out,payload,4);le(out,payload,4);
        out.write(18);for(int i=0;i<18;i++)out.write(255);
        if(out.getFilePointer()!=HEADER)throw new IOException("Header XDL non valido");
    }
    /** Atomic output; only one exact profile and accepted recording samples. */
    public static long write(File journal,File target,int frameSize,long expected,Date date)throws IOException{
        if(frameSize!=77&&frameSize!=86)throw new IOException("Layout XDL non supportato");
        if(expected<=0)throw new IOException("Nessun campione");
        File temp=new File(target.getPath()+".part");
        if(target.exists()||temp.exists())throw new IOException("Destinazione XDL già presente");
        long count=0,first=-1,previous=-1;String origin=null;
        try{
            try(BufferedReader br=new BufferedReader(new InputStreamReader(new FileInputStream(journal),StandardCharsets.US_ASCII));
                RandomAccessFile out=new RandomAccessFile(temp,"rw")){
                if(!JOURNAL_HEADER.equals(br.readLine()))throw new IOException("Intestazione journal non valida");
                header(out,frameSize-4,date);String line;
                while((line=br.readLine())!=null){
                    if(line.length()>2048)throw new IOException("Riga journal troppo lunga");
                    String[] a=line.split(",",-1);
                    if(a.length!=5||!a[1].equalsIgnoreCase(Protocol.hex(Extended.REQUEST))||!a[3].isEmpty())
                        throw new IOException("Richiesta o layout non compatibile XDL");
                    if(!a[4].equals("0")&&!a[4].equals("1")||origin!=null&&!origin.equals(a[4]))throw new IOException("Origine dati incoerente");origin=a[4];
                    long t;byte[] response;
                    try{t=Long.parseLong(a[0]);response=Protocol.unhex(a[2]);}catch(IllegalArgumentException ex){throw new IOException("Riga journal non valida",ex);}
                    if(t<0||t<previous||response.length!=frameSize||!Protocol.valid(response)||response[2]!=(byte)0xA0)
                        throw new IOException("Timestamp/frame XDL non valido");
                    if(first<0)first=t;previous=t;
                    long next=out.getFilePointer()+12+frameSize-4;
                    if(next>=U32||t-first>U32||count>=U32)throw new IOException("Limite XDL superato");
                    le(out,next,4);le(out,t-first,4);le(out,0,4);out.write(response,3,frameSize-4);count++;
                }
                if(count!=expected)throw new IOException("Numero campioni incoerente: "+count+"/"+expected);
                long length=out.length();out.seek(8);le(out,length+1,4);out.seek(36);le(out,count,4);out.getFD().sync();
            }
            if(!temp.renameTo(target))throw new IOException("Salvataggio XDL fallito");
        }finally{if(temp.exists())temp.delete();}
        return count;
    }
}
