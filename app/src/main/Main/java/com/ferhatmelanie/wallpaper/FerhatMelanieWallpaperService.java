package com.ferhatmelanie.wallpaper;

import android.graphics.*;
import android.os.Handler;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import java.util.*;

public class FerhatMelanieWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new MyEngine(); }
    class MyEngine extends Engine {
        int width=1080, height=1920;
        // Fotoğrafları drawable'a foto1.jpg ... foto8.jpg olarak koy
        int[] fotos = {R.drawable.foto1, R.drawable.foto2, R.drawable.foto3, R.drawable.foto4, R.drawable.foto5, R.drawable.foto6, R.drawable.foto7, R.drawable.foto8};
        ArrayList<Bitmap> bitmaps = new ArrayList<>();
        int cur = -1; long startTime = 0;
        Handler h = new Handler(); Runnable tick;
        Random random = new Random();
        ArrayList<Petal> petals = new ArrayList<>();
        float xOffset = 0.5f;

        @Override public void onCreate(SurfaceHolder sh) {
            super.onCreate(sh);
            setTouchEventsEnabled(true);
            for(int id: fotos){
                try{
                    Bitmap b = BitmapFactory.decodeResource(getResources(), id);
                    if(b!=null) bitmaps.add(b);
                }catch(Exception e){}
            }
            if(bitmaps.isEmpty()){
                Bitmap b = Bitmap.createBitmap(1080,1920,Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b); c.drawColor(Color.parseColor("#FDF8F0"));
                bitmaps.add(b);
            }
            startTime = System.currentTimeMillis();
            tick = new Runnable(){ public void run(){ draw(); h.postDelayed(this, 50); } };
        }
        @Override public void onVisibilityChanged(boolean v){ if(v){ h.post(tick); } else { h.removeCallbacks(tick); } }
        @Override public void onSurfaceChanged(SurfaceHolder h, int f, int w, int ht){ super.onSurfaceChanged(h,f,w,ht); width=w; height=ht; }
        @Override public void onOffsetsChanged(float xOff,float yOff,float xStep,float yStep,int xPix,int yPix){ super.onOffsetsChanged(xOff,yOff,xStep,yStep,xPix,yPix); xOffset=xOff; }
        @Override public void onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){
                for(int i=0;i<12;i++){ Petal p=new Petal(); p.x=e.getX()+(random.nextFloat()-0.5f)*220; p.y=e.getY()+(random.nextFloat()-0.5f)*220; p.size=4+random.nextFloat()*10; p.speed=0.6f+random.nextFloat()*1.2f; p.sway=random.nextFloat()*2; p.phase=random.nextFloat()*6.28f; p.rot=random.nextFloat()*360; p.rotSpeed=(random.nextFloat()-0.5f)*6; p.alpha=255; petals.add(p); }
            }
            super.onTouchEvent(e);
        }
        void draw(){
            SurfaceHolder holder=getSurfaceHolder(); Canvas canvas=null;
            try{ canvas=holder.lockCanvas(); if(canvas==null) return;
                long now = System.currentTimeMillis();
                long cycle = 8000; // her foto 8 sn
                int idx = (int)((now-startTime)/cycle % bitmaps.size());
                long inCycle = (now-startTime)%cycle;
                // bulanıktan netliğe: 0-3sn netleşme, 3-5sn net, 5-8sn bulanıklaşıp yok olma
                float alpha; float scale;
                if(inCycle<3000){ float t=inCycle/3000f; alpha=t; scale=1.12f-0.12f*t; }
                else if(inCycle<5000){ alpha=1f; scale=1f; }
                else { float t=(inCycle-5000)/3000f; alpha=1f-t; scale=1f-0.02f*t; }
                canvas.drawColor(Color.BLACK);
                Bitmap bmp = bitmaps.get(idx);
                // center crop
                float bw=bmp.getWidth(), bh=bmp.getHeight();
                float s = Math.max((float)width/bw, (float)height/bh) * scale;
                float dw=bw*s, dh=bh*s;
                RectF dst = new RectF((width-dw)/2, (height-dh)/2, (width+dw)/2, (height+dh)/2);
                Paint paint = new Paint(); paint.setAlpha((int)(alpha*255)); paint.setFilterBitmap(true);
                canvas.drawBitmap(bmp, null, dst, paint);
                // koyu perde altta yazı okunsun diye
                Paint shade = new Paint(); shade.setShader(new LinearGradient(0,height*0.55f,0,height,new int[]{Color.TRANSPARENT, Color.argb(180,0,0,0)},null,Shader.TileMode.CLAMP));
                canvas.drawRect(0,height*0.55f,width,height,shade);
                // altın toz yapraklar
                if(petals.isEmpty()){ for(int i=0;i<28;i++){ Petal p=new Petal(); p.x=random.nextFloat()*width; p.y=random.nextFloat()*height; p.size=3+random.nextFloat()*9; p.speed=0.35f+random.nextFloat()*0.9f; p.sway=0.5f+random.nextFloat()*1.5f; p.phase=random.nextFloat()*6.28f; p.rot=random.nextFloat()*360; p.rotSpeed=(random.nextFloat()-0.5f)*3; p.alpha=70+random.nextInt(90); petals.add(p); } }
                for(Petal p: petals){ p.y+=p.speed; p.phase+=0.03f; p.x+= (float)Math.sin(p.phase)*p.sway*0.5f; if(p.y>height+20){p.y=-20; p.x=random.nextFloat()*width;} Paint pp=new Paint(); pp.setColor(Color.argb(p.alpha,201,168,106)); pp.setAntiAlias(true); canvas.save(); canvas.translate(p.x,p.y); canvas.rotate(p.rot); p.rot+=p.rotSpeed; canvas.drawOval(new RectF(-p.size/2,-p.size/4,p.size/2,p.size/4),pp); canvas.restore(); }
                // yazılar - altta, ikonların üstünde kalmayacak şekilde biraz yukarıda
                Paint tp=new Paint(); tp.setColor(Color.WHITE); tp.setTextAlign(Paint.Align.CENTER); tp.setAntiAlias(true); tp.setShadowLayer(8,0,4,Color.argb(180,0,0,0));
                tp.setTextSize(width*0.075f); tp.setTypeface(Typeface.create("serif",Typeface.BOLD));
                canvas.drawText("Ferhat \u2764 Melanie", width/2, height-310, tp);
                tp.setTextSize(width*0.035f); tp.setColor(Color.parseColor("#E8D9B8"));
                canvas.drawText("15 MAYIS 2027  •  15 MAI 2027", width/2, height-260, tp);
                // geri sayım
                long target = 1838452800000L; // 2027-05-15 14:00 Paris
                long diff = Math.max(0, target-now);
                long d=diff/86400000, hh=diff%86400000/3600000, mm=diff%3600000/60000, ss=diff%60000/1000;
                tp.setTextSize(width*0.042f); tp.setColor(Color.WHITE);
                canvas.drawText(d+" gün  •  "+String.format("%02d:%02d:%02d",hh,mm,ss), width/2, height-215, tp);
                // noktalar
                for(int i=0;i<bitmaps.size();i++){ Paint dp=new Paint(); dp.setColor(i==idx?Color.parseColor("#C9A86A"):Color.argb(120,255,255,255)); float cx=width/2 - (bitmaps.size()*18)/2 + i*18 + 9; canvas.drawCircle(cx, height-180, i==idx?9:6, dp); }
            } catch(Exception e){} finally { if(canvas!=null) try{ holder.unlockCanvasAndPost(canvas);}catch(Exception e){} }
        }
        class Petal{ float x,y,size,speed,sway,phase,rot,rotSpeed; int alpha; }
    }
}
