package in.manan.framepilot;

import android.graphics.*;
import java.io.*;

final class EightK {
 static final int W=5760,H=7680,ROWS=128;
 interface Painter {void paint(Canvas c);}
 interface Progress {boolean update(int percent);}
 static void encode(OutputStream out,Painter painter,Progress progress)throws IOException{
  Bitmap band=Bitmap.createBitmap(W,ROWS,Bitmap.Config.ARGB_8888);
  try{
   Canvas canvas=new Canvas(band);
   JpegBands jpeg=new JpegBands(out,W,H,ROWS);
   int[] rgb=new int[W*ROWS];byte[] yuv=new byte[W*ROWS*3/2];
   ByteArrayOutputStream part=new ByteArrayOutputStream(256*1024);
   YuvImage image=new YuvImage(yuv,ImageFormat.NV21,W,ROWS,null);
   for(int row=0;row<H;row+=ROWS){
    if(!progress.update(row*100/H))throw new InterruptedIOException();
    canvas.save();canvas.translate(0,-row);painter.paint(canvas);canvas.restore();
    band.getPixels(rgb,0,W,0,0,W,ROWS);
    convert(rgb,yuv);
    part.reset();
    if(!image.compressToJpeg(new Rect(0,0,W,ROWS),96,part))throw new IOException("JPEG failed");
    jpeg.band(part.toByteArray());
   }
  }finally{band.recycle();}
 }
 private static byte clip(int v){return (byte)Math.min(255,Math.max(0,v));}
 // Full-range JPEG YCbCr. Average 2 x 2 pixels for each VU pair.
 static void convert(int[] rgb,byte[] dst){
  int j=rgb.length;
  for(int i=0;i<rgb.length;i++){
   int c=rgb[i];dst[i]=(byte)((77*(c>>16&255)+150*(c>>8&255)+29*(c&255)+128)>>8);
  }
  for(int y=0;y<ROWS;y+=2)for(int x=0;x<W;x+=2){
   int i=y*W+x,a=rgb[i],b=rgb[i+1],c=rgb[i+W],d=rgb[i+W+1];
   int r=(a>>16&255)+(b>>16&255)+(c>>16&255)+(d>>16&255);
   int g=(a>>8&255)+(b>>8&255)+(c>>8&255)+(d>>8&255);
   int l=(a&255)+(b&255)+(c&255)+(d&255);
   dst[j++]=clip(128+((128*r-107*g-21*l+512)>>10));
   dst[j++]=clip(128+((-43*r-85*g+128*l+512)>>10));
  }
 }
}
