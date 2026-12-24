package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Scanner;
import java.util.function.Predicate;

/**
 * 建立校园地图并运行文本冒险游戏的命令循环。
 * @author Michael Kölling and David J. Barnes
 */
public class Game {
    private final CommandRegistry commands = new CommandRegistry();
    private final Parser parser;
    private final PrintStream output;
    private final Deque<Room> previousRooms = new ArrayDeque<>();
    private Room currentRoom;

    /** 使用终端输入和输出创建游戏。 */
    public Game() {
        this(new Scanner(System.in), System.out);
    }

    /**
     * 使用指定输入和输出创建游戏。
     * @param input 玩家命令来源
     * @param output 游戏消息的输出位置
     */
    Game(Scanner input, PrintStream output) {
        this.output = output;
        createRooms();
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::printHelp);
        commands.register("look", this::look);
        commands.register("back", this::back);
        parser = new Parser(commands, input);
    }

    private void createRooms() {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");

        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);

        lab.addItem(new Item("manual", "A guide to the computing lab", 1));
        lab.addItem(new Item("toolkit", "A box of repair tools", 9));
        lab.addItem(new Item("battery", "A spare power supply", 2));
        currentRoom = outside;
    }

    /** 读取和执行命令，直到玩家退出或输入结束。 */
    public void play() {
        printWelcome();
        boolean finished = false;
        while (!finished) {
            output.print("> ");
            Command command = parser.getCommand();
            finished = command == null || processCommand(command);
        }
        output.println("Thank you for playing.  Good bye.");
    }

    private void printWelcome() {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("World of Zuul is a new, incredibly boring adventure game.");
        output.println("Type 'help' if you need help.");
        output.println();
        output.println(currentRoom.getLongDescription());
    }

    /**
     * 查找并执行已注册的命令。
     * @param command 解析后的命令
     * @return 本轮命令要求结束游戏时为 true
     */
    private boolean processCommand(Command command) {
        Predicate<Command> handler = commands.find(command.getCommandWord());
        if (handler == null) {
            output.println("I don't know what you mean...");
            return false;
        }
        return handler.test(command);
    }

    private boolean printHelp(Command command) {
        output.println("You are lost. You are alone. You wander");
        output.println("around at the university.");
        output.println();
        output.println("Your command words are:");
        output.println(commands.commandList());
        return false;
    }

    private boolean goRoom(Command command) {
        if (!command.hasSecondWord()) {
            output.println("Go where?");
            return false;
        }
        Room nextRoom = currentRoom.getExit(command.getSecondWord());
        if (nextRoom == null) {
            output.println("There is no door!");
        } else {
            previousRooms.push(currentRoom);
            currentRoom = nextRoom;
            output.println(currentRoom.getLongDescription());
        }
        return false;
    }

    private boolean back(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: back");
            return false;
        }
        Room previous = previousRooms.pollFirst();
        if (previous == null) {
            output.println("There is nowhere to go back to.");
        } else {
            currentRoom = previous;
            output.println(currentRoom.getLongDescription());
        }
        return false;
    }

    private boolean look(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: look");
        } else {
            output.println(currentRoom.getLongDescription());
        }
        return false;
    }

    private boolean quit(Command command) {
        if (command.hasSecondWord()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
