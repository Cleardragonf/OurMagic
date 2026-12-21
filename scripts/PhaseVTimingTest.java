import com.ourmagic.cooking.ExperimentalTiming;
public final class PhaseVTimingTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        check(!ExperimentalTiming.canServe(119),"Cannot serve before early threshold");
        check(ExperimentalTiming.canServe(120)&&ExperimentalTiming.ruined(120),"Early serving is ruined");
        check(ExperimentalTiming.ruined(239)&&!ExperimentalTiming.ruined(240),"Ideal threshold");
        check(!ExperimentalTiming.ruined(339)&&ExperimentalTiming.ruined(340),"Burnt threshold");
        check(ExperimentalTiming.advance(237,false,true)==237,"Unheated pot pauses");
        check(ExperimentalTiming.advance(237,true,false)==238,"Ordinary heat");
        check(ExperimentalTiming.advance(237,true,true)==239,"Soul-fire heat");
        check(ExperimentalTiming.advance(339,true,true)==340,"Clamp burning");
        check(!ExperimentalTiming.canStir(39,false)&&ExperimentalTiming.canStir(40,false),"Stir window begins");
        check(ExperimentalTiming.canStir(239,false)&&!ExperimentalTiming.canStir(240,false),"Stir window ends");
        check(!ExperimentalTiming.canStir(100,true),"Stir only once");
        System.out.println("Phase V timing checks passed");
    }
}
