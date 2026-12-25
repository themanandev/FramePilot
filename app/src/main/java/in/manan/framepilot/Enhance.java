package in.manan.framepilot;

// Meter once on the preview, then apply the same curve across all full-size tiles.
final class Enhance {
 private final int[] tone=new int[256],gain=new int[256];
 static int y(int c){return (54*(c>>16&255)+183*(c>>8&255)+19*(c&255)+128)>>8;}
 static int byteValue(int x){return Math.min(255,Math.max(0,x));}
 static double limit(double x,double a,double b){return Math.max(a,Math.min(b,x));}
 private static int percentile(int[] h,int n){
  int i=0;while(i<255&&(n-=h[i])>0)i++;return i;
 }
 Enhance(int[] sample){
  int[] h=new int[256];long sum=0,chroma=0;
  for(int c:sample){
   int l=y(c);h[l]++;sum+=l;
   int r=c>>16&255,g=c>>8&255,b=c&255;
   chroma+=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
  }
  int n=sample.length,lo=percentile(h,n/50+1),hi=percentile(h,n*98/100);
  double mid=.7*sum/n+.3*percentile(h,n/2);
  double exposure=Math.pow(2,limit((125-mid)/92.,-.86,1.03));
  double brightness=limit(10+(128-mid)*.09,3,17);
  double contrast=limit(.23+(220-hi+lo)*.0018,.17,.53);
  double saturation=limit(1.34-chroma/(double)n*.0018,1.14,1.32);
  for(int i=0;i<256;i++){
   // Exposure with a soft shoulder, then midtone brightness and an S curve.
   double x=i/255.,light=x*exposure/(1+x*(exposure-1));
   double w=4*light*(1-light);
   double lift=(hi-lo>190?12:5)*(1-2*light);
   double output=light*255+w*(brightness+lift+contrast*(light*255-120-Math.max(0,mid-136)*.42));
   tone[i]=byteValue((int)Math.round(output));
   if(i>0)tone[i]=Math.max(tone[i-1],tone[i]);
   // Vibrance favors muted colors. Back off on already vivid pixels.
   double muted=Math.max(0,1-i/160.);
   gain[i]=(int)Math.round(256*(saturation+.64*muted*muted));
  }
 }
 void apply(int[] pixels,int length){for(int i=0;i<length;i++)pixels[i]=adjust(pixels[i],0);}
 // Read adjacent rows from outside each tile to avoid seams.
 void tile(int[] src,int[] dst,int width,int rows,int offset,int available){
  for(int row=0;row<rows;row++){
   int base=(row+offset)*width;
   int up=Math.max(0,base-width),down=Math.min((available-1)*width,base+width);
   for(int j=0;j<width;j++){
    int c=src[base+j],v=y(c);
    int diff=4*v-y(src[up+j])-y(src[down+j])-y(src[base+Math.max(0,j-1)])-y(src[base+Math.min(width-1,j+1)]);
    int detail=v<24||v>235||Math.abs(diff)<16?0:Math.max(-10,Math.min(10,diff/11));
    dst[row*width+j]=adjust(c,detail);
   }
  }
 }
 private int adjust(int c,int detail){
  int v=y(c),t=byteValue(tone[v]+detail);
  int r=(c>>16&255)-v,g=(c>>8&255)-v,b=(c&255)-v;
  int light=Math.max(r,Math.max(g,b)),dark=-Math.min(r,Math.min(g,b));
  int k=gain[light+dark];
  if(v<32)k=256+(k-256)*v/32;
  // Preserve the original color range before fitting extra chroma into RGB.
  t=Math.max(dark,Math.min(255-light,t));
  if(light*k>(255-t)*256)k=(255-t)*256/light;
  if(dark*k>t*256)k=t*256/dark;
  return (c&0xff000000)|((t+((r*k+128)>>8))<<16)|((t+((g*k+128)>>8))<<8)|(t+((b*k+128)>>8));
 }
}
