package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 逐行读取输入并解析命令词及第一个参数。 */
public class Parser {
    private final CommandRegistry commands;
    private final Scanner reader;

    /**
     * 创建解析器。
     * @param commands 命令注册表
     * @param reader 游戏的输入来源
     */
    Parser(CommandRegistry commands, Scanner reader) {
        this.commands = commands;
        this.reader = reader;
    }

    /**
     * 从下一行读取命令词及最多两个参数。
     * @return 解析后的命令，输入结束时返回 null
     */
    public Command getCommand() {
        if (!reader.hasNextLine()) {
            return null;
        }
        try (Scanner tokenizer = new Scanner(reader.nextLine())) {
            String word = tokenizer.hasNext() ? tokenizer.next() : null;
            String argument = tokenizer.hasNext() ? tokenizer.next() : null;
            String secondArgument = tokenizer.hasNext() ? tokenizer.next() : null;
            return new Command(commands.contains(word) ? word : null, argument, secondArgument);
        }
    }
}
