package it.mappab.logger;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
/** Streaming numeric CSV reader; retains bounded chart points and exact aggregate stats. */
public final class LogData {
 public static final class Stat {public long n;public double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY,sum;void add(double v){if(!Double.isFinite(v))return;n++;min=Math.min(min,v);max=Math.max(max,v);sum+=v;}public double mean(){return n==0?Double.NaN:sum/n;}}
 public static final class Row{public final double t;public final Double[] values;Row(double t,Double[] v){this.t=t;values=v;}}
 public final String[] names;public final Stat[] stats;public final List<Row> points=new ArrayList<>();public long count;public double duration;public final String axis;public double firstTime=Double.NaN,lastTime=Double.NaN;public long invalidRows;
 private LogData(String[] n,String axis){names=n;this.axis=axis;stats=new Stat[n.length];for(int i=0;i<n.length;i++)stats[i]=new Stat();}
 static List<String> split(String s,char separator){List<String> a=new ArrayList<>();StringBuilder b=new StringBuilder();boolean quoted=false;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"'){if(quoted&&i+1<s.length()&&s.charAt(i+1)=='"'){b.append('"');i++;}else quoted=!quoted;}else if(c==separator&&!quoted){a.add(b.toString());b.setLength(0);}else b.append(c);}if(quoted)throw new IllegalArgumentException("CSV multilinea non supportato");a.add(b.toString());return a;}
 static Double number(String s,char sep){try{if(sep==';')s=s.replace(',','.');double d=Double.parseDouble(s.trim());return Double.isFinite(d)?d:null;}catch(Exception e){return null;}}
 public static LogData read(InputStream input)throws IOException{
  try(BufferedReader br=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8),65536)){
   String header;do{header=br.readLine();if(header==null)throw new IOException("CSV vuoto");}while(header.trim().isEmpty()||header.startsWith("#"));header=header.replace("\uFEFF","");char sep=split(header,';').size()>split(header,',').size()?';':',';List<String> h=split(header,sep);
   if(h.size()<2||h.size()>256)throw new IOException("Intestazione CSV non supportata");
   String first=h.get(0).trim().toLowerCase(Locale.ROOT);boolean ms=first.equals("elapsed_ms")||first.contains("millisecond")||first.equals("time_ms")||first.equals("time (ms)")||first.equals("time [ms]");boolean sec=!ms&&(first.equals("time")||first.equals("time (s)")||first.equals("time (sec)")||first.equals("time (seconds)")||first.equals("time [s]")||first.equals("time_sec")||first.equals("seconds")||first.equals("elapsed_s")||first.equals("tempo (s)")||first.equals("timestamp (s)"));boolean time=ms||sec;
   String[] names=new String[h.size()-(time?1:0)];for(int i=0;i<names.length;i++)names[i]=h.get(i+(time?1:0)).trim();LogData d=new LogData(names,time?"s":"campione");
   String line;int stride=1;Row last=null;while((line=br.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;if(line.length()>200000)throw new IOException("Riga troppo lunga");List<String> a;try{a=split(line,sep);}catch(Exception e){d.invalidRows++;continue;}if(a.size()!=h.size()){d.invalidRows++;continue;}
    Double t=time?number(a.get(0),sep):(double)d.count;if(t==null){d.invalidRows++;continue;}if(ms)t/=1000;if(Double.isNaN(d.firstTime))d.firstTime=t;if(!Double.isNaN(d.lastTime)&&t<d.lastTime){d.invalidRows++;continue;}d.lastTime=t;
    Double[] v=new Double[names.length];boolean any=false;for(int j=0;j<v.length;j++){v[j]=number(a.get(j+(time?1:0)),sep);if(v[j]!=null){d.stats[j].add(v[j]);any=true;}}
    if(!any)continue;
    last=new Row(t-d.firstTime,v);d.count++;if((d.count-1)%stride==0)d.points.add(last);if(d.points.size()>5000){for(int k=d.points.size()-1;k>=0;k--)if(k%2==1)d.points.remove(k);stride*=2;}
   }
   if(last!=null&&(d.points.isEmpty()||d.points.get(d.points.size()-1)!=last))d.points.add(last);d.duration=Double.isNaN(d.firstTime)?0:d.lastTime-d.firstTime;return d;
  }
 }
 public int find(String name){for(int j=0;j<names.length;j++)if(names[j].equals(name))return j;return -1;}
 public boolean isSimulated(){int i=find("simulation_flag");return i>=0&&stats[i].n>0&&stats[i].max>0;}
 public int rpmIndex(){for(int j=0;j<names.length;j++){String s=names[j].toLowerCase(Locale.ROOT);if(s.equals("rpm")||s.startsWith("engine speed"))return j;}return -1;}
 public int loadIndex(){int p=find("Carico ms");if(p>=0&&stats[p].n>0)return p;p=find("Carico mg/ciclo");if(p>=0&&stats[p].n>0)return p;p=find("Carico %");if(p>=0&&stats[p].n>0)return p;for(int j=0;j<names.length;j++)if(names[j].toLowerCase(Locale.ROOT).contains("engine load")&&stats[j].n>0)return j;return -1;}
 public static final class Heat{public final double[][] sum=new double[10][10];public final int[][] n=new int[10][10];public final double maxLoad;Heat(double m){maxLoad=m;}}
 // Based on plotted points (downsampled for large files); counts are displayed, no interpolated cells.
 public Heat heat(int rpm,int load,int val){double max=stats[load].max;Heat h=new Heat(Math.max(10,Math.ceil(max/10)*10));for(Row r:points){Double x=r.values[rpm],y=r.values[load],z=r.values[val];if(x==null||y==null||z==null||x<0||x>=8000||y<0)continue;int i=(int)(x/800),j=Math.min(9,(int)(y/h.maxLoad*10));h.sum[i][j]+=z;h.n[i][j]++;}return h;}
}
