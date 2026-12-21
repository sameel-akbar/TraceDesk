package com.tracedesk.model;

public class FoundItem extends Item {
    @Override
    public ItemType getType() {
        return ItemType.FOUND;
    }
}
