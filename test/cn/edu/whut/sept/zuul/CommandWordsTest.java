package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandWordsTest
{
    private final CommandWords commandWords = new CommandWords();

    @Test
    void recognizesExistingCommands()
    {
        assertTrue(commandWords.isCommand("go"));
        assertTrue(commandWords.isCommand("help"));
        assertTrue(commandWords.isCommand("quit"));
    }

    @Test
    void rejectsUnknownAndNullCommands()
    {
        assertFalse(commandWords.isCommand("look"));
        assertFalse(commandWords.isCommand(null));
    }
}
