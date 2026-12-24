package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Scanner;
import java.util.function.Predicate;

/**
 * 建立校园地图并运行文本冒险游戏的命令循环。
 * @author Michael Kölling and David J. Barnes
 */
public class Game {
    private static final int DEFAULT_CAPACITY = 10;
    private final CommandRegistry commands = new CommandRegistry();
    private final Parser parser;
    private final PrintStream output;
    private final Deque<Room> previousRooms = new ArrayDeque<>();
    private final Player player;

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
        player = new Player(createRooms(), DEFAULT_CAPACITY);
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::printHelp);
        commands.register("look", this::look);
        commands.register("back", this::back);
        commands.register("take", this::take);
        commands.register("drop", this::drop);
        commands.register("items", this::items);
        parser = new Parser(commands, input);
    }

    private Room createRooms() {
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
        return outside;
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
        output.println(player.getCurrentRoom().getLongDescription());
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
        Room nextRoom = player.getCurrentRoom().getExit(command.getSecondWord());
        if (nextRoom == null) {
            output.println("There is no door!");
        } else {
            previousRooms.push(player.getCurrentRoom());
            player.moveTo(nextRoom);
            output.println(player.getCurrentRoom().getLongDescription());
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
            player.moveTo(previous);
            output.println(player.getCurrentRoom().getLongDescription());
        }
        return false;
    }

    private boolean look(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: look");
        } else {
            output.println(player.getCurrentRoom().getLongDescription());
        }
        return false;
    }

    private boolean take(Command command) {
        if (!command.hasSecondWord()) {
            output.println("Usage: take <item>");
            return false;
        }
        String item = command.getSecondWord();
        switch (player.take(item)) {
            case TAKEN:
                output.println("Taken: " + item);
                break;
            case NOT_FOUND:
                output.println("No such item here: " + item);
                break;
            case OVER_CAPACITY:
                output.println("Too heavy: " + item);
                break;
        }
        return false;
    }

    private boolean drop(Command command) {
        if (!command.hasSecondWord()) {
            output.println("Usage: drop <item>");
            return false;
        }
        String item = command.getSecondWord();
        output.println(player.drop(item) ? "Dropped: " + item : "Not carrying: " + item);
        return false;
    }

    private boolean items(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: items");
            return false;
        }
        List<Item> roomItems = player.getCurrentRoom().getItems();
        long roomWeight = roomItems.stream().mapToLong(Item::getWeight).sum();
        printItems("Room items (total weight: " + roomWeight + ")", roomItems);
        printItems("Inventory (weight: " + player.getCarriedWeight() + "/" + player.getCapacity() + ")",
                player.getInventory());
        return false;
    }

    private void printItems(String heading, List<Item> items) {
        output.println(heading + ":");
        if (items.isEmpty()) {
            output.println("  none");
        }
        for (Item item : items) {
            output.println("- " + item);
        }
    }

    private boolean quit(Command command) {
        if (command.hasSecondWord()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
