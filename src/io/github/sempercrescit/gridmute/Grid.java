package io.github.sempercrescit.gridmute;

final class Grid {
    static boolean band(int width,int start,int end){
        return width>0 && start>=0 && end-start>=width*.10 && end-start<=width && end<=width*2;
    }
    static int scale(int width,int px){
        return Math.round(width*(px/1440f));
    }
    static boolean tabs(int w,int width,int height,int childWidth){
        return w>0 && width>=w*.93 && width<=w*1.04 && height>=w*.11 &&
            height<=w*.14 && childWidth>w*1.25;
    }
    static int bottom(int width,int pageTop,int contentTop,int tabTop){
        if(tabTop>=pageTop+scale(width,530) && tabTop<=pageTop+scale(width,1650))
            return tabTop-scale(width,5);
        return scale(width,1171)+contentTop-pageTop;
    }
    static boolean section(int top,int h,int y,int height){
        return y>=top-h*.33 && y<=top+2 && y+height>=top+h-2 && y+height<=top+h*1.12;
    }
    static boolean toolbar(int top,int h,int y,int height){
        return height>=h*.035 && y>=top-h*.30 && y+height<=top+h*.025 && y+height>=top-h*.16;
    }
    // Derive the cell area independently of a header and outer padding.
    static boolean inset(int w,int h,int[][] cells){
        int left=w,top=h,right=0,bottom=0,count=0;
        for(int[] c:cells){
            int cw=c[2]-c[0],ch=c[3]-c[1];
            if(cw<w*.38 || cw>w*.52 || ch<w*.045 || ch>w*.16) continue;
            left=Math.min(left,c[0]); top=Math.min(top,c[1]);
            right=Math.max(right,c[2]); bottom=Math.max(bottom,c[3]);
            count++;
        }
        if(count<6 || right-left<w*.80 || left<0 || right>w || top<0 ||
           top>w*.15 || bottom>h || h-bottom>w*.06) return false;
        if(left==0 && top==0 && right==w && bottom==h) return false;
        int[][] adjusted=new int[cells.length][4];
        for(int i=0;i<cells.length;i++){
            int[] c=cells[i];
            adjusted[i][0]=c[0]-left; adjusted[i][1]=c[1]-top;
            adjusted[i][2]=c[2]-left; adjusted[i][3]=c[3]-top;
        }
        return matches(right-left,bottom-top,adjusted);
    }
    static boolean matches(int w, int h, int[][] cells) {
        if(w<100 || cells.length>32) return false;
        for(int rows=3;rows<=5;rows++){
            int pitch=h/rows;
            if(pitch<w*.052 || pitch>w*.15 || cells.length<2*rows) continue;
            int mask=0;
            for(int[] c:cells){
                int x=c[0], y=c[1], cw=c[2]-x, ch=c[3]-y;
                if(Math.abs(cw-w/2)>w/12 || Math.abs(ch-pitch)>pitch/4) continue;
                int col=x>w/4?1:0, row=Math.round((float)rows*y/h);
                if(row<0 || row>=rows || Math.abs(x-col*w/2)>w/16 ||
                   Math.abs(y-row*h/rows)>pitch/5) continue;
                mask |= 1 << (row*2+col);
            }
            if(mask==(1<<(2*rows))-1) return true;
        }
        return false;
    }
}
