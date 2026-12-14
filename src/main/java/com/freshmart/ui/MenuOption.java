package com.freshmart.ui;

/** One numbered entry in a menu: the text shown and the action it runs. */
public final class MenuOption {

    private final String label;
    private final Runnable action;

    public MenuOption(String label, Runnable action) {
        this.label = label;
        this.action = action;
    }

    public String getLabel() { return label; }
    public Runnable getAction() { return action; }
}
