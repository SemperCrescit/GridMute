package io.github.sempercrescit.gridmute;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Rect;
import android.view.*;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Entry implements IXposedHookLoadPackage {
    static final String PKG="com.ss.android.ugc.aweme";
    static final WeakHashMap<Activity,WeakReference<Watch>> watches=new WeakHashMap<>();
    static boolean hooked;
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!PKG.equals(p.packageName) || !PKG.equals(p.processName)) return;
        XposedHelpers.findAndHookMethod(Instrumentation.class,"callActivityOnResume",Activity.class,new XC_MethodHook(){
            protected void afterHookedMethod(MethodHookParam m) throws Throwable {
                Activity a=(Activity)m.args[0];
                if (!a.getClass().getName().endsWith(".SearchResultActivity")) return;
                WeakReference<Watch> ref=watches.get(a);
                if (ref!=null && ref.get()!=null) return;
                View root=a.getWindow().getDecorView();
                Watch watch=new Watch(root);
                watches.put(a,new WeakReference<>(watch));
                root.getViewTreeObserver().addOnGlobalLayoutListener(watch);
                root.getViewTreeObserver().addOnPreDrawListener(watch);
                XposedBridge.log("[GridMute] search attached");
                if (!hooked) {
                    XposedBridge.hookMethod(a.getClass().getMethod("dispatchTouchEvent",MotionEvent.class),new Touch());
                    hooked=true;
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
            if (action==MotionEvent.ACTION_DOWN) {
                Rect r=new Rect(); int[] pos=new int[2];
                w.block=false;
                w.root.getLocationOnScreen(pos);
                for(View v:w.hidden.keySet()) {
                    if (v.isShown() && v.getAlpha()==0 && v.getGlobalVisibleRect(r) &&
                        r.contains((int)e.getRawX()-pos[0],(int)e.getRawY()-pos[1])) {
                        w.block=true;break;
                    }
                }
            }
            if (w.block) {
                m.setResult(true);
                if (action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) w.block=false;
            }
        }
    }
    static final class Watch implements ViewTreeObserver.OnGlobalLayoutListener,ViewTreeObserver.OnPreDrawListener {
        final View root;
        boolean block,dirty=true,failed,logged;
        final IdentityHashMap<View,State> hidden=new IdentityHashMap<>();
        final int[] xy=new int[2];
        static final class State {
            final float alpha;
            final int accessibility;
            boolean keep;
            State(View v){alpha=v.getAlpha();accessibility=v.getImportantForAccessibility();}
        }
        void mark(View v){
            State s=hidden.get(v);
            if(s==null){s=new State(v);hidden.put(v,s);v.setImportantForAccessibility(4);}
            s.keep=true;
        }
        void select(ViewGroup grid){
            grid.getLocationInWindow(xy);
            int top=xy[1],h=grid.getHeight(),w=root.getWidth();
            View section=grid;
            while(section.getParent() instanceof ViewGroup){
                ViewGroup p=(ViewGroup)section.getParent();
                if(!p.getClass().getName().startsWith("com.lynx.")) break;
                p.getLocationInWindow(xy);
                if(!Grid.section(top,h,xy[1],p.getHeight())) break;
                section=p;
            }
            mark(section);
            // Some Lynx templates place the toolbar alongside the grid rather than inside its wrapper.
            View node=section;
            for(int level=0;level<4 && node.getParent() instanceof ViewGroup;level++){
                ViewGroup parent=(ViewGroup)node.getParent();
                if(!parent.getClass().getName().startsWith("com.lynx.")) break;
                for(int i=0;i<parent.getChildCount();i++){
                    View v=parent.getChildAt(i);
                    if(v==node || v.getVisibility()!=View.VISIBLE || v.getWidth()==0) continue;
                    v.getLocationInWindow(xy);
                    if(xy[0]+v.getWidth()>0 && xy[0]<w && Grid.toolbar(top,h,xy[1],v.getHeight())) mark(v);
                }
                node=parent;
            }
        }
        Watch(View root){this.root=root;}
        public void onGlobalLayout(){dirty=true;}
        public boolean onPreDraw(){
            if (failed) return true;
            try {
                if (dirty) {
                    dirty=false;
                    ViewGroup next=find(root,false,0);
                    for(State s:hidden.values()) s.keep=false;
                    if(next!=null) {
                        select(next);
                        if(!logged){XposedBridge.log("[GridMute 1.1] matched section");logged=true;}
                    }
                    Iterator<View> it=hidden.keySet().iterator();
                    while(it.hasNext()){
                        View v=it.next(); State s=hidden.get(v);
                        if(!s.keep){
                            it.remove();v.setAlpha(s.alpha);v.setImportantForAccessibility(s.accessibility);
                        }
                    }
                }
                for(View v:hidden.keySet()) if(v.getAlpha()!=0) v.setAlpha(0);
            } catch(Throwable t) {failed=true;block=false;XposedBridge.log(t);}
            return true;
        }
        ViewGroup find(View v,boolean search,int depth){
            if (!(v instanceof ViewGroup) || v.getVisibility()!=View.VISIBLE || depth>44) return null;
            ViewGroup g=(ViewGroup)v;
            String name=g.getClass().getName();
            search |= name.endsWith(".SearchIntermediateView");
            int n=g.getChildCount(), width=g.getWidth();
            if (search && name.startsWith("com.lynx.") && width>=root.getWidth()*.78 && n>=8 && n<=12) {
                int[][] cells=new int[n][4];
                for(int i=0;i<n;i++) {
                    View c=g.getChildAt(i);
                    if(c.getVisibility()!=View.VISIBLE) continue;
                    cells[i][0]=c.getLeft();cells[i][1]=c.getTop();cells[i][2]=c.getRight();cells[i][3]=c.getBottom();
                }
                if(Grid.matches(width,g.getHeight(),cells)) return g;
            }
            for(int i=0;i<n;i++) {
                ViewGroup hit=find(g.getChildAt(i),search,depth+1);
                if(hit!=null) return hit;
            }
            return null;
        }
    }
}
