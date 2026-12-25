package in.manan.framepilot;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.camera2.*;
import android.hardware.camera2.params.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import static in.manan.framepilot.Scout.clamp;

public class Main extends Activity implements TextureView.SurfaceTextureListener {
 volatile int generation;
 File ready;
 int preparedLook,preparedBorder,percent;
 boolean preparing;
 FrameLayout viewport; TextureView live; Panel ui; CameraDevice camera; CameraCaptureSession session;
 Surface output; ImageReader reader; Handler h=new Handler(Looper.getMainLooper());
 int rotation,epoch,shot,mode,look,border;
 boolean active,opening,asked,grid=true,busy,saving,light,hasFlash;
 String note="Starting camera…"; Bitmap photo,thumb,mini,enhanced,miniAuto;Uri last;
 float zoom=1,cx=.5f,cy=.5f,tx,ty;
 final AutoShot flow=new AutoShot(); int cycle; final int gold=0xffffd524,white=0xfffafafa,green=0xff60e694;
 String[] looks={"Original","Warm","Film","Cool","Mono","Auto"},frames={"None","White","Paper","Black"};
 float[] steps={1,1.5f,2,3,4,6,8};
 protected void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  getWindow().setNavigationBarColor(Color.BLACK);
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
  live=new TextureView(this);live.setSurfaceTextureListener(this);
  viewport=new FrameLayout(this);viewport.setClipChildren(true);viewport.addView(live);root.addView(viewport,new FrameLayout.LayoutParams(1,1));
  ui=new Panel();root.addView(ui);setContentView(root);
  root.setOnApplyWindowInsetsListener((v,in)->{
   root.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;});
  String s=getPreferences(0).getString("latest",null);if(s!=null){last=Uri.parse(s);loadThumb();}
 }
 void loadThumb(){Uri u=last;new Thread(()->{try{Bitmap b=getContentResolver().loadThumbnail(u,new Size(130,130),null);h.post(()->{thumb=b;ui.invalidate();});}catch(Exception ignored){}}).start();}
 protected void onResume(){super.onResume();active=true;open();}
 protected void onPause(){active=false;close();super.onPause();}
 public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
 public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
 public void onSurfaceTextureUpdated(SurfaceTexture s){}
 public boolean onSurfaceTextureDestroyed(SurfaceTexture s){close();return true;}
 public void onRequestPermissionsResult(int id,String[] p,int[] r){
  super.onRequestPermissionsResult(id,p,r);open();
 }
 void msg(String s){note=s;ui.invalidate();}
 void close(){
  epoch++;opening=false;busy=false;mode=0;shot++;
  if(session!=null)session.close();session=null;
  if(camera!=null)camera.close();camera=null;
  if(reader!=null)reader.close();reader=null;
  if(output!=null)output.release();output=null;
 }
 Size pick(Size[] sizes,int target){
  Size result=null;double best=Double.MAX_VALUE;
  for(Size s:sizes){
   int w=s.getWidth(),h=s.getHeight();
   double cost=10*Math.abs(w/(double)h-4./3)+Math.abs(Math.log((double)w/target))+(w>target*1.25?3:0);
   if(cost<best){best=cost;result=s;}
  }return result;
 }
 void open(){
  if(!active||opening||camera!=null||!live.isAvailable()||photo!=null)return;
  if(checkSelfPermission("android.permission.CAMERA")!=PackageManager.PERMISSION_GRANTED){
   msg("Tap shutter to allow camera access");
   if(!asked){asked=true;requestPermissions(new String[]{"android.permission.CAMERA"},1);}return;
  }
  opening=true;final int token=++epoch;
  try{
   CameraManager cm=getSystemService(CameraManager.class);
   for(String id:cm.getCameraIdList()){
    CameraCharacteristics cc=cm.getCameraCharacteristics(id);
    if(!Integer.valueOf(1).equals(cc.get(CameraCharacteristics.LENS_FACING)))continue;
    StreamConfigurationMap map=cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
    if(map==null||map.getOutputSizes(ImageFormat.JPEG)==null)continue;
    rotation=cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
    hasFlash=Boolean.TRUE.equals(cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
    Size size=pick(map.getOutputSizes(SurfaceTexture.class),1440);
    Size jpg=pick(map.getOutputSizes(ImageFormat.JPEG),4000);
    SurfaceTexture st=live.getSurfaceTexture();st.setDefaultBufferSize(size.getWidth(),size.getHeight());
    output=new Surface(st);
    reader=ImageReader.newInstance(jpg.getWidth(),jpg.getHeight(),ImageFormat.JPEG,2);
    reader.setOnImageAvailableListener(r->{
     if(epoch!=token)return;
     try(Image im=r.acquireLatestImage()){
      if(im==null||!busy)return;
      ByteBuffer buf=im.getPlanes()[0].getBuffer();byte[] bytes=new byte[buf.remaining()];buf.get(bytes);
      process(bytes,zoom,cx,cy,rotation,shot);
     }catch(Exception e){fail();}
    },h);
    cm.openCamera(id,new CameraDevice.StateCallback(){
     public void onDisconnected(CameraDevice c){onError(c,0);}
     public void onError(CameraDevice c,int code){c.close();if(token==epoch)error();}
     public void onOpened(CameraDevice c){
      if(token!=epoch){c.close();return;}camera=c;opening=false;
      try{
       c.createCaptureSession(Arrays.asList(output,reader.getSurface()),new CameraCaptureSession.StateCallback(){
        public void onConfigureFailed(CameraCaptureSession s){if(token==epoch)error();}
        public void onConfigured(CameraCaptureSession s){
         if(token!=epoch){s.close();return;}session=s;reset();preview();
        }
       },h);
      }catch(Exception e){error();}
     }
    },h);return;
   }
   error();
  }catch(Exception e){error();}
 }
 void error(){close();msg("Camera unavailable  ·  Tap shutter to retry");}
 CaptureRequest.Builder request(int type,Surface target)throws Exception{
  CaptureRequest.Builder b=camera.createCaptureRequest(type);b.addTarget(target);
  b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
  if(hasFlash)b.set(CaptureRequest.FLASH_MODE,light?2:0);
  return b;
 }
 void preview(){
  if(session==null)return;
  try{session.setRepeatingRequest(request(1,output).build(),null,h);}catch(Exception e){error();}
 }
 void reset(){cycle++;mode=0;transform(1,.5f,.5f);msg("Tap ✦ to find your shot");}
 void transform(float z,float x,float y){
  zoom=z;float a=.5f/z;cx=clamp(x,a,1-a);cy=clamp(y,a,1-a);
  live.setPivotX(0);live.setPivotY(0);live.setScaleX(z);live.setScaleY(z);
  live.setTranslationX((.5f-z*cx)*live.getWidth());
  live.setTranslationY((.5f-z*cy)*live.getHeight());ui.invalidate();
 }
 void auto(){
  if(mode!=0){reset();return;}if(session==null||busy)return;
  float chosen=zoom;reset();mode=1;flow.start(SystemClock.uptimeMillis(),chosen);
  msg("Finding your shot…");int key=cycle;
  h.postDelayed(()->advance(key),150);
 }
 void advance(int key){
  if(cycle!=key||mode==0||session==null||busy||!active)return;
  float[] target=null;
  if(mode==AutoShot.SEARCH){
   Bitmap tiny=live.getBitmap(84,112);
   if(tiny!=null){
    int[] a=new int[84*112];tiny.getPixels(a,0,84,0,0,84,112);tiny.recycle();
    target=Scout.find(a,flow.minimum);
   }
  }
  mode=flow.tick(SystemClock.uptimeMillis(),target);tx=flow.x;ty=flow.y;
  if(mode==AutoShot.SEARCH){
   ui.invalidate();h.postDelayed(()->advance(key),135);return;
  }
  float f=flow.progress;
  transform(flow.animatedZoom(),.5f+(tx-.5f)*f,.5f+(ty-.5f)*f);
  if(mode==AutoShot.SHOOT){capture();return;}
  msg(mode==AutoShot.HOLD?"Hold still · Taking photo…":"Zooming in…");
  h.postDelayed(()->advance(key),mode==AutoShot.HOLD?425:16);
 }
 void capture(){
  if(busy)return;
  if(session==null){asked=false;open();return;}
  mode=0;busy=true;int id=++shot;msg("Capturing…");
  try{
   CaptureRequest.Builder b=request(2,reader.getSurface());
   b.set(CaptureRequest.JPEG_ORIENTATION,0);b.set(CaptureRequest.JPEG_QUALITY,(byte)96);
   session.capture(b.build(),new CameraCaptureSession.CaptureCallback(){
    public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure f){if(id==shot)fail();}
   },h);
   h.postDelayed(()->{if(id==shot&&busy)fail();},9000);
  }catch(Exception e){fail();}
 }
 void fail(){busy=false;shot++;reset();msg("Couldn’t capture  ·  Try again");preview();}
 void process(byte[] data,float z,float x,float y,int angle,int id){
  new Thread(()->{try{
   BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(data,0,data.length,opts);opts.inJustDecodeBounds=false;
   opts.inSampleSize=1;while((long)opts.outWidth*opts.outHeight/(opts.inSampleSize*opts.inSampleSize)>16000000)opts.inSampleSize*=2;
   Bitmap raw=BitmapFactory.decodeByteArray(data,0,data.length,opts);
   int w=raw.getWidth(),hh=raw.getHeight();
   int ow=Math.round(Math.min(hh,w*.75f)/z),oh=Math.round(ow*4f/3);
   Bitmap result=Bitmap.createBitmap(ow,oh,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(result);c.translate(ow*.5f-(x-.5f)*hh,oh*.5f-(y-.5f)*w);
   c.rotate(angle);c.drawBitmap(raw,-w*.5f,-hh*.5f,new Paint(3));raw.recycle();
   Bitmap m=Bitmap.createScaledBitmap(result,120,160,true);
   h.post(()->{if(id==shot)msg("Adjusting light and color…");});
   Bitmap edited=enhance(result,m);
   Bitmap small=edited==null?null:Bitmap.createScaledBitmap(edited,120,160,true);
   h.post(()->{
    if(id!=shot)return;
    close();photo=result;mini=m;enhanced=edited;miniAuto=small;
    look=edited==null?0:5;border=0;prepare8K();ui.invalidate();
    if(edited==null)toast("Low memory · Original available");
   });
  }catch(Exception|OutOfMemoryError e){h.post(()->{if(id==shot)fail();});}}).start();
 }
 Bitmap enhance(Bitmap src,Bitmap sample){
  try{
   int sw=sample.getWidth(),sh=sample.getHeight();
   int[] data=new int[sw*sh];sample.getPixels(data,0,sw,0,0,sw,sh);
   Enhance edit=new Enhance(data);
   int w=src.getWidth(),height=src.getHeight();int[] block=new int[w*48],srcBlock=new int[w*50];
   Bitmap out=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
   for(int row=0;row<height;row+=48){
    int rows=Math.min(48,height-row);
    int first=Math.max(0,row-1),count=Math.min(height,row+rows+1)-first;
    src.getPixels(srcBlock,0,w,0,first,w,count);
    edit.tile(srcBlock,block,w,rows,row-first,count);
    out.setPixels(block,0,w,0,row,w,rows);
   }
   return out;
  }catch(OutOfMemoryError e){return null;}
 }
 Bitmap selected(){return look==5?enhanced:photo;}
 int countLooks(){return enhanced==null?5:6;}
 int lookAt(int index){return enhanced==null?index:(index+5)%6;}
 Paint style(int i){
  Paint p=new Paint(3);ColorMatrix m=new ColorMatrix();
  if(i==1)m.setScale(1.12f,1.02f,.86f,1);
  if(i==2)m.set(new float[]{.93f,0,0,0,14,0,.91f,0,0,10,0,0,.84f,0,16,0,0,0,1,0});
  if(i==3)m.setScale(.87f,1.02f,1.13f,1);
  if(i==4)m.setSaturation(0);
  if(i>0&&i<5)p.setColorFilter(new ColorMatrixColorFilter(m));return p;
 }
 void drawPhoto(Canvas c,Bitmap b,RectF area,int filter,int frame){
  RectF r=new RectF(area);float margin=frame==0?0:r.width()*(frame==2?.035f:.018f);
  Paint p=new Paint(3);p.setColor(frame==3?Color.BLACK:white);c.drawRect(r,p);r.inset(margin,margin);
  if(frame==2)r.bottom-=margin*2;
  if(frame!=0){
   float scale=Math.min(r.width()/b.getWidth(),r.height()/b.getHeight());
   r.inset((r.width()-b.getWidth()*scale)/2,(r.height()-b.getHeight()*scale)/2);
  }
  c.drawBitmap(b,null,r,style(filter));
 }
 void clearExport(){
  generation++;preparing=false;
  if(ready!=null){ready.delete();ready=null;}
 }
 protected void onDestroy(){clearExport();super.onDestroy();}
 void back(){clearExport();photo=null;mini=null;enhanced=null;miniAuto=null;reset();msg("Starting camera…");open();}
 public void onBackPressed(){if(saving||busy)return;if(photo!=null)back();else if(mode!=0)reset();else super.onBackPressed();}
 void prepare8K(){
  clearExport();int token=generation;
  preparing=true;percent=0;
  final Bitmap source=selected();final int filter=look,frame=border;
  preparedLook=filter;preparedBorder=frame;
  new Thread(()->{
   File tmp=null;
   try{
    tmp=File.createTempFile("fp8_",".jpg",getCacheDir());
    RectF area=new RectF(0,0,EightK.W,EightK.H);
    EightK.Painter paint=c->drawPhoto(c,source,area,filter,frame);
    try(OutputStream os=new BufferedOutputStream(new FileOutputStream(tmp))){
     EightK.encode(os,paint,n->{
      if(token!=generation)return false;
      h.post(()->{if(token==generation){percent=n;ui.invalidate();}});
      return true;
     });
    }
    BitmapFactory.Options check=new BitmapFactory.Options();check.inJustDecodeBounds=true;
    BitmapFactory.decodeFile(tmp.getPath(),check);
    if(check.outWidth!=EightK.W||check.outHeight!=EightK.H)throw new IOException("Invalid dimensions");
    File completed=tmp;
    h.post(()->{
     if(token!=generation){completed.delete();return;}
     ready=completed;preparing=false;ui.invalidate();
     if(saving)publish();
    });
   }catch(Exception|OutOfMemoryError error){
    if(tmp!=null)tmp.delete();
    h.post(()->{if(token==generation){
     preparing=false;saving=false;ui.invalidate();
     toast("8K unavailable. Save will use the original resolution.");
    }});
   }
  }).start();
 }
 void save(){
  saving=true;ui.invalidate();
  if(preparedLook!=look||preparedBorder!=border){prepare8K();return;}
  if(!preparing)publish();
 }
 void publish(){
  final File file=ready;final Bitmap source=selected();final int filter=look,frame=border;
  new Thread(()->{
   ContentResolver cr=getContentResolver();Uri u=null;
   try{
    ContentValues v=new ContentValues();v.put("_display_name","FramePilot_"+(file==null?"":"8K_")+System.currentTimeMillis()+".jpg");
    v.put("mime_type","image/jpeg");v.put("relative_path","Pictures/FramePilot");v.put("is_pending",1);
    u=cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
    if(u==null)throw new IOException();
    try(OutputStream os=cr.openOutputStream(u)){
     if(os==null)throw new IOException();
     if(file!=null){
      try(InputStream in=new FileInputStream(file)){
       byte[] buf=new byte[65536];int n;
       while((n=in.read(buf))!=-1)os.write(buf,0,n);
      }
     }else{
      Bitmap b=source;
      if(frame!=0||(filter!=0&&filter!=5)){
       b=Bitmap.createBitmap(source.getWidth(),source.getHeight(),Bitmap.Config.ARGB_8888);
       drawPhoto(new Canvas(b),source,new RectF(0,0,b.getWidth(),b.getHeight()),filter,frame);
      }
      if(!b.compress(Bitmap.CompressFormat.JPEG,96,os))throw new IOException();
     }
    }
    v.clear();v.put("is_pending",0);if(cr.update(u,v,null,null)!=1)throw new IOException();
    Uri saved=u;h.post(()->{last=saved;getPreferences(0).edit().putString("latest",saved.toString()).apply();
     loadThumb();saving=false;back();toast(file!=null?"8K saved · 5760 × 7680":"Saved at original resolution");});
   }catch(Exception|OutOfMemoryError e){
    if(u!=null)try{cr.delete(u,null,null);}catch(Exception ignored){}
    h.post(()->{saving=false;if(file!=null&&!file.exists())prepare8K();ui.invalidate();toast("Save failed. Check free space and retry.");});
   }
  }).start();
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 class Panel extends View{
  Paint p=new Paint(3);float w,height,top,bottom,left,wide,unit,bar;
  Panel(){super(Main.this);setClickable(true);}
  protected void onSizeChanged(int ww,int hh,int oldw,int oldh){
   w=ww;height=hh;unit=Math.min(w/390f,height/770f);wide=Math.min(w,(height-216*unit)*.75f);
   left=(w-wide)/2;top=48*unit;bottom=top+wide*4/3;bar=bottom+(height-bottom)*.69f;
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.round(wide),Math.round(bottom-top));
   lp.leftMargin=Math.round(left);lp.topMargin=Math.round(top);viewport.post(()->viewport.setLayoutParams(lp));
  }
  void ink(int color,float width){
   p.setColor(color);p.setStyle(width>0?Paint.Style.STROKE:Paint.Style.FILL);p.setStrokeWidth(width*unit);
   p.setStrokeCap(Paint.Cap.ROUND);
  }
  void label(Canvas c,String s,float x,float y,float size,int color){
   ink(color,0);p.setTextSize(size*unit);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",0));
   c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);
  }
  void pill(Canvas c,float x,float y,float width,float hh,int color){
   ink(color,0);c.drawRoundRect(x-width*unit/2,y-hh*unit/2,x+width*unit/2,y+hh*unit/2,25*unit,25*unit,p);
  }
  void star(Canvas c,float x,float y,float r){
   ink(gold,0);Path q=new Path();q.moveTo(x,y-r);q.quadTo(x,y,x+r,y);q.quadTo(x,y,x,y+r);q.quadTo(x,y,x-r,y);q.quadTo(x,y,x,y-r);c.drawPath(q,p);
  }
  protected void onDraw(Canvas c){
   float u=unit;
   if(photo!=null){review(c);return;}
   if(grid){
    ink(0x42ffffff,.8f);
    for(int i=1;i<3;i++){float x=left+wide*i/3,y=top+(bottom-top)*i/3;
     c.drawLine(x,top,x,bottom,p);c.drawLine(left,y,left+wide,y,p);}
   }
   for(int i=0;i<4;i++){ink(grid?gold:white,0);float a=23*u+i%2*10*u,b=16*u+i/2*10*u;c.drawRoundRect(a,b,a+8*u,b+8*u,u,u,p);}
   label(c,"3 : 4",w/2,24*u,13,white);
   label(c,hasFlash?(light?"Light on":"Light off"):"",w-47*u,24*u,13,light?gold:white);
   if(mode>0){
    float x=left+wide*(.5f+(tx-cx)*zoom),y=top+(bottom-top)*(.5f+(ty-cy)*zoom);
    if(mode==1&&flow.found()){
     ink(gold,2);float r=wide*.5f/flow.z;c.drawRoundRect(x-r,y-r*4/3,x+r,y+r*4/3,12*u,12*u,p);
    }else if(mode>1){
     ink(mode==3?green:gold,1.6f);c.drawLine(x-52*u,y,x+52*u,y,p);
     pill(c,w/2,top+30*u,mode==3?78:124,29,0xb0000000);
     label(c,mode==3?"Ready":"Framing…",w/2,top+30*u,13,mode==3?green:gold);
    }
   }
   float row=bottom-34*u;
   if(mode!=0||busy){
    pill(c,w/2,row,86,40,0xc0080808);
    label(c,String.format(Locale.US,"%.1f×",zoom),w/2,row,16,gold);
   }else{
    pill(c,w/2,row,322,44,0x9909090a);
    for(int i=0;i<steps.length;i++){
     float x=w/2+(i-3)*45*u;boolean sel=Math.abs(steps[i]-zoom)<.01;
     if(sel)pill(c,x,row,41,36,0xff40360b);
     label(c,new String[]{"1×","1.5×","2×","3×","4×","6×","8×"}[i],x,row,13,sel?gold:white);
    }
   }
   label(c,note,w/2,bottom+24*u,13,mode==3?green:mode>0?gold:0xffbcbcc2);
   ink(white,3);c.drawCircle(w/2,bar,35*u,p);ink(busy?gold:white,0);c.drawCircle(w/2,bar,30*u,p);
   float x=w*.19f;RectF rect=new RectF(x-22*u,bar-22*u,x+22*u,bar+22*u);
   if(thumb!=null)c.drawBitmap(thumb,null,rect,p);
   else{ink(0xff555559,2);c.drawRoundRect(rect,8*u,8*u,p);c.drawCircle(x+7*u,bar-7*u,3*u,p);
    c.drawLine(x-15*u,bar+10*u,x-5*u,bar,p);c.drawLine(x-5*u,bar,x+8*u,bar+12*u,p);}
   x=.81f*w;pill(c,x,bar,52,52,mode==0?0xff29230e:0xff27272b);
   if(mode==0){star(c,x-3*u,bar+2*u,14*u);star(c,x+10*u,bar-9*u,6*u);}
   else label(c,"×",x,bar,28,white);
  }
  void review(Canvas c){
   float u=unit;c.drawColor(Color.BLACK);
   float y=height-218*u;float width=Math.min(w-26*u,(y-22*u)/(border==2?1.4f:1.33333f));
   float ph=width*4/3;
   drawPhoto(c,selected(),new RectF((w-width)/2,(y-ph)/2,(w+width)/2,(y+ph)/2),look,border);
   for(int slot=0;slot<countLooks();slot++){
    int i=lookAt(slot);float x=w*(slot+.5f)/countLooks();RectF r=new RectF(x-25*u,y+5*u,x+25*u,y+62*u);
    c.drawBitmap(i==5?miniAuto:mini,null,r,style(i));if(i==look){ink(gold,2);c.drawRoundRect(r,3*u,3*u,p);}
    label(c,looks[i],x,y+77*u,12,i==look?gold:white);
   }
   for(int i=0;i<4;i++){
    float x=w*(i+.5f)/4;pill(c,x,y+116*u,74,33,i==border?0xff322a0c:0xff18181c);
    label(c,frames[i],x,y+116*u,13,i==border?gold:white);
   }
   label(c,"Retake",w*.2f,height-42*u,16,white);
   pill(c,w*.77f,height-42*u,122,46,gold);boolean matches=preparedLook==look&&preparedBorder==border;
   String status=matches&&preparing?"8K  "+percent+"%":saving?"Saving…":matches&&ready==null?"Save native":"Save 8K";
   label(c,status,w*.77f,height-42*u,15,Color.BLACK);
   if(matches&&preparing)label(c,saving?"Saving after upscale":"Tap to save when ready",w*.77f,height-10*u,10,white);
  }
  public boolean onTouchEvent(MotionEvent e){
   if(e.getX()<0||e.getX()>=w||e.getAction()!=MotionEvent.ACTION_UP||busy||saving)return true;
   float x=e.getX(),y=e.getY(),u=unit;
   if(photo!=null){
    float a=(y-height)/u;
    if(a>=-218&&a< -126)look=lookAt(Math.min(countLooks()-1,(int)(x*countLooks()/w)));
    else if(a>=-126&&a< -74)border=Math.min(3,(int)(x*4/w));
    else if(a>=-74){if(x>w*.54f)save();else if(x<w*.41f)back();}
    invalidate();return true;
   }
   if(y<top){if(x<.3*w)grid=!grid;else if(x>.67*w&&hasFlash){light=!light;preview();}}
   else if(Math.abs(y-bar)<47*u){
    if(x>.67*w)auto();
    else if(x>.33*w)capture();
    else if(last!=null)try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(last,"image/jpeg").addFlags(1));}catch(Exception err){toast("Open Pictures/FramePilot in your gallery");}
    else toast("Your latest saved photo will appear here");
   }else if(mode==0&&Math.abs(y-bottom+34*u)<25*u&&Math.abs(x-w/2)<158*u){
    reset();transform(steps[Math.max(0,Math.min(6,Math.round((x-w/2)/(45*u))+3))],.5f,.5f);
   }
   invalidate();return true;
  }
 }
}
