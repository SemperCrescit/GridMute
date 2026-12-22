package io.github.sempercrescit.gridmute;

final class Grid {
    static boolean section(int top,int h,int y,int height){
        return y>=top-h*.33 && y<=top+2 && y+height>=top+h-2 && y+height<=top+h*1.12;
    }
    static boolean toolbar(int top,int h,int y,int height){
        return height>=h*.035 && y>=top-h*.30 && y+height<=top+h*.025 && y+height>=top-h*.16;
    }
    static boolean matches(int w, int h, int[][] cells) {
        if (w < 100 || h < w*.21 || h > w*.56 || cells.length < 8 || cells.length > 12) return false;
        int mask=0;
        for (int[] c : cells) {
            int x=c[0], y=c[1], cw=c[2]-x, ch=c[3]-y;
            if (Math.abs(cw-w/2)>w/20 || Math.abs(ch-h/4)>h/24) continue;
            int col=x>w/4 ? 1 : 0, row=Math.round(4f*y/h);
            if (row<0 || row>3 || Math.abs(x-col*w/2)>w/24 || Math.abs(y-row*h/4)>h/24) continue;
            mask |= 1 << (row*2+col);
        }
        return mask==255;
    }
}
