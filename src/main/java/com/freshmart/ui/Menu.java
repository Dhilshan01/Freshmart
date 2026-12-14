package com.freshmart.ui;

import com.freshmart.exception.FreshMartException;

import java.util.List;

/**
 * Template for every console menu (Template Method pattern).
 * {@link #run()} owns the loop: show title and options, read a choice,
 * run the action and report any business error. Subclasses only supply
 * the title and the options, so all menus look and behave the same.
 */
public abstract class Menu {

    protected final ConsoleIO io;
    private boolean exitRequested;

    protected Menu(ConsoleIO io) {
        this.io = io;
    }

    protected abstract String getTitle();

    /** Options are rebuilt on each loop so labels can show live data (e.g. cart size). */
    protected abstract List<MenuOption> getOptions();

    /** Text for option 0. */
    protected String getExitLabel() {
        return "Back";
    }

    /** Hook for extra lines under the title (e.g. "Logged in as ..."). */
    protected void showStatusLine() {
    }

    /** Hook to confirm leaving the menu; by default no confirmation is needed. */
    protected boolean confirmExit() {
        return true;
    }

    /** Lets an action close this menu, e.g. after a customer closes their account. */
    protected void requestExit() {
        exitRequested = true;
    }

    public void run() {
        exitRequested = false;
        while (!exitRequested) {
            io.printHeader(getTitle());
            showStatusLine();
            List<MenuOption> options = getOptions();
            for (int i = 0; i < options.size(); i++) {
                io.println(String.format("  [%d] %s", i + 1, options.get(i).getLabel()));
            }
            io.println("  [0] " + getExitLabel());
            io.println("  (Type X at any prompt to cancel the current task.)");

            int choice;
            try {
                choice = io.readInt("Choose an option", 0, options.size());
            } catch (InputCancelledException e) {
                continue;
            }
            if (choice == 0) {
                try {
                    if (confirmExit()) {
                        return;
                    }
                } catch (InputCancelledException e) {
                    io.info("Staying on this menu.");
                }
                continue;
            }
            try {
                options.get(choice - 1).getAction().run();
            } catch (InputCancelledException e) {
                io.info("Cancelled. Nothing was changed.");
            } catch (FreshMartException e) {
                io.error(e.getMessage());
            }
        }
    }
}
