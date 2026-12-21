package com.ourmagic.magic.village;
public final class VillagePhaseVPolicyTest {
    public static void main(String[] args) {
        check(VillagePhaseVPolicy.defenseRadius(8)==0,"no walls below threshold");
        check(VillagePhaseVPolicy.defenseRadius(9)==12,"first perimeter");
        check(VillagePhaseVPolicy.defenseRadius(29)==16,"growth");
        check(VillagePhaseVPolicy.defenseRadius(Integer.MAX_VALUE)==40,"bounded perimeter");
        check(VillagePhaseVPolicy.barracks(8)==0&&VillagePhaseVPolicy.barracks(9)==1,"barracks threshold");
        check(VillagePhaseVPolicy.barracks(21)==2&&VillagePhaseVPolicy.barracks(Integer.MAX_VALUE)==8,"barracks cap");
        check(VillagePhaseVPolicy.guards(0)==0&&VillagePhaseVPolicy.guards(21)==5&&VillagePhaseVPolicy.guards(Integer.MAX_VALUE)==32,"guard capacity");
        for(int i=0;i<100;i++){
            check(VillagePhaseVPolicy.infrastructureTurn(i,true,true)==(i%4==0),"housing preference");
            check(VillagePhaseVPolicy.infrastructureTurn(i,false,true)==(i%2==0),"balanced preference");
            check(VillagePhaseVPolicy.infrastructureTurn(i,true,false),"no competing project");
        }
        check(VillagePhaseVPolicy.district(-5,0)==VillagePhaseVPolicy.District.RESIDENTIAL,"west");
        check(VillagePhaseVPolicy.district(5,0)==VillagePhaseVPolicy.District.COMMERCE,"east");
        check(VillagePhaseVPolicy.district(0,-5)==VillagePhaseVPolicy.District.MAGIC,"north");
        check(VillagePhaseVPolicy.district(0,5)==VillagePhaseVPolicy.District.AGRICULTURE,"south");
        System.out.println("Phase V policy: 311 checks passed");
    }
    private static void check(boolean value,String name){if(!value)throw new AssertionError(name);}
}
