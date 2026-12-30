package io.github.sempercrescit.gridmute;

import android.app.Activity;
import android.app.Instrumentation;

import android.view.*;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;


import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Entry implements IXposedHookLoadPackage {
    static final String PKG="com.ss.android.ugc.aweme";
    static final WeakHashMap<Activity,WeakReference<Watch>> watches=new WeakHashMap<>();
    static boolean announced;
    static final java.util.Set<java.lang.reflect.Method> hooks=new java.util.HashSet<>();
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!PKG.equals(p.packageName) || !PKG.equals(p.processName)) return;
        XposedBridge.log("[GridMute 1.7] loaded");
        XposedHelpers.findAndHookMethod(Instrumentation.class,"callActivityOnResume",Activity.class,new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam m) throws Throwable {
                Activity a=(Activity)m.args[0];
                String activity=a.getClass().getName();
                if(!activity.endsWith(".SearchResultActivity")) return;
                if(!announced){
                    announced=true;
                    android.widget.Toast.makeText(a,"GridMute 1.7 已加载",0).show();
                }
                WeakReference<Watch> ref=watches.get(a);
                
                View root=a.getWindow().getDecorView();
                Watch old=ref==null?null:ref.get();
                if(old!=null && old.root==root && old.observer==root.getViewTreeObserver()){
                    old.dirty=true;
                    return;
                }
                Watch watch=new Watch(root,old);
                watches.put(a,new WeakReference<>(watch));
                watch.observer.addOnGlobalLayoutListener(watch);
                watch.observer.addOnPreDrawListener(watch);
                XposedBridge.log("[GridMute 1.7] attached "+activity);
                java.lang.reflect.Method method=a.getClass().getMethod("dispatchTouchEvent",MotionEvent.class);
                if (!hooks.contains(method)) {
                    XposedBridge.hookMethod(method,new Touch());
                    hooks.add(method);
                }
            }
        });
    }
    static final class Touch extends XC_MethodHook {
        protected void beforeHookedMethod(MethodHookParam m) {
            WeakReference<Watch> ref=watches.get(m.thisObject);
            Watch w=ref==null?null:ref.get();
            if (w==null) return;
            MotionEvent e=(MotionEvent)m.args[0];
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                w.block=w.band.contains((int)e.getX(),(int)e.getY());
            }
            if(w.block) m.setResult(true);
            if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL){
                if(!w.block){
                    w.dirty=true;
                    w.root.postInvalidateDelayed(50);
                    w.root.postInvalidateDelayed(360);
                }
                w.block=false;
            }
        }
    }
    static final class Watch implements ViewTreeObserver.OnGlobalLayoutListener,ViewTreeObserver.OnPreDrawListener {
        final View root;
        final Band band;
        final ViewTreeObserver observer;
        boolean dirty=true,block;
        long next;
        Watch(View root,Watch old){
            this.root=root;
            if(old!=null) old.band.clear();
            band=new Band();
            observer=root.getViewTreeObserver();
        }
        public void onGlobalLayout(){dirty=true;}
        View find(View v,int depth){
            if(depth>64 || !(v instanceof ViewGroup) || v.getVisibility()!=View.VISIBLE ||
                v.getAlpha()==0 || v.getWidth()==0) return null;
            if(v.getClass().getName().endsWith(".SearchIntermediateView")) return v;
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View hit=find(g.getChildAt(i),depth+1);
                if(hit!=null) return hit;
            }
            return null;
        }
        public boolean onPreDraw(){
            long now=android.os.SystemClock.uptimeMillis();
            if(!dirty && now<next) return true;
            dirty=false;
            next=now+250;
            try{
                band.attach(find(root,0));
            }catch(RuntimeException ex){
                band.clear();
                XposedBridge.log("[GridMute 1.7] page "+ex.getClass().getSimpleName());
            }
            return true;
        }
    }
}
