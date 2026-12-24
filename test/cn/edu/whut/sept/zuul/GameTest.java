package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {
    @Test
    void displaysRegisteredCommandsAndMovesThroughTheMap() {
        String output = play("help\ngo south\ngo east\nquit\n");

        assertTrue(output.contains("go  quit  help"));
        assertTrue(output.contains("You are in a computing lab."));
        assertTrue(output.contains("You are in the computing admin office."));
        assertTrue(output.contains("Good bye."));
    }

    @Test
    void handlesBadInputWithoutEndingTheGame() {
        String output = play("\nunknown\ngo\ngo north\nquit now\ngo east\nquit\ngo west\n");

        assertTrue(output.contains("I don't know what you mean..."));
        assertTrue(output.contains("Go where?"));
        assertTrue(output.contains("There is no door!"));
        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("You are in a lecture theater."));
        assertTrue(output.indexOf("You are outside") == output.lastIndexOf("You are outside"));
    }

    @Test
    void exitsWhenInputEnds() {
        assertTrue(play("").contains("Good bye."));
        assertFalse(play("quit\nunknown\n").contains("I don't know what you mean..."));
    }

    @Test
    void looksAtEmptyAndPopulatedRooms() {
        String output = play("look\ngo south\nlook\nquit\n");

        assertTrue(output.contains("Items here: none"));
        assertTrue(output.contains("- manual (1): A guide to the computing lab"));
        assertTrue(output.contains("- toolkit (9): A box of repair tools"));
        assertTrue(output.indexOf("You are in a computing lab.")
                < output.lastIndexOf("You are in a computing lab."));
    }

    @Test
    void stepsBackThroughSuccessfulMovesOnly() {
        String output = play("go south\ngo east\ngo north\nback\nback\nback\nquit\n");
        String lab = "You are in a computing lab.";
        String outside = "You are outside the main entrance of the university.";

        assertTrue(output.contains("There is no door!"));
        assertTrue(output.indexOf("You are in the computing admin office.") < output.lastIndexOf(lab));
        assertTrue(output.lastIndexOf(lab) < output.lastIndexOf(outside));
        assertEquals(2, output.split(outside, -1).length - 1);
        assertTrue(output.contains("There is nowhere to go back to."));
    }

    @Test
    void takesListsAndDropsItemsAcrossRooms() {
        String output = play("help\ngo south\ntake toolkit\ntake battery\ntake manual\nitems\n"
                + "back\ndrop manual\nitems\nquit\n");

        assertTrue(output.contains("go  quit  help  look  back  take  drop  items"));
        assertTrue(output.contains("Taken: toolkit"));
        assertTrue(output.contains("Too heavy: battery"));
        assertTrue(output.contains("Taken: manual"));
        assertTrue(output.contains("Room items (total weight: 2)"));
        assertTrue(output.contains("Inventory (weight: 10/10)"));
        assertTrue(output.contains("Dropped: manual"));
        assertTrue(output.contains("Room items (total weight: 1)"));
        assertTrue(output.contains("Inventory (weight: 9/10)"));
    }

    static String play(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input); PrintStream output = new PrintStream(bytes)) {
            new Game(scanner, output).play();
        }
        return bytes.toString();
    }
}
