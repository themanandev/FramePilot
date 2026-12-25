package in.manan.framepilot;
import java.util.*;
import java.nio.file.*;
class SceneTest{
 static int[] scene(int light,boolean flip){
  int[] p=new int[84*112];Arrays.fill(p,0x484848);
  for(int y=22;y<85;y++)for(int x=0;x<84;x++){
   int a=flip?83-x:x;
   if(a>48&&a<79)p[y*84+x]=light;
   if(a>=10&&a<34&&y>=42&&y<70)
    p[y*84+x]=((a/4+y/4)%2==0)?0x294230:0x618576;
  }
  return p;
 }
 static void verify(int[] a){
  float[] t=Scout.find(a);int[] inv=a.clone();
  for(int i=0;i<inv.length;i++)inv[i]^=0xffffff;
  if(!Arrays.equals(t,Scout.find(inv)))throw new AssertionError("polarity");
  for(float m:new float[]{1.65f,2,3,4,6,8}){
   float[] result=Scout.find(a,m);
   float edge=.5f/result[2]-.007f;
   if(result[2]<m||result[2]>8||result[0]<edge||result[1]<edge||result[0]>1-edge||result[1]>1-edge)throw new AssertionError();
  }
 }
 public static void main(String[] args)throws Exception{
  for(boolean flip:new boolean[]{false,true})for(int lamp:new int[]{0xffffff,0xffc050,0x101010}){
   int[] a=scene(lamp,flip);float[] t=Scout.find(a);System.out.println(Arrays.toString(t));verify(a);
   if(Math.abs(t[0]-(flip?.74:.26))>.12)throw new AssertionError("distractor");
  }
  int[] p=new int[84*112];Arrays.fill(p,0xffffff);verify(p);
  if(Scout.find(p)[0]!=.5f)throw new AssertionError();
  for(int y=54;y<58;y++)for(int x=40;x<44;x++)p[y*84+x]=0;
  if(Scout.find(p)[2]!=8)throw new AssertionError("compact subject");
  AutoShot flow=new AutoShot();flow.start(0,1);
  for(int i=0;i<11;i++)flow.tick(135*i,new float[]{i%2==0?.25f:.75f,.5f,3});
  if(flow.x>.3f&&flow.x<.7f)throw new AssertionError("empty midpoint");
  for(String file:args){
   byte[] b=Files.readAllBytes(Paths.get(file));
   for(int i=0;i<p.length;i++)p[i]=((b[i*3]&255)<<16)|((b[i*3+1]&255)<<8)|(b[i*3+2]&255);
   verify(p);System.out.println(file+" "+Arrays.toString(Scout.find(p)));
  }
 }
}
