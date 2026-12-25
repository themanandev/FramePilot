package in.manan.framepilot;

final class AutoShot {
 static final int SEARCH=1, ZOOM=2, HOLD=3, SHOOT=4;
 private long begin,locked;
 private final float[][] recent=new float[7][3];
 // Lock onto a crop actually observed in the preview. A simple average can
 // land on empty space when two subjects alternate as the top candidate.
 private void choose(){
  int n=Math.min(count,recent.length);float best=-1;
  for(int i=0;i<n;i++){
   float[] a=recent[(count-1-i)%7];float votes=0;
   for(int j=0;j<n;j++){
    float[] b=recent[(count-1-j)%7];
    double distance=Math.hypot(a[0]-b[0],a[1]-b[1])*Math.max(a[2],b[2]);
    if(distance<.32)votes+=(1-.08f*j)*(1-distance);
   }
   if(votes>best){best=votes;x=a[0];y=a[1];z=a[2];}
  }
 }
 private int count,steady,stage;
 float x,y,z,progress,minimum;
 void start(long now,float chosen){
  begin=now;stage=SEARCH;count=steady=0;x=y=.5f;
  minimum=Scout.clamp(chosen,Scout.GROUP,8);z=Math.max(Scout.NORMAL,minimum);progress=0;
 }
 float animatedZoom(){return (float)Math.pow(z,progress);}
 int tick(long now,float[] t){
  if(stage==SEARCH){
   if(t!=null){
    float ax=t[2]<=1?.5f:t[0],ay=t[2]<=1?.5f:t[1];
    float target=Scout.clamp(t[2]<=1?Scout.NORMAL:t[2],minimum,8);
    if(count>0&&Math.hypot(ax-x,ay-y)<.11)steady++;else steady=0;
    float[] slot=recent[count%7];slot[0]=ax;slot[1]=ay;slot[2]=target;
    float a=count==0||steady==0?1:.58f;
    x+=a*(ax-x);y+=a*(ay-y);z+=a*(target-z);count++;
   }
   if((steady>=3&&now-begin>=600)||now-begin>=1350){
    choose();stage=ZOOM;locked=now;
    float edge=.5f/z;
    x=Scout.clamp(x,edge,1-edge);y=Scout.clamp(y,edge,1-edge);
   }
  }else if(stage==ZOOM){
   float u=Scout.clamp((now-locked)/950f,0,1);
   progress=u*u*(3-2*u);
   if(u>=1){stage=HOLD;locked=now;}
  }else if(stage==HOLD&&now-locked>=420)stage=SHOOT;
  return stage;
 }
 boolean found(){return count>0;}
}
