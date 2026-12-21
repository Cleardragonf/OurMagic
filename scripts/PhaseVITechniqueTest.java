import com.ourmagic.cooking.CookingTechnique;
public final class PhaseVITechniqueTest {
    private static void check(boolean value,String name){if(!value)throw new AssertionError(name);}
    public static void main(String[] args){
        check(CookingTechnique.flip(0,160)==0,"no early flip");
        check(CookingTechnique.flip(55,160)==-1,"before window");
        check(CookingTechnique.flip(56,160)==1,"inclusive start");
        check(CookingTechnique.flip(104,160)==1,"inclusive end");
        check(CookingTechnique.flip(105,160)==-1,"late flip");
        check(CookingTechnique.flip(160,160)==0,"completed batch");
        check(!CookingTechnique.baste(31,160)&&CookingTechnique.baste(32,160),"baste start");
        check(CookingTechnique.baste(128,160)&&!CookingTechnique.baste(129,160),"baste end");
        check(CookingTechnique.modifier(1,true)==1,"bonus cap");
        check(CookingTechnique.modifier(-1,true)==0,"basting offsets early flip");
        check(CookingTechnique.modifier(-1,false)==-1,"optional mistake");
        check(CookingTechnique.modifier(0,false)==0,"legacy baseline");
        System.out.println("Phase VI timing checks passed");
    }
}
