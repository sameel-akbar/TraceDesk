package com.tracedesk.model;

public class LostItem extends Item {
    @Override
    public ItemType getType() {
        return ItemType.LOST;
    }
}
