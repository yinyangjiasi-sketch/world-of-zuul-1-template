package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class RoomTest
{
    @Test
    void returnsConfiguredExitAndNullForMissingExit()
    {
        Room entrance = new Room("at the entrance");
        Room hall = new Room("in the hall");
        entrance.setExit("east", hall);

        assertSame(hall, entrance.getExit("east"));
        assertNull(entrance.getExit("west"));
    }

    @Test
    void describesRoomAndAvailableExits()
    {
        Room entrance = new Room("at the entrance");
        entrance.setExit("east", new Room("in the hall"));
        entrance.setExit("south", new Room("in the lab"));

        String description = entrance.getLongDescription();

        assertTrue(description.startsWith("You are at the entrance.\nExits:"));
        assertTrue(description.contains("east"));
        assertTrue(description.contains("south"));
    }
}
