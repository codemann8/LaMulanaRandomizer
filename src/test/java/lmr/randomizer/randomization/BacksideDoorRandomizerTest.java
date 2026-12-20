package lmr.randomizer.randomization;

import lmr.randomizer.Settings;
import lmr.randomizer.util.ZoneConstants;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BacksideDoorRandomizerTest {
    private static final String NUWA = "Location: Tower of Ruin [Top]";
    private static final String GATE_OF_TIME = "Location: Gate of Time [Mausoleum Lower]";
    private static final String VIY = "Location: Inferno Cavern [Viy]";
    private static final String GUIDANCE_DOOR = "Location: Gate of Guidance [Door]";
    private static final String EXTINCTION_MAGATAMA = "Location: Chamber of Extinction [Magatama Left]";
    private static final String INFERNO_SPIKES = "Location: Inferno Cavern [Spikes]";
    private static final String ENDLESS = "Location: Endless Corridor [1F]";

    private boolean previousDoors;
    private boolean previousNonBossDoors;
    private boolean previousTransitions;
    private boolean previousOneWay;
    private int previousLocation;
    private List<String> previousGlitches;

    @BeforeMethod
    public void saveSettings() {
        previousDoors = Settings.isRandomizeBacksideDoors();
        previousNonBossDoors = Settings.isRandomizeNonBossDoors();
        previousTransitions = Settings.isRandomizeTransitionGates();
        previousOneWay = Settings.isRandomizeOneWayTransitions();
        previousLocation = Settings.getCurrentStartingLocation();
        previousGlitches = new ArrayList<String>(Settings.getEnabledGlitches());
        Settings.setRandomizeBacksideDoors(true, false);
        Settings.setRandomizeNonBossDoors(true, false);
        Settings.setRandomizeTransitionGates(false, false);
        Settings.setRandomizeOneWayTransitions(false, false);
    }

    @AfterMethod
    public void restoreSettings() {
        Settings.setRandomizeBacksideDoors(previousDoors, false);
        Settings.setRandomizeNonBossDoors(previousNonBossDoors, false);
        Settings.setRandomizeTransitionGates(previousTransitions, false);
        Settings.setRandomizeOneWayTransitions(previousOneWay, false);
        Settings.setCurrentStartingLocation(previousLocation);
        Settings.setEnabledGlitches(previousGlitches, false);
    }

    @Test
    public void mustExitDoorsDoNotLeadToEachOther() {
        Settings.setCurrentStartingLocation(1);
        Settings.setEnabledGlitches(new ArrayList<String>(), false);
        for(int seed = 0; seed < 300; seed++) {
            BacksideDoorRandomizer doors = roll(seed);
            Assert.assertFalse(doors.connects(NUWA, GATE_OF_TIME), "seed " + seed);
            Assert.assertFalse(doors.connects(NUWA, VIY), "seed " + seed);
            Assert.assertFalse(doors.connects(NUWA, GUIDANCE_DOOR), "seed " + seed);
            Assert.assertFalse(doors.connects(VIY, GATE_OF_TIME), "seed " + seed);
            Assert.assertFalse(doors.connects(VIY, GUIDANCE_DOOR), "seed " + seed);
            Assert.assertFalse(doors.connects(GUIDANCE_DOOR, GATE_OF_TIME), "seed " + seed);
            Assert.assertFalse(doors.connects(EXTINCTION_MAGATAMA, INFERNO_SPIKES), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, GATE_OF_TIME), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, NUWA), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, VIY), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, GUIDANCE_DOOR), "seed " + seed);
        }
    }

    @Test
    public void gateOfTimeStartLetsNuwaUseThatDoor() {
        Settings.setCurrentStartingLocation(ZoneConstants.RETRO_SURFACE);
        Settings.setEnabledGlitches(new ArrayList<String>(), false);
        Settings.setRandomizeTransitionGates(true, false);
        int nuwaToGateOfTime = 0;
        int endlessToGateOfTime = 0;
        for(int seed = 0; seed < 300; seed++) {
            BacksideDoorRandomizer doors = roll(seed);
            Assert.assertFalse(doors.connects(NUWA, VIY), "seed " + seed);
            Assert.assertFalse(doors.connects(NUWA, GUIDANCE_DOOR), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, NUWA), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, VIY), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, GUIDANCE_DOOR), "seed " + seed);
            if(doors.connects(NUWA, GATE_OF_TIME)) {
                nuwaToGateOfTime++;
            }
            if(doors.connects(ENDLESS, GATE_OF_TIME)) {
                endlessToGateOfTime++;
            }
        }
        Assert.assertTrue(nuwaToGateOfTime > 0, "Nüwa never led to the Gate of Time");
        Assert.assertTrue(endlessToGateOfTime > 0, "Endless never led to the Gate of Time");
    }

    @Test
    public void raindropLetsNuwaUseTheGateOfTimeDoor() {
        Settings.setCurrentStartingLocation(1);
        List<String> glitches = new ArrayList<String>();
        glitches.add("Raindrop");
        Settings.setEnabledGlitches(glitches, false);
        int nuwaToGateOfTime = 0;
        int endlessToGateOfTime = 0;
        for(int seed = 0; seed < 300; seed++) {
            BacksideDoorRandomizer doors = roll(seed);
            Assert.assertFalse(doors.connects(NUWA, VIY), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, NUWA), "seed " + seed);
            Assert.assertFalse(doors.connects(ENDLESS, VIY), "seed " + seed);
            if(doors.connects(NUWA, GATE_OF_TIME)) {
                nuwaToGateOfTime++;
            }
            if(doors.connects(ENDLESS, GATE_OF_TIME)) {
                endlessToGateOfTime++;
            }
        }
        Assert.assertTrue(nuwaToGateOfTime > 0, "Nüwa never led to the Gate of Time");
        Assert.assertTrue(endlessToGateOfTime > 0, "Endless never led to the Gate of Time");
    }

    private static BacksideDoorRandomizer roll(int seed) {
        BacksideDoorRandomizer doors = new BacksideDoorRandomizer();
        doors.determineDoorDestinations(new Random(seed));
        return doors;
    }
}
