package cn.edu.whut.sept.zuul;

/** 表示玩家输入的命令词和一个可选参数。 */
public class Command {
    private final String commandWord;
    private final String secondWord;

    /**
     * 保存解析后的命令。
     * @param commandWord 命令词，无法识别时为 null
     * @param secondWord 命令参数，缺省时为 null
     */
    public Command(String commandWord, String secondWord) {
        this.commandWord = commandWord;
        this.secondWord = secondWord;
    }

    /** @return 命令词，无法识别时返回 null */
    public String getCommandWord() {
        return commandWord;
    }

    /** @return 命令参数，缺省时返回 null */
    public String getSecondWord() {
        return secondWord;
    }

    /** @return 命令词无法识别时为 true */
    public boolean isUnknown() {
        return commandWord == null;
    }

    /** @return 输入包含参数时为 true */
    public boolean hasSecondWord() {
        return secondWord != null;
    }
}
