package io.github.sempercrescit.gridmute;
import java.util.Scanner;
public class Test {
    public static void main(String[] args) {
        if(!Grid.section(446,310,370,404) || !Grid.toolbar(446,310,400,32)
           || !Grid.toolbar(446,310,370,76) || Grid.toolbar(446,310,297,37)
           || Grid.section(446,310,200,574) || Grid.toolbar(446,310,780,70)
           || Grid.toolbar(335,310,237,48) || !Grid.section(28,490,0,518))
            throw new AssertionError("section boundary");
        Scanner in=new Scanner(System.in);
        int hits=0, tested=0;
        while(in.hasNextInt()) {
            int line=in.nextInt(), w=in.nextInt(), h=in.nextInt();
            int[][] boxes=new int[in.nextInt()][4];
            for(int[] b:boxes) for(int j=0;j<4;j++) b[j]=in.nextInt();
            if(Grid.matches(w,h,boxes)) {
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
