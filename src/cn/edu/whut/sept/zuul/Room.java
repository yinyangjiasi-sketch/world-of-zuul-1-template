package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.Map;

/** 保存房间描述及其各个方向的出口。 */
public class Room {
    private final String description;
    private final Map<String, Room> exits = new HashMap<>();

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

    /** @return 位置说明与可用方向 */
    public String getLongDescription() {
        return "You are " + description + ".\n" + getExitString();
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
