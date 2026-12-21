import com.ourmagic.cooking.CookingTechnique;
import com.ourmagic.cooking.KitchenHeatControl;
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
        check(KitchenHeatControl.units(0,3)==1,"legacy medium heat");
        check(KitchenHeatControl.units(1,3)==0&&KitchenHeatControl.units(1,4)==1,"slow heat");
        check(KitchenHeatControl.units(2,3)==2,"searing heat");
        check(KitchenHeatControl.units(99,3)==1,"invalid mode normalized");
        System.out.println("Phase VI timing and heat checks passed");
    }
}
