package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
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
    private final Random random;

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
        this(input, output, new Random());
    }

    /**
     * 使用指定随机源创建游戏，便于复现随机物品放置。
     * @param input 玩家命令来源
     * @param output 游戏消息的输出位置
     * @param random 地图物品放置使用的随机源
     */
    Game(Scanner input, PrintStream output, Random random) {
        this.output = output;
        this.random = random;
        player = new Player(createRooms(), DEFAULT_CAPACITY);
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::printHelp);
        commands.register("look", this::look);
        commands.register("back", this::back);
        commands.register("take", this::take);
        commands.register("drop", this::drop);
        commands.register("items", this::items);
        commands.register("eat", this::eat);
        parser = new Parser(commands, input);
    }

    /**
     * 创建五个相连的房间并放置初始物品。
     * @return 玩家开始游戏时所在的房间
     */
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
        Room[] rooms = {outside, theater, pub, office};
        rooms[random.nextInt(rooms.length)].addItem(
                new Item("cookie", "A magic cookie that increases carrying capacity", 1));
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

    /** 显示欢迎信息和玩家所在房间的初始描述。 */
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

    /**
     * 输出游戏提示和所有已注册的命令。
     * @param command 已解析的帮助命令
     * @return 始终为 false，帮助命令不会结束游戏
     */
    private boolean printHelp(Command command) {
        output.println("You are lost. You are alone. You wander");
        output.println("around at the university.");
        output.println();
        output.println("Your command words are:");
        output.println(commands.commandList());
        return false;
    }

    /**
     * 沿指定出口移动，并把成功移动前的房间保存为返回位置。
     * @param command 包含方向参数的移动命令
     * @return 始终为 false，移动不会结束游戏
     */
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

    /**
     * 返回最近一次成功移动前所在的房间。
     * @param command 不应包含参数的返回命令
     * @return 始终为 false，返回房间不会结束游戏
     */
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

    /**
     * 显示当前房间描述、出口和物品。
     * @param command 不应包含参数的查看命令
     * @return 始终为 false，查看不会结束游戏
     */
    private boolean look(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: look");
        } else {
            output.println(player.getCurrentRoom().getLongDescription());
        }
        return false;
    }

    /**
     * 尝试拾取当前房间内指定物品。
     * @param command 包含物品名的拾取命令
     * @return 始终为 false，拾取不会结束游戏
     */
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

    /**
     * 把背包内指定物品放在当前房间。
     * @param command 包含物品名的丢弃命令
     * @return 始终为 false，丢弃不会结束游戏
     */
    private boolean drop(Command command) {
        if (!command.hasSecondWord()) {
            output.println("Usage: drop <item>");
            return false;
        }
        if (command.hasThirdWord()) {
            output.println("Usage: drop <item|all>");
            return false;
        }
        String item = command.getSecondWord();
        if ("all".equals(item)) {
            int count = player.dropAll();
            output.println(count == 0 ? "Nothing to drop." : "Dropped all " + count + " item(s).");
            return false;
        }
        output.println(player.drop(item) ? "Dropped: " + item : "Not carrying: " + item);
        return false;
    }

    /** 吃掉背包中的魔法饼干并提升负重上限。
     * @param command 形式为 eat cookie 的命令
     * @return 始终为 false，进食不会结束游戏
     */
    private boolean eat(Command command) {
        if (!"cookie".equals(command.getSecondWord()) || command.hasThirdWord()) {
            output.println("Usage: eat cookie");
        } else if (player.eatCookie()) {
            output.println("You ate the magic cookie. Carrying capacity increased to " + player.getCapacity() + ".");
        } else {
            output.println("You are not carrying a magic cookie.");
        }
        return false;
    }

    /**
     * 显示当前房间和背包中的物品及其总重量。
     * @param command 不应包含参数的物品清单命令
     * @return 始终为 false，查看清单不会结束游戏
     */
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

    /**
     * 输出物品清单标题和各项物品。
     * @param heading 清单标题，包含对应总重量
     * @param items 要显示的物品
     */
    private void printItems(String heading, List<Item> items) {
        output.println(heading + ":");
        if (items.isEmpty()) {
            output.println("  none");
        }
        for (Item item : items) {
            output.println("- " + item);
        }
    }

    /**
     * 检查退出命令参数并确定是否结束游戏。
     * @param command 已解析的退出命令
     * @return 命令没有多余参数时为 true
     */
    private boolean quit(Command command) {
        if (command.hasSecondWord()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
