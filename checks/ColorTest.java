package in.manan.framepilot;
import java.util.*;
class ColorTest {
 public static void main(String[] args){
  int[] sample={0xff807060,0xff808080,0xffa08060};
  Enhance e=new Enhance(sample); int[] a=sample.clone(); e.apply(a,3);
  if(((a[0]>>16&255)-(a[0]&255))<=40 || (a[1]&255)!=(a[1]>>16&255))throw new AssertionError();
  Random r=new Random(42);int w=91,h=101;
  int[] img=new int[w*h],out=new int[w*h],tiled=out.clone();
  for(int i=0;i<img.length;i++)img[i]=r.nextInt()|0xff000000;
  e.tile(img,out,w,h,0,h);
  for(int row=0;row<h;row+=48){
   int n=Math.min(48,h-row),first=Math.max(0,row-1),end=Math.min(h,row+n+1);
   int[] b=new int[n*w];
   e.tile(Arrays.copyOfRange(img,first*w,end*w),b,w,n,row-first,end-first);
   System.arraycopy(b,0,tiled,row*w,b.length);
  }
  if(!Arrays.equals(out,tiled))throw new AssertionError();
  System.out.println("Vibrance, neutral and tile checks passed");
 }
}
