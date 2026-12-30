package io.github.sempercrescit.gridmute;

import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import de.robv.android.xposed.XposedBridge;

final class Band {
    View page;
    boolean sampling,added,warned;
    final Rect clip=new Rect();
    final int[] location=new int[2];
    final int[] pixels=new int[History.WIDTH*History.HEIGHT];
    final Bitmap buffer=Bitmap.createBitmap(History.WIDTH,History.HEIGHT,Bitmap.Config.ARGB_8888);
    final Canvas canvas=new Canvas(buffer);
    final ColorDrawable shade=new ColorDrawable(){
        public void draw(Canvas c){if(!sampling) super.draw(c);}
    };
    void clear(){
        if(added) page.getOverlay().remove(shade);
        added=false;
        page=null;
    }
    boolean contains(int x,int y){
        if(!added || !page.isShown() || page.getAlpha()==0 || !page.getGlobalVisibleRect(clip)
           || !clip.contains(x,y)) return false;
        page.getLocationInWindow(location);
        return shade.getBounds().contains(x-location[0],y-location[1]);
    }
    int sample(int w,int h,int bg){
        float scale=History.WIDTH/(float)w;
        int rows=Math.min(History.HEIGHT,Math.round(h*scale));
        int save=canvas.save();
        sampling=true;
        try{
            buffer.eraseColor(bg);
            // Only rasterize the two narrow columns containing delete controls.
            Path region=new Path();
            region.addRect(306,0,350,rows,Path.Direction.CW);
            region.addRect(652,0,696,rows,Path.Direction.CW);

            canvas.clipPath(region);
            canvas.scale(scale,scale);
            page.draw(canvas);
            buffer.getPixels(pixels,0,History.WIDTH,0,0,History.WIDTH,rows);
            return Math.round(History.boundary(pixels,rows)/scale);
        }catch(RuntimeException e){
            if(!warned) XposedBridge.log("[GridMute 1.7] sample "+e.getClass().getSimpleName());
            warned=true;
            return 0;
        }finally{
            sampling=false;
            canvas.restoreToCount(save);
        }
    }
    void attach(View v){
        if(page!=v){clear();page=v;}
        if(v==null || !v.isShown() || v.getHeight()==0){clear();return;}
        int w=v.getWidth(),h=v.getHeight();
        int bg=(v.getResources().getConfiguration().uiMode&48)==32?0xff161823:0xffffffff;
        int top=sample(w,h,bg);
        if(shade.getColor()!=bg) shade.setColor(bg);
        if(!added || !shade.getBounds().equals(new Rect(0,top,w,h))){
            shade.setBounds(0,top,w,h);
            if(!added){v.getOverlay().add(shade);added=true;}
            XposedBridge.log("[GridMute 1.7] historyEnd="+top+" page="+w+"x"+h);
        }
    }
}
