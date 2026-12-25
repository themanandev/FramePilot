package in.manan.framepilot;

final class Scout {
 static final int W=84,H=112,S=W+1;
 static final float GROUP=1.4f, NORMAL=1.65f;
 static final float[] Z={GROUP,NORMAL,1.85f,2f,2.4f,2.8f,3f,3.4f,4f,5f,6f,7f,8f};
 static float clamp(float v,float l,float h){return Math.max(l,Math.min(v,h));}
 static int sum(int[] t,int x,int y,int w,int h){
  int i=y*S+x,j=i+h*S;return t[j+w]-t[j]-t[i+w]+t[i];
 }
 static int diff(int a,int b){
  int r=(a>>16&255)-(b>>16&255),g=(a>>8&255)-(b>>8&255),v=(a&255)-(b&255);
  return Math.min(64,Math.abs(r+2*g+v)/4+(Math.abs(r-g)+Math.abs(g-v))/5);
 }
 // Work on regional averages so a checkerboard cannot earn a vote per line.
 static int[] blur(int[] pixels,int radius){
  int[] out=new int[W*H],t=new int[S*(H+1)];
  for(int k=0;k<24;k+=8){
   for(int y=0;y<H;y++){
    int line=0;
    for(int x=0;x<W;x++){
     line+=pixels[y*W+x]>>k&255;
     t[(y+1)*S+x+1]=t[y*S+x+1]+line;
    }
   }
   int side=radius*2+1,n=side*side;
   for(int y=0;y<H;y++)for(int x=0;x<W;x++){
    int a=Math.max(0,Math.min(W-side,x-radius)),b=Math.max(0,Math.min(H-side,y-radius));
    out[y*W+x]|=((sum(t,a,b,side,side)+n/2)/n)<<k;
   }
  }
  return out;
 }
 static int region(int[] image,int i,int r){
  int c=image[i],u=diff(c,image[i-W*r]),d=diff(c,image[i+W*r]);
  int l=diff(c,image[i-r]),v=diff(c,image[i+r]);
  // A subject separated from its surroundings in multiple directions.
  return Math.min(45,Math.min(u,d)+Math.min(l,v)+Math.min(Math.max(u,d),Math.max(l,v))/2);
 }
 // Preserve two distinct subjects of comparable visual weight, separated by space.
 static boolean pair(int[] m,int[] noise,int total,boolean horizontal){
  int dim=horizontal?W:H,gap=dim/8;
  for(int k=dim/3;k<dim*2/3;k+=2){
   int w=horizontal?k:W,h=horizontal?H:k;
   int x=horizontal?k+gap:0,y=horizontal?0:k+gap;
   int first=sum(m,0,0,w,h),second=sum(m,x,y,W-x,H-y);
   if(Math.min(first,second)<total*.34||first+second<total*.96)continue;
   if(sum(noise,0,0,w,h)>first*.55||sum(noise,x,y,W-x,H-y)>second*.55)continue;
   if(sum(m,9,9,W-18,H-18)>total*.94)return true;
  }
  return false;
 }
 static float[] find(int[] pixels){return find(pixels,GROUP);}
 static float[] find(int[] pixels,float minimum){
  int[] fine=blur(pixels,1),coarse=blur(pixels,4);
  int[] mass=new int[S*(H+1)],busy=new int[mass.length],clip=new int[mass.length];
  for(int y=0;y<H;y++){
   int line=0,noise=0,flat=0;
   for(int x=0;x<W;x++){
    int i=y*W+x,p=(y+1)*S+x+1;
    int c=pixels[i],l=(54*(c>>16&255)+183*(c>>8&255)+19*(c&255)+128)>>8;
    if(l<9||l>246)flat++;
    int hi=0;
    if(x>0&&x<W-1&&y>0&&y<H-1){
     hi=diff(c,pixels[i+1])+diff(c,pixels[i+W]);
     noise+=Math.min(32,Math.max(0,hi-18));
    }
    if(x>=3&&x<W-3&&y>=3&&y<H-3){
     int a=region(fine,i,3),b=x>=9&&x<W-9&&y>=9&&y<H-9?region(coarse,i,9):0;
     int shape=Math.max(0,Math.max(a,b)-8);
     int edge=diff(fine[i-1],fine[i+1])+diff(fine[i-W],fine[i+W]);
     line+=Math.min(48,shape+Math.min(8,edge/4)+Math.min(3,hi/18));
    }
    mass[p]=mass[p-S]+line;busy[p]=busy[p-S]+noise;clip[p]=clip[p-S]+flat;
   }
  }
  int total=mass[mass.length-1];
  int cross=0,along=0;
  for(int j=2;j<H-2;j+=2)for(int i=2;i<W-2;i+=2){
   int p=j*W+i;
   cross+=diff(fine[p-2],fine[p+2]);along+=diff(fine[p-W*2],fine[p+W*2]);
  }
  // Score crops only. A pair may need extra room, but never use the whole view.
  boolean together=total>=450&&(pair(mass,busy,total,true)||pair(mass,busy,total,false));
  minimum=clamp(minimum,together?GROUP:NORMAL,8);
  // Keep a skyline wide without magnifying an arbitrary segment of the line.
  if(Math.max(cross,along)>8*Math.min(cross,along)+400)return new float[]{.5f,.5f,minimum};
  float bx=.5f,by=.5f,bz=minimum;
  if(total<450)return new float[]{bx,by,bz};

  double best=-Double.MAX_VALUE;
  for(float scale:Z){
   if(scale<minimum)continue;
   int w=Math.round(W/scale),h=Math.round(H/scale),n=w*h;
   int mx=Math.max(1,w/9),my=Math.max(1,h/9),qx=w/4,qy=h/4;
   double cost=.038*Math.log(scale/minimum);
   for(int y=0;y<=H-h;y++)for(int x=0;x<=W-w;x++){
    int all=sum(mass,x,y,w,h);if(all==0)continue;
    int mid=sum(mass,x+mx,y+my,w-2*mx,h-2*my);
    int core=sum(mass,x+qx,y+qy,w-2*qx,h-2*qy);
    int left=sum(mass,x,y,w/2,h),top=sum(mass,x,y,w,h/2);
    double density=all/(double)n;
    double presence=Math.min(1,density/(total<8500?24:13));
    double separation=Math.min(1,Math.max(0,((double)mid/all-.58)*2.4));
    double placement=Math.min(1,core/(all*.55));
    double balance=1-.5*(Math.abs(2*left-all)+Math.abs(2*top-all))/all;
    double clutter=sum(busy,x,y,w,h)/(32.*n);
    double clipping=sum(clip,x,y,w,h)/(double)n;
    double dx=(x+.5*w)/W-.5,dy=(y+.5*h)/H-.5;
    double framing=.23*separation+.15*placement+.13*balance;
    double score=presence*(.27+framing)+.14*Math.sqrt(all/(double)total)
      -.27*clutter*(1-.82*separation)-.28*clipping-.32*(dx*dx+dy*dy)-cost;
    if(total>=8500&&all>total*.85)score+=.17*(all/(double)total-.85)/.15;
    if(together)score+=.95*all/total+.3*mid/total;
    if(score>best){best=score;bx=(float)(dx+.5);by=(float)(dy+.5);bz=scale;}
   }
  }
  float half=.5f/bz;
  return new float[]{clamp(bx,half,1-half),clamp(by,half,1-half),bz};
 }
}
