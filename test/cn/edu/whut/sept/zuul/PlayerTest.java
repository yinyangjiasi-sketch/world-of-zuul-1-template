package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTest {
    @Test
    void storesPlayerNameAndDropsAllItems() {
        Room lab = new Room("in the lab");
        Player player = new Player("Ada", lab, 10);
        Item manual = new Item("manual", "Lab guide", 1);
        Item toolkit = new Item("toolkit", "Repair tools", 2);
        lab.addItem(manual);
        lab.addItem(toolkit);

        assertEquals("Ada", player.getName());
        assertEquals(Player.TakeResult.TAKEN, player.take("manual"));
        assertEquals(Player.TakeResult.TAKEN, player.take("toolkit"));
        assertEquals(2, player.dropAll());
        assertTrue(player.getInventory().isEmpty());
        assertEquals(Arrays.asList(manual, toolkit), lab.getItems());
        assertEquals(0, player.getCarriedWeight());
        assertEquals(0, player.dropAll());
    }

    @Test
    void eatingMagicCookieIncreasesCapacityOnlyOnce() {
        Room lab = new Room("in the lab");
        Player player = new Player("Ada", lab, 10);
        lab.addItem(new Item("cookie", "Magic cookie", 1));

        assertFalse(player.eatCookie());
        assertEquals(Player.TakeResult.TAKEN, player.take("cookie"));
        assertTrue(player.eatCookie());
        assertEquals(15, player.getCapacity());
        assertEquals(0, player.getCarriedWeight());
        assertFalse(player.eatCookie());
        assertEquals(15, player.getCapacity());
    }

    @Test
    void acceptsExactLimitAndLeavesOverweightItemInTheRoom() {
        Room lab = new Room("in the lab");
        Player player = new Player(lab, 10);
        Item toolkit = new Item("toolkit", "Repair tools", 9);
        Item manual = new Item("manual", "Lab guide", 1);
        Item battery = new Item("battery", "Spare power", 2);
        lab.addItem(toolkit);
        lab.addItem(manual);
        lab.addItem(battery);

        assertEquals(Player.TakeResult.TAKEN, player.take("toolkit"));
        assertEquals(Player.TakeResult.OVER_CAPACITY, player.take("battery"));
        assertEquals(Collections.singletonList(toolkit), player.getInventory());
        assertEquals(Arrays.asList(manual, battery), lab.getItems());
        assertEquals(Player.TakeResult.TAKEN, player.take("manual"));
        assertEquals(10, player.getCarriedWeight());
        assertEquals(Collections.singletonList(battery), lab.getItems());
    }

    @Test
    void dropsAnItemInTheCurrentRoomAndHandlesMissingItems() {
        Room lab = new Room("in the lab");
        Room entrance = new Room("at the entrance");
        Player player = new Player(lab, 10);
        Item manual = new Item("manual", "Lab guide", 1);
        lab.addItem(manual);

        assertEquals(Player.TakeResult.NOT_FOUND, player.take("battery"));
        assertEquals(Collections.singletonList(manual), lab.getItems());
        assertEquals(Player.TakeResult.TAKEN, player.take("manual"));
        player.moveTo(entrance);
        assertFalse(player.drop("battery"));
        assertTrue(player.drop("manual"));
        assertTrue(lab.getItems().isEmpty());
        assertTrue(player.getInventory().isEmpty());
        assertEquals(0, player.getCarriedWeight());
        assertEquals(Collections.singletonList(manual), entrance.getItems());
    }
}
