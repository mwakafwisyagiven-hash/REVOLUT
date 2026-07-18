package com.example.revolut;

public class Bank {
    public final String name;
    public final int nameResId;
    public final int drawableId;
    public final int colorId;

    // Constructor with String name
    public Bank(String name, int drawableId, int colorId) {
        this.name = name;
        this.nameResId = 0;
        this.drawableId = drawableId;
        this.colorId = colorId;
    }

    // Constructor with resource ID
    public Bank(int nameResId, int drawableId, int colorId) {
        this.name = null;
        this.nameResId = nameResId;
        this.drawableId = drawableId;
        this.colorId = colorId;
    }

    @Override
    public String toString() {
        return name != null ? name : "";
    }
}