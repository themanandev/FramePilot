package in.manan.framepilot;
class AutoTest {
 public static void main(String[] args){
  for(int i=0;i<5;i++){
   AutoShot f=new AutoShot();f.start(0,i==3?8:1);
   int stage=1;long t=0;float previous=0;
   while(stage!=4 && t<3200){
    t+=stage==1?135:stage==2?16:425;
    float[] a=new float[]{i==1&&t%270==0?.92f:.2f,.6f,i==4?15:i==1?2:1};
    stage=f.tick(t,i==2?null:a);
    if(f.progress<previous||f.z>8||f.z<1.4f)throw new AssertionError();
    previous=f.progress;
   }
   if(stage!=4||f.progress!=1||(i>=3&&f.z!=8))throw new AssertionError();
   System.out.println(i+" zoom "+f.z+" shutter in "+t+"ms");
  }
 }
}
