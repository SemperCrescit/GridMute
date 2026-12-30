package io.github.sempercrescit.gridmute;

// Coordinates are normalized to a 720-pixel wide page.
final class History {
    static final int WIDTH=720, HEIGHT=640;
    static int light(int color){return (color>>>8)&255;}
    static boolean cross(int[] p,int i){
        int bg=light(p[i-10]);
        int contrast=light(p[i])-bg;
        if(Math.abs(contrast)<48) return false;
        int sign=contrast>0?1:-1;
        int ink=0,space=0;
        for(int k=3;k<=6;k++){
            int y=k*WIDTH;
            for(int side=-1;side<=1;side+=2){
                if(sign*(light(p[i+side*y+k])-bg)>38) ink++;
                if(sign*(light(p[i+side*y-k])-bg)>38) ink++;
                if(Math.abs(light(p[i+side*y])-bg)<30) space++;
                if(Math.abs(light(p[i+side*k])-bg)<30) space++;
            }
        }
        return ink>=13 && space>=13;
    }
    static int boundary(int[] p,int height){
        int last=-1;
        for(int y=9;y<height-9;y++){
            if(y>(last<0?150:last+80)) break;
            boolean hit=false;
            for(int x=320;x<=337 && !hit;x++)
                hit=cross(p,y*WIDTH+x) || cross(p,y*WIDTH+x+346);
            if(hit){
                last=y;
                y+=45;
            }
        }
        return last<0?0:Math.min(height,last+43);
    }
}
