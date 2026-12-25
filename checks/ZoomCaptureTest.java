package in.manan.framepilot;
import java.util.*;
class ZoomCaptureTest {
 public static void main(String[] args){
  Random r=new Random(8);int[] a=new int[84*112];
  for(int i=0;i<36;i++){
   float choice=new float[]{1,1.5f,2,3,4,6,8}[i%7];
   AutoShot f=new AutoShot();f.start(0,choice);
   if(i>0)for(int j=0;j<a.length;j++)a[j]=r.nextInt();
   float[] box=Scout.find(a,f.minimum);
   float last=1;boolean fired=false;
   for(int t=0;t<3200;t+=50){
    int phase=f.tick(t,box);
    float current=f.animatedZoom();
    if(current<last||current>8)throw new AssertionError();
    last=current;
    if(phase==AutoShot.SHOOT){fired=true;break;}
   }
   if(!fired||last<Math.max(1.4f,choice)||Math.abs(last-box[2])>.001)throw new AssertionError();
   for(int j=0;j<2;j++){
    float center=j==0?f.x:f.y;
    int size=j==0?3000:4000;
    double cropStart=center*size-Math.round(size/last)*.5;
    if(Math.abs(cropStart-(box[j]-.5/box[2])*size)>1)throw new AssertionError();
   }
  }
  System.out.println("36 zoom animations, crop bounds and shutter transitions passed");
 }
}
