package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/** 保存玩家位置、背包和负重上限。 */
public final class Player {
    private final int capacity;
    private final List<Item> inventory = new ArrayList<>();
    private Room currentRoom;

    /**
     * 创建具有指定负重上限的玩家。
     * @param startingRoom 起始房间
     * @param capacity 非负的重量上限
     */
    public Player(Room startingRoom, int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative.");
        }
        this.capacity = capacity;
        moveTo(startingRoom);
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

    /** 拾取成功、没有找到物品或超过负重上限。 */
    enum TakeResult {
        TAKEN, NOT_FOUND, OVER_CAPACITY
    }
}
