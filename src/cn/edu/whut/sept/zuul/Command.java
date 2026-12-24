package cn.edu.whut.sept.zuul;

/** 表示玩家输入的命令词和一个可选参数。 */
public class Command {
    private final String commandWord;
    private final String secondWord;
    private final String thirdWord;

    /**
     * 保存解析后的命令。
     * @param commandWord 命令词，无法识别时为 null
     * @param secondWord 命令参数，缺省时为 null
     */
    public Command(String commandWord, String secondWord) {
        this(commandWord, secondWord, null);
    }

    /**
     * 保存解析后的命令和最多两个参数。
     * @param commandWord 命令词，无法识别时为 null
     * @param secondWord 第一个参数
     * @param thirdWord 第二个参数
     */
    public Command(String commandWord, String secondWord, String thirdWord) {
        this.commandWord = commandWord;
        this.secondWord = secondWord;
        this.thirdWord = thirdWord;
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

    /** @return 第二个参数，缺省时返回 null */
    public String getThirdWord() {
        return thirdWord;
    }

    /** @return 命令包含第二个参数时为 true */
    public boolean hasThirdWord() {
        return thirdWord != null;
    }
}
