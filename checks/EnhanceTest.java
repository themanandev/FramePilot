package in.manan.framepilot;
import java.nio.file.*;
import java.util.*;
class EnhanceTest {
 static int gray(int i){return 0xff000000 | i*0x10101;}
 public static void main(String[] files)throws Exception{
  for(int mid:new int[]{50,125,200}){
   int[] a={gray(mid-20),gray(mid),gray(mid+20)};
   Enhance e=new Enhance(a);e.apply(a,3);
   int v=Enhance.y(a[1]),span=Enhance.y(a[2])-Enhance.y(a[0]);
   if(mid==50&&v<=mid||mid==200&&v>=mid||mid==125&&span<=40)throw new AssertionError();
   System.out.println(mid+" -> "+v+" span "+span);
   int[] ramp=new int[256];for(int i=0;i<256;i++)ramp[i]=gray(i);
   e.apply(ramp,256);
   for(int i=1;i<256;i++)if(ramp[i]<ramp[i-1])throw new AssertionError();
   if(ramp[0]!=gray(0)||ramp[255]!=gray(255))throw new AssertionError();
  }
  for(String file:files){
   byte[] bytes=Files.readAllBytes(Paths.get(file));int[] a=new int[bytes.length/3];
   for(int i=0;i<a.length;i++)a[i]=0xff000000|((bytes[3*i]&255)<<16)|((bytes[3*i+1]&255)<<8)|(bytes[3*i+2]&255);
   int[] out=a.clone();new Enhance(a).apply(out,out.length);
   if(Arrays.equals(a,out))throw new AssertionError();
   System.out.println(file+" OK");
  }
 }
}
