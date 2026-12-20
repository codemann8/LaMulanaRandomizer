package lmr.randomizer.randomization;

import lmr.randomizer.Settings;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class NpcRandomizerTest {
    private static final List<String> XELPUD_LOCKED_DOORS = Arrays.asList(
            "NPCL: Nebur", "NPCL: Sidro", "NPCL: Modro", "NPCL: Hiner", "NPCL: Moger");

    private boolean previousNpcs;
    private String previousWeapon;
    private int previousLocation;
    private List<String> previousGlitches;

    @BeforeMethod
    public void saveSettings() {
        previousNpcs = Settings.isRandomizeNpcs();
        previousWeapon = Settings.getCurrentStartingWeapon();
        previousLocation = Settings.getCurrentStartingLocation();
        previousGlitches = new ArrayList<String>(Settings.getEnabledGlitches());
        Settings.setRandomizeNpcs(true, false);
        Settings.setRandomizeDracuetShop(false, false);
    }

    @AfterMethod
    public void restoreSettings() {
        Settings.setRandomizeNpcs(previousNpcs, false);
        Settings.setCurrentStartingWeapon(previousWeapon);
        Settings.setCurrentStartingLocation(previousLocation);
        Settings.setEnabledGlitches(previousGlitches, false);
    }

    @Test
    public void surfaceWhipPutsXelpudWhereTheVillageCanReachHim() {
        Settings.setCurrentStartingLocation(1);
        Settings.setCurrentStartingWeapon("Whip");
        Settings.setEnabledGlitches(new ArrayList<String>(), false);
        Set<String> doors = new HashSet<String>();
        for(int seed = 0; seed < 80; seed++) {
            NpcRandomizer npcs = assign(seed);
            String door = npcs.getNpcLocation("Elder Xelpud");
            doors.add(door);
            Assert.assertTrue("NPCL: Elder Xelpud".equals(door) || "NPCL: Former Mekuri Master".equals(door), door);
            Assert.assertFalse("NPC: Yiegah Kungfu".equals(npcs.getNpc("NPCL: Yiear Kungfu")));
            Assert.assertFalse(npcs.getSurfaceShops().isEmpty());
        }
        Assert.assertTrue(doors.contains("NPCL: Elder Xelpud"));
        Assert.assertTrue(doors.contains("NPCL: Former Mekuri Master"));
    }

    @Test
    public void surfaceKnifeKeepsXelpudInHisTent() {
        Settings.setCurrentStartingLocation(1);
        Settings.setCurrentStartingWeapon("Knife");
        Settings.setEnabledGlitches(new ArrayList<String>(), false);
        for(int seed = 0; seed < 40; seed++) {
            NpcRandomizer npcs = assign(seed);
            Assert.assertEquals(npcs.getNpcLocation("Elder Xelpud"), "NPCL: Elder Xelpud");
            Assert.assertFalse(npcs.getSurfaceShops().isEmpty());
        }
    }

    @Test
    public void otherStartsKeepXelpudOutOfDoorsThatRequireHim() {
        Settings.setCurrentStartingLocation(0);
        Settings.setCurrentStartingWeapon("Whip");
        Settings.setEnabledGlitches(new ArrayList<String>(), false);
        Set<String> doors = new HashSet<String>();
        for(int seed = 0; seed < 80; seed++) {
            NpcRandomizer npcs = assign(seed);
            String door = npcs.getNpcLocation("Elder Xelpud");
            doors.add(door);
            Assert.assertFalse(XELPUD_LOCKED_DOORS.contains(door), door);
            Assert.assertFalse("NPC: Yiegah Kungfu".equals(npcs.getNpc("NPCL: Yiear Kungfu")));
        }
        Assert.assertTrue(doors.size() > 2);
    }

    @Test
    public void surfaceRaindropLetsXelpudLeaveTheVillageDoors() {
        Settings.setCurrentStartingLocation(1);
        Settings.setCurrentStartingWeapon("Whip");
        Settings.setEnabledGlitches(new ArrayList<String>(Arrays.asList("Raindrop")), false);
        Set<String> doors = new HashSet<String>();
        for(int seed = 0; seed < 80; seed++) {
            NpcRandomizer npcs = assign(seed);
            String door = npcs.getNpcLocation("Elder Xelpud");
            doors.add(door);
            Assert.assertFalse(XELPUD_LOCKED_DOORS.contains(door), door);
        }
        boolean leftVillage = false;
        for(String door : doors) {
            if(!"NPCL: Elder Xelpud".equals(door) && !"NPCL: Former Mekuri Master".equals(door)) {
                leftVillage = true;
            }
        }
        Assert.assertTrue(leftVillage);
    }

    private static NpcRandomizer assign(int seed) {
        // The first nextInt(2) from a new Random is stuck on 1 for small seeds.
        // Real generation has already rolled doors and seals, so burn one draw here.
        Random random = new Random(seed);
        random.nextInt();
        NpcRandomizer npcs = new NpcRandomizer();
        npcs.determineNpcLocations(random);
        return npcs;
    }
}
