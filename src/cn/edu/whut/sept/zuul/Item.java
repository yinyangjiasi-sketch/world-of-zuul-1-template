package cn.edu.whut.sept.zuul;

import java.util.Objects;

/** 可以用单个命令参数指定的物品。 */
public final class Item {
    private final String name;
    private final String description;
    private final int weight;

    /**
     * 创建物品。
     * @param name 输入命令时使用的单词
     * @param description 玩家查看时显示的描述
     * @param weight 以游戏重量单位计的正整数
     */
    public Item(String name, String description, int weight) {
        this.name = Objects.requireNonNull(name);
        this.description = Objects.requireNonNull(description);
        if (!name.matches("\\S+") || weight <= 0) {
            throw new IllegalArgumentException("An item needs a one-word name and a positive weight.");
        }
        this.weight = weight;
    }

    /** @return 命令使用的物品名 */
    public String getName() {
        return name;
    }

    /** @return 物品重量 */
    public int getWeight() {
        return weight;
    }

    /** @return 玩家看到的物品名称、重量和说明 */
    @Override
    public String toString() {
        return name + " (" + weight + "): " + description;
    }
}
