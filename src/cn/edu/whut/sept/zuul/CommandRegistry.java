package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** 保存命令词及其处理逻辑，并按注册顺序生成帮助列表。 */
final class CommandRegistry {
    private final Map<String, Predicate<Command>> handlers = new LinkedHashMap<>();

    /**
     * 注册一条命令。
     * @param word 玩家输入的命令词
     * @param handler 执行命令，返回是否结束游戏
     */
    void register(String word, Predicate<Command> handler) {
        handlers.put(word, handler);
    }

    /**
     * 查询命令词是否已注册。
     * @param word 待检查的命令词，可以为空
     * @return 命令词已注册时为 true
     */
    boolean contains(String word) {
        return handlers.containsKey(word);
    }

    /**
     * 查找命令的处理逻辑。
     * @param word 命令词
     * @return 对应处理器，未知命令返回 null
     */
    Predicate<Command> find(String word) {
        return handlers.get(word);
    }

    /** @return 以两个空格分隔的命令词列表 */
    String commandList() {
        return String.join("  ", handlers.keySet());
    }
}
