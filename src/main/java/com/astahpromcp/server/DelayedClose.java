package com.astahpromcp.server;

import javax.swing.*;

// Closes the dialog of a JOptionPane a fixed time after its first answer
final class DelayedClose {
    
    private final Timer timer;
    
    private JButton chosen;
    
    DelayedClose(JOptionPane optionPane, int delayMillis) {
        // Setting the value of the pane is what closes a dialog made by JOptionPane.createDialog.
        this.timer = new Timer(delayMillis, event -> optionPane.setValue(chosen));
        this.timer.setRepeats(false);
    }
    
    // Records the answer and closes the dialog once the delay has passed. Only the first call counts.
    void choose(JButton choice) {
        if (chosen != null) {
            return;
        }
        chosen = choice;
        timer.start();
    }
}
