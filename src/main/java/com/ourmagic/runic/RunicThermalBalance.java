package com.ourmagic.runic;

/** Forge-only thermal economy; accumulator and other machines are unchanged. */
public final class RunicThermalBalance {
    private RunicThermalBalance(){}
    public static final int HEAT_LOSS=1;
    public static int firePerCycle(RunicForgePattern.Chamber chamber,boolean idleAtCeiling,int eligibleInputs){
        int volumeCost=(chamber.volume()+31)/32,extraHeaters=(Math.max(0,chamber.heaters()-1)+3)/4;
        int parallelCost=(Math.max(0,eligibleInputs-1)+3)/4;
        return idleAtCeiling?Math.max(1,volumeCost+extraHeaters):2+volumeCost+extraHeaters+parallelCost;
    }
    public static int heatGain(RunicForgePattern.Chamber chamber){return Math.min(80,24+8*Math.max(0,chamber.heaters()-1));}
    public static int processingFire(int volumeMb){return Math.max(1,(volumeMb+3)/4);}
}
