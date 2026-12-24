package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 保存房间描述、各个方向的出口和房间里的物品。 */
public class Room {
    private final String description;
    private final Map<String, Room> exits = new HashMap<>();
    private final List<Item> items = new ArrayList<>();

    /**
     * 创建一个房间。
     * @param description 与房间位置有关的简短说明
     */
    public Room(String description) {
        this.description = description;
    }

    /**
     * 设置指定方向的出口。
     * @param direction 方向词
     * @param neighbor 此方向通往的房间
     */
    public void setExit(String direction, Room neighbor) {
        exits.put(direction, neighbor);
    }

    /** @return 房间位置的简短说明 */
    public String getShortDescription() {
        return description;
    }

    /**
     * 将物品放入房间。
     * @param item 要放入的物品
     */
    public void addItem(Item item) {
        items.add(Objects.requireNonNull(item));
    }

    /**
     * 从房间移除指定物品实例。
     * @param item 已在房间中的物品
     */
    void removeItem(Item item) {
        items.remove(item);
    }

    /** @return 按放置顺序排列的只读物品视图 */
    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** @return 位置说明、可用方向和房间物品 */
    public String getLongDescription() {
        StringBuilder result = new StringBuilder("You are ").append(description)
                .append(".\n").append(getExitString()).append("\nItems here:");
        if (items.isEmpty()) {
            result.append(" none");
        }
        for (Item item : items) {
            result.append("\n- ").append(item);
        }
        return result.toString();
    }

    private String getExitString() {
        StringBuilder result = new StringBuilder("Exits:");
        for (String exit : exits.keySet()) {
            result.append(' ').append(exit);
        }
        return result.toString();
    }

    /**
     * 查询指定方向的相邻房间。
     * @param direction 方向词
     * @return 相邻房间，没有出口时返回 null
     */
    public Room getExit(String direction) {
        return exits.get(direction);
    }
}
