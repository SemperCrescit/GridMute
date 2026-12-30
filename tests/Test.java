package io.github.sempercrescit.gridmute;
import java.util.Scanner;
public class Test {
    public static void main(String[] args) {
        if(!Grid.section(446,310,370,404) || !Grid.toolbar(446,310,400,32)
           || !Grid.toolbar(446,310,370,76) || Grid.toolbar(446,310,297,37)
           || Grid.section(446,310,200,574) || Grid.toolbar(446,310,780,70)
           || Grid.toolbar(335,310,237,48) || !Grid.section(28,490,0,518))
            throw new AssertionError("section boundary");
        for(int rows=2;rows<=6;rows++){
            int[][] cells=new int[16][4];
            for(int i=0;i<rows*2;i++){
                int x=i%2*500+20,y=i/2*100+5;
                cells[i]=new int[]{x,y,x+460,y+90};
            }
            if(Grid.matches(1000,rows*100,cells)!=(rows>=3 && rows<=5))
                throw new AssertionError("rows "+rows);
            cells[1]=cells[0];
            if(Grid.matches(1000,rows*100,cells)) throw new AssertionError("duplicate");
        }
        if(!Grid.tabs(1440,1439,182,2753) || Grid.tabs(1440,1439,182,1439)
           || Grid.bottom(1440,328,328,1176)!=1171
           || Grid.bottom(1440,328,328,-372)-Grid.scale(1440,536)!=635
           || Grid.bottom(1440,328,128,-372)!=971
           || Grid.bottom(1440,328,328,1048)!=1043
           || Grid.bottom(720,164,164,588)!=585)
            throw new AssertionError("screenshot bounds");
        int[][] inset=new int[9][4];
        inset[0]=new int[]{0,0,1000,100};
        for(int i=0;i<8;i++){
            int x=40+460*(i%2),y=110+90*(i/2);
            inset[i+1]=new int[]{x,y,x+460,y+90};
        }
        if(!Grid.inset(1000,490,inset) || Grid.inset(1000,800,inset))
            throw new AssertionError("inset grid");
        inset[3]=new int[4];
        if(Grid.inset(1000,490,inset)) throw new AssertionError("incomplete inset");
        if(!Grid.band(1440,300,980) || Grid.band(1440,20,60) || Grid.band(1440,0,2000))
            throw new AssertionError("manual band");
        int[] pixels=new int[720*640];
        for(int rows=0;rows<=3;rows++){
            if(rows>0){
                int center=(42+(rows-1)*63)*720+328;
                for(int j=-7;j<=7;j++){
                    pixels[center+j*720+j]=0xff777777;
                    pixels[center+j*720-j]=0xff777777;
                }
            }
            int expected=rows==0?0:85+(rows-1)*63;
            if(History.boundary(pixels,640)!=expected) throw new AssertionError("history "+rows);
        }
        Scanner in=new Scanner(System.in);
        int hits=0, tested=0;
        while(in.hasNextInt()) {
            int line=in.nextInt(), w=in.nextInt(), h=in.nextInt();
            int[][] boxes=new int[in.nextInt()][4];
            for(int[] b:boxes) for(int j=0;j<4;j++) b[j]=in.nextInt();
            if(Grid.matches(w,h,boxes) || Grid.inset(w,h,boxes)) {
                if(line!=683) throw new AssertionError("unexpected hit "+line);
                hits++;
                boxes[0]=new int[4];
                if(Grid.matches(w,h,boxes)) throw new AssertionError("missing cell");
            }
            tested++;
        }
        if(hits!=1) throw new AssertionError("missing grid");
        System.out.println("layout groups checked="+tested+", hits="+hits);
    }
}
