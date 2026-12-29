package it.mappab.logger;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.*;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
public final class Adx {
 interface Expr {double value(double x);}
 static final class Formula {
  final String s; int p,depth;Formula(String s){this.s=s.replaceAll("\\s+","").toUpperCase(Locale.ROOT);if(this.s.length()>150)throw new IllegalArgumentException("Formula troppo lunga");}
  Expr compile(){Expr e=and();if(p!=s.length())throw new IllegalArgumentException("Formula non supportata");return e;}
  boolean eat(char c){if(p<s.length()&&s.charAt(p)==c){p++;return true;}return false;}
  Expr and(){Expr a=add();while(eat('&')){Expr l=a,r=add();a=x->(long)l.value(x)&(long)r.value(x);}return a;}
  Expr add(){Expr a=mul();while(p<s.length()&&(s.charAt(p)=='+'||s.charAt(p)=='-')){char op=s.charAt(p++);Expr l=a,r=mul();a=x->op=='+'?l.value(x)+r.value(x):l.value(x)-r.value(x);}return a;}
  Expr mul(){Expr a=atom();while(p<s.length()&&(s.charAt(p)=='*'||s.charAt(p)=='/')){char op=s.charAt(p++);Expr l=a,r=atom();a=x->op=='*'?l.value(x)*r.value(x):l.value(x)/r.value(x);}return a;}
  Expr atom(){if(++depth>24)throw new IllegalArgumentException("Formula complessa");try{if(eat('-')){Expr e=atom();return x->-e.value(x);}if(eat('+'))return atom();if(eat('(')){Expr e=and();if(!eat(')'))throw new IllegalArgumentException("Parentesi");return e;}if(eat('X'))return x->x;int start=p;while(p<s.length()&&(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'))p++;if(p==start)throw new IllegalArgumentException("Funzione/variabile non supportata");double d=Double.parseDouble(s.substring(start,p));return x->d;}finally{depth--;}}
 }
 static final class Channel {String title,id;int off,size,mask,result;boolean le,signed,bit;Expr expr;
  Double decode(byte[] payload){if(off<0||off+size>payload.length)return null;long v=0;for(int j=0;j<size;j++){int k=le?off+size-1-j:off+j;v=(v<<8)|(payload[k]&255);}
   if(bit)return (v&mask)==result?1.0:0.0;if(signed&&(v&(1L<<(size*8-1)))!=0)v-=1L<<(size*8);double d=expr.value(v);return Double.isFinite(d)?d:null;}}
 public final int frameSize;public final String desc;public final boolean xdlEligible; final List<Channel> channels;public final int skipped;
 Adx(int l,String d,List<Channel> c,int s,boolean x){frameSize=l;desc=d;channels=c;skipped=s;xdlEligible=x;}
 static String val(Element e,String tag,String def){NodeList n=e.getElementsByTagName(tag);return n.getLength()>0?n.item(0).getTextContent().trim():def;}
 static int num(String s){return Integer.decode(s);}
 static boolean yes(String s){return s.equals("1")||s.equalsIgnoreCase("true");}
 public String[] names(){String[] a=new String[channels.size()];for(int i=0;i<a.length;i++)a[i]=channels.get(i).title;return a;}
 public Double[] decode(byte[] frame){if(!Protocol.valid(frame)||frame.length!=frameSize||frame[2]!=(byte)0xA0)throw new IllegalArgumentException("Frame ADX non valido (lunghezza/CRC)");byte[] p=Arrays.copyOfRange(frame,3,frame.length-1);Double[] out=new Double[channels.size()];for(int i=0;i<out.length;i++)out[i]=channels.get(i).decode(p);return out;}
 public static Adx parse(InputStream input)throws Exception{
  ByteArrayOutputStream mem=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=input.read(b))!=-1){if(mem.size()+n>2_000_000)throw new IOException("ADX > 2 MB");mem.write(b,0,n);}byte[] xml=mem.toByteArray();String unsafe=new String(xml,StandardCharsets.ISO_8859_1).replace("\u0000","").toUpperCase(Locale.ROOT);if(unsafe.contains("<!DOCTYPE")||unsafe.contains("<!ENTITY"))throw new IOException("DTD/entità esterne vietate");
  DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setExpandEntityReferences(false);try{f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);}catch(Exception ignored){}
  DocumentBuilder db=f.newDocumentBuilder();db.setEntityResolver((pub,sys)->new InputSource(new StringReader("")));
  Document doc=db.parse(new ByteArrayInputStream(xml));Element root=doc.getDocumentElement();
  if(!root.getTagName().equals("ADXFORMAT"))throw new IOException("Non è un file ADX");
  NodeList sends=root.getElementsByTagName("ADXCSENDCOMMAND");boolean allowed=false;for(int i=0;i<sends.getLength();i++){Element e=(Element)sends.item(i);if(val(e,"bytestring","").replaceAll("\\s","").equalsIgnoreCase("12050BB0AC"))allowed=true;}if(!allowed)throw new IOException("Richiesta di monitoraggio 0B B0 non trovata");
  int frameSize=0;String hash="";boolean xdl=false;int matching=0;NodeList listens=root.getElementsByTagName("ADXCLISTENPACKET");for(int i=0;i<listens.getLength();i++){Element e=(Element)listens.item(i);String h=val(e,"headerstring","").replaceAll("\\s","").toUpperCase(Locale.ROOT);if(h.equals("124DA0")||h.equals("1256A0")){int l=Integer.parseInt(h.substring(2,4),16);if(num(val(e,"packetsize","0"))==l-4){if(frameSize!=0&&frameSize!=l)throw new IOException("Layout ADX ambiguo");frameSize=l;hash=e.getAttribute("idhash");matching++;xdl=e.getAttribute("id").equals("DATAREPLY")&&hash.equalsIgnoreCase("0xDAA83ACD")&&val(e,"packetoffsetinbody","-1").equals("0")&&num(val(e,"packetbodylength","0"))==l-3;}}}
  if(frameSize==0||hash.isEmpty())throw new IOException("Solo ADX MS43X001/2.9, frame 77/86 byte");
  List<Channel> out=new ArrayList<>();Set<String> ids=new HashSet<>();int skip=0;NodeList nodes=root.getChildNodes();for(int i=0;i<nodes.getLength();i++){if(!(nodes.item(i) instanceof Element))continue;Element e=(Element)nodes.item(i);boolean bit=e.getTagName().equals("ADXBITMASK");if(!bit&&!e.getTagName().equals("ADXVALUE"))continue;try{
   if(out.size()>=160)throw new IllegalArgumentException("limite canali");String parent=val(e,"parentcmdidhash","");if(!parent.equalsIgnoreCase(hash))throw new IllegalArgumentException("parent");Channel c=new Channel();c.id=e.getAttribute("id");if(c.id.isEmpty()||ids.contains(c.id))throw new IllegalArgumentException("id");c.off=num(val(e,"packetoffset","-1"));c.bit=bit;c.size=bit?1:num(val(e,"sizeinbits","8"))/8;if(!bit&&num(val(e,"sizeinbits","8"))%8!=0)throw new IllegalArgumentException("size");if(c.size<1||c.size>4||c.off<0||c.off+c.size>frameSize-4)throw new IllegalArgumentException("bounds");
   c.le=(num(val(e,"flags","0"))&2)!=0||yes(e.getAttribute("lsbfirst"));c.signed=yes(e.getAttribute("signed"));
   if(bit){if(!val(e,"bitop","").equalsIgnoreCase("AND"))throw new IllegalArgumentException("bit");c.mask=num(val(e,"operand","0"));c.result=num(val(e,"result","0"));if(c.mask<=0||c.mask>255||c.result!=(c.result&c.mask))throw new IllegalArgumentException("mask");}
   else{if(yes(e.getAttribute("float")))throw new IllegalArgumentException("float");Element m=(Element)e.getElementsByTagName("MATH").item(0);if(m==null||!m.getAttribute("lookupidhash").isEmpty())throw new IllegalArgumentException("lookup");NodeList vars=m.getElementsByTagName("VAR");if(vars.getLength()!=1)throw new IllegalArgumentException("links");Element v=(Element)vars.item(0);if(!v.getAttribute("type").equals("native")||!v.getAttribute("varID").equalsIgnoreCase("X"))throw new IllegalArgumentException("links");c.expr=new Formula(m.getAttribute("equation")).compile();}
   String unit=bit?"0/1":val(e,"units","");String title=e.getAttribute("title");c.title=(title+" ["+c.id+"]"+(unit.isEmpty()?"":" "+unit)).replaceAll("[\\r\\n,\"]"," ").trim();if(c.title.length()>160)c.title=c.title.substring(0,160);ids.add(c.id);out.add(c);
  }catch(Exception unsupported){skip++;}}
  if(out.isEmpty())throw new IOException("Nessun canale supportato");
  return new Adx(frameSize,frameSize==77?"MS43X001 layout":"MS4X 2.9 layout",out,skip,xdl&&matching==1);
 }
}
