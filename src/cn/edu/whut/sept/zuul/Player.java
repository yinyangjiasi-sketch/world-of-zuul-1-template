package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/** 保存玩家位置、背包和负重上限。 */
public final class Player {
    private final String name;
    private int capacity;
    private final List<Item> inventory = new ArrayList<>();
    private Room currentRoom;

    /**
     * 创建具有指定负重上限的玩家。
     * @param startingRoom 起始房间
     * @param capacity 非负的重量上限
     */
    public Player(Room startingRoom, int capacity) {
        this("Player", startingRoom, capacity);
    }

    /**
     * 创建具有姓名和指定负重上限的玩家。
     * @param name 玩家姓名
     * @param startingRoom 起始房间
     * @param capacity 非负的重量上限
     */
    public Player(String name, Room startingRoom, int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative.");
        }
        this.name = Objects.requireNonNull(name);
        if (name.trim().isEmpty()) {
            throw new IllegalArgumentException("Player name cannot be empty.");
        }
        this.capacity = capacity;
        moveTo(startingRoom);
    }

    /** @return 玩家姓名 */
    public String getName() {
        return name;
    }

    /** @return 玩家当前所在房间 */
    public Room getCurrentRoom() {
        return currentRoom;
    }

    /**
     * 将玩家放在指定房间。
     * @param room 目的地
     */
    void moveTo(Room room) {
        currentRoom = Objects.requireNonNull(room);
    }

    /** @return 背包物品的只读视图 */
    public List<Item> getInventory() {
        return Collections.unmodifiableList(inventory);
    }

    /** @return 当前背包总重量 */
    public int getCarriedWeight() {
        return inventory.stream().mapToInt(Item::getWeight).sum();
    }

    /** @return 背包负重上限 */
    public int getCapacity() {
        return capacity;
    }

    /**
     * 尝试从当前房间拾取第一件匹配物品。
     * @param name 物品名
     * @return 拾取结果
     */
    TakeResult take(String name) {
        for (Item item : currentRoom.getItems()) {
            if (item.getName().equals(name)) {
                if (item.getWeight() > capacity - getCarriedWeight()) {
                    return TakeResult.OVER_CAPACITY;
                }
                currentRoom.removeItem(item);
                inventory.add(item);
                return TakeResult.TAKEN;
            }
        }
        return TakeResult.NOT_FOUND;
    }

    /**
     * 将背包中第一件匹配物品放回当前房间。
     * @param name 物品名
     * @return 已放下物品时为 true
     */
    boolean drop(String name) {
        Iterator<Item> items = inventory.iterator();
        while (items.hasNext()) {
            Item item = items.next();
            if (item.getName().equals(name)) {
                items.remove();
                currentRoom.addItem(item);
                return true;
            }
        }
        return false;
    }

    /** 将背包中的所有物品放回当前房间。
     * @return 丢弃的物品数量
     */
    int dropAll() {
        int dropped = inventory.size();
        for (Item item : new ArrayList<>(inventory)) {
            currentRoom.addItem(item);
        }
        inventory.clear();
        return dropped;
    }

    /**
     * 吃掉背包中的魔法饼干，增加负重上限。
     * @return 找到并吃掉饼干时为 true
     */
    boolean eatCookie() {
        Iterator<Item> items = inventory.iterator();
        while (items.hasNext()) {
            Item item = items.next();
            if (item.getName().equals("cookie")) {
                int increasedCapacity = Math.addExact(capacity, 5);
                items.remove();
                capacity = increasedCapacity;
                return true;
            }
        }
        return false;
    }

    /** 拾取成功、没有找到物品或超过负重上限。 */
    enum TakeResult {
        TAKEN, NOT_FOUND, OVER_CAPACITY
    }
}
