package in.manan.framepilot;

import java.io.*;
import java.util.Arrays;

// Join equal-height baseline JPEG bands at MCU restart boundaries.
// Refuse incompatible encoders (e.g. per-band optimized Huffman tables).
final class JpegBands {
 private final OutputStream out;
 private final int width,height,rows;
 private byte[] header;
 private int bands;
 JpegBands(OutputStream o,int w,int h,int r){
  out=o;width=w;height=h;rows=r;
  if(w%16!=0||r%16!=0||h%r!=0||h>65535)throw new IllegalArgumentException();
 }
 static int word(byte[] b,int i){return (b[i]&255)*256+(b[i+1]&255);}
 void band(byte[] b)throws IOException{
  if(bands*rows>=height||b.length<30||word(b,0)!=0xffd8||word(b,b.length-2)!=0xffd9)throw new IOException("Invalid band");
  int p=2,sof=0,sos=0,interval=0;
  while(p+4<b.length){
   int tag=word(b,p),size=word(b,p+2);
   if(size<2||p+2+size>b.length)throw new IOException("Bad JPEG marker");
   if(tag==0xffc0){
    sof=p;
    if(size!=17||word(b,p+5)!=rows||word(b,p+7)!=width)throw new IOException("Unexpected frame");
    int mx=1,my=1;
    for(int i=11;i<=17;i+=3){mx=Math.max(mx,(b[p+i]&255)>>4);my=Math.max(my,b[p+i]&15);}
    interval=width/(8*mx)*(rows/(8*my));
   }
   if(tag==0xffdd)throw new IOException("Unexpected restart marker");
   if(tag==0xffda){sos=p;p+=size+2;break;}
   p+=size+2;
  }
  if(sof==0||sos==0||interval<1||interval>65535)throw new IOException("Unsupported JPEG");
  if(bands==0){
   header=Arrays.copyOf(b,p);
   out.write(b,0,sof+5);out.write(height>>8);out.write(height);
   out.write(b,sof+7,sos-sof-7);
   out.write(new byte[]{(byte)255,(byte)221,0,4,(byte)(interval>>8),(byte)interval});
   out.write(b,sos,p-sos);
  }else{
   if(!Arrays.equals(header,Arrays.copyOf(b,p)))throw new IOException("Variable JPEG tables");
   out.write(255);out.write(208+((bands-1)&7));
  }
  out.write(b,p,b.length-p-2);bands++;
  if(bands*rows==height){out.write(255);out.write(217);}
 }
}
