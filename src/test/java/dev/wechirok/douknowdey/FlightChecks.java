package dev.wechirok.douknowdey;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static dev.wechirok.douknowdey.FlightRules.Phase.*;

public final class FlightChecks {
    private static int checks;

    public static void main(String[] args) {
        var mountain = new AABB(0, 0, 0, 16, 275, 16);
        var plane = new AABB(-140, 260, 2, -136, 262, 14);
        var velocity = new Vec3(2, 0, 0);
        check("mountain ahead with time to turn", FlightRules.safeToReveal(plane, velocity, mountain, 3, 2));
        check("mountain too close", !FlightRules.safeToReveal(plane.move(30,0,0), velocity, mountain, 3, 2));
        check("terrain already inside wing", !FlightRules.safeToReveal(plane.move(138,0,12), velocity, mountain, 3, 2));
        check("stationary intersection", !FlightRules.safeToReveal(plane.move(140,0,0), Vec3.ZERO, mountain, 0, 0));
        check("another flight unaffected", FlightRules.safeToReveal(plane.move(30,0,40), velocity, mountain, 3, 2));
        check("vertical clearance", FlightRules.safeToReveal(plane.move(30,30,0), velocity, mountain, 3, 2));
        check("past mountain", FlightRules.safeToReveal(plane.move(162,0,0), velocity, mountain, 3, 2));
        check("descent into mountain", !FlightRules.safeToReveal(plane.move(140,40,0), new Vec3(0,-1,0), mountain, 3, 2));
        var heights = new FlightRules.Heights(260,255);
        check("entry exact", FlightRules.phase(NORMAL,true,260,heights,false)==ASTRAL);
        check("no entry below threshold", FlightRules.phase(NORMAL,true,259,heights,false)==NORMAL);
        check("hysteresis", FlightRules.phase(ASTRAL,true,255,heights,true)==ASTRAL);
        check("restore loading on descent", FlightRules.phase(ASTRAL,true,254,heights,false)==RETURNING);
        check("wait for clearance", FlightRules.phase(RETURNING,true,253,heights,false)==RETURNING);
        check("resume after clearance", FlightRules.phase(RETURNING,true,253,heights,true)==NORMAL);
        check("switch off inside solid", FlightRules.phase(ASTRAL,false,300,heights,false)==RETURNING);
        check("return to flight", FlightRules.phase(RETURNING,true,260,heights,false)==ASTRAL);
        var defaults = new FlightRules.Heights(250,250);
        check("default entry at 250", FlightRules.phase(NORMAL,true,250,defaults,false)==ASTRAL);
        check("no default entry below 250", FlightRules.phase(NORMAL,true,249.99,defaults,false)==NORMAL);
        check("default descent starts below 250", FlightRules.phase(ASTRAL,true,249.99,defaults,false)==RETURNING);
        check("blocks below prevent entry", FlightRules.phase(NORMAL,true,250,defaults,false,false)==NORMAL);
        check("no blocks below permits entry", FlightRules.phase(NORMAL,true,250,defaults,true,false)==ASTRAL);
        check("blocks below don't end astral", FlightRules.phase(ASTRAL,true,250,defaults,false,false)==ASTRAL);
        check("blocks below keep returning", FlightRules.phase(RETURNING,true,250,defaults,false,false)==RETURNING);
        check("return finishes above blocks", FlightRules.phase(RETURNING,true,250,defaults,false,true)==NORMAL);
        var landing = new AABB(1,248,1,3,250,3);
        check("ground contact permits return", !FlightRules.returnVolume(landing).intersects(new AABB(0,247,0,16,248,16)));
        check("actual overlap still blocks return", FlightRules.returnVolume(landing).intersects(new AABB(0,248,0,16,249,16)));
        check("only the occupied column can block reveal", FlightRules.overlapsColumn(landing,new ChunkPos(0,0))
            && !FlightRules.overlapsColumn(landing,new ChunkPos(1,0)));
        check("touching the next column is not an overlap", !FlightRules.overlapsColumn(new AABB(14,248,0,16,250,2),new ChunkPos(1,0)));
        System.out.println(checks + " flight checks passed");
    }

    private static void check(String scenario, boolean passed) {
        if (!passed) throw new AssertionError(scenario);
        checks++;
    }
}
