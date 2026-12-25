package in.manan.framepilot;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
class ExportTest {
 public static void main(String[] args)throws Exception{
  int w=5760,h=7680,rows=128;
  try(OutputStream out=new BufferedOutputStream(new FileOutputStream(args[0]))){
   JpegBands writer=new JpegBands(out,w,h,rows);
   BufferedImage im=new BufferedImage(w,rows,BufferedImage.TYPE_INT_RGB);
   for(int top=0;top<h;top+=rows){
    for(int y=0;y<rows;y++)for(int x=0;x<w;x++)
     im.setRGB(x,y,(x*255/w<<16)|((top+y)*255/h<<8)|((top/rows%2)*160+40));
    ByteArrayOutputStream buf=new ByteArrayOutputStream();
    ImageIO.write(im,"jpeg",buf);
    writer.band(buf.toByteArray());
   }
  }
  BufferedImage decoded=ImageIO.read(new File(args[0]));
  if(decoded.getWidth()!=w||decoded.getHeight()!=h)throw new AssertionError();
  for(int y=64;y<h;y+=rows)for(int x=64;x<w;x+=128){
   int c=decoded.getRGB(x,y);
   if(Math.abs((c&255)-(y/rows%2*160+40))>8||Math.abs((c>>8&255)-y*255/h)>8||Math.abs((c>>16&255)-x*255/w)>8)throw new AssertionError();
  }
  System.out.println("5760 x 7680 full decode and all 60 bands verified");
 }
}
