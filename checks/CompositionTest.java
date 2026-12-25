package in.manan.framepilot;
import java.util.*;
class CompositionTest{
 public static void main(String[] args){
  int[] p=new int[84*112];
  for(int k:new int[]{1,2,3,5,8,10})for(boolean flip:new boolean[]{false,true}){
   Random random=new Random(901);
   for(int i=0;i<p.length;i++){
    int x=flip?83-i%84:i%84,y=i/84;
    int pattern=k==10?random.nextInt(0x1000000):((x/k+y/k)%2==0?0xcccccc:0x111111);
    p[i]=x>49?pattern:0x777777;
    if((x-27)*(x-27)+(y-58)*(y-58)<100)p[i]=0x255077;
   }
   float[] t=Scout.find(p);
   if(Math.abs(t[0]-(flip?.67:.33))>.15)throw new AssertionError("background "+Arrays.toString(t));
  }
  for(int i=0;i<p.length;i++)p[i]=i/84<43?0x77bbff:0x228844;
  if(Scout.find(p)[2]!=1.65f)throw new AssertionError("skyline");
  for(int i=0;i<p.length;i++){
   int x=i%84,y=i/84;
   p[i]=((x-21)*(x-21)+(y-56)*(y-56)<64||(x-63)*(x-63)+(y-56)*(y-56)<64)?0x254844:0xbbbbbb;
  }
  float[] pair=Scout.find(p);
  System.out.println("Pair "+Arrays.toString(pair));
  if(pair[0]-.5/pair[2]>.16||pair[0]+.5/pair[2]<.85)throw new AssertionError("pair");
 }
}
