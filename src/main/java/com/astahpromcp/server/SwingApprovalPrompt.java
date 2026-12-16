package com.astahpromcp.server;

import com.astahpromcp.config.McpServerConfig;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

// Asks the user with a modal dialog on the event dispatch thread
@Slf4j
final class SwingApprovalPrompt implements ApprovalPrompt {
    
    // Gap between the dialog and the edges of the screen's work area
    private static final int SCREEN_MARGIN = 48;
    
    private final BooleanSupplier headless;
    
    // For production
    SwingApprovalPrompt() {
        this(GraphicsEnvironment::isHeadless);
    }
    
    // For testing
    SwingApprovalPrompt(BooleanSupplier headless) {
        this.headless = headless;
    }
    
    @Override
    public boolean ask(ApprovalRequest request) throws InterruptedException {
        if (headless.getAsBoolean()) {
            log.warn("Headless environment detected. Rejecting connection from {} to port {}.", request.clientAddress(), request.localPort());
            return false;
        }
        
        AtomicBoolean approved = new AtomicBoolean(false);
        String message = buildDialogMessage(request);
        try {
            runOnEdtBlocking(() -> showApprovalDialog(message, approved));
            
        } catch (InvocationTargetException e) {
            log.error("Failed to display approval dialog", e.getCause());
            return false;
        }
        return approved.get();
    }
    
    // Build the dialog message
    static String buildDialogMessage(ApprovalRequest request) {
        return "Connection request received from MCP client." + "\n" +
                "\n" +
                "Client address: " + request.remoteAddress() + "\n" +
                "Client host: " + request.remoteHost() + "\n" +
                "Client port: " + request.remotePort() + "\n" +
                "Server port: " + request.localPort() + "\n" +
                "User-Agent: " + request.userAgent() + "\n";
    }
    
    private static void runOnEdtBlocking(Runnable task) throws InvocationTargetException, InterruptedException {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeAndWait(task);
        }
    }
    
    private static void showApprovalDialog(String message, AtomicBoolean approved) {
        ApprovalPane pane = ApprovalPane.of(message, McpServerConfig.APPROVAL_DIALOG_CLOSE_DELAY_MS);
        
        Frame tempOwner = null;
        JDialog dialog = null;
        try {
            // Place the dialog at the top left rather than the center
            Point location = topLeftOfPrimaryScreen();
            
            // Simple approach: create a temporary invisible owner and set DOCUMENT_MODAL
            tempOwner = new Frame();
            tempOwner.setUndecorated(true);
            tempOwner.setType(Window.Type.UTILITY);
            tempOwner.setAlwaysOnTop(true);
            tempOwner.setLocation(location);    // Keep the owner on the same screen as the dialog
            tempOwner.setVisible(true);
            
            dialog = pane.optionPane().createDialog(tempOwner, "MCP Connection Request");
            dialog.setLocation(location);       // createDialog centers the dialog on its owner, so the location is set after it.
            dialog.setModalityType(Dialog.ModalityType.DOCUMENT_MODAL);
            dialog.setAlwaysOnTop(true);
            // The close button of the window also goes through the delay, so only the delay closes the dialog.
            dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            dialog.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent event) {
                    pane.closer().choose(pane.cancelButton());
                }
            });
            
            dialog.setVisible(true);
            
            approved.set(pane.approved());
            
        } finally {
            if (dialog != null) {
                dialog.dispose();
            }
            if (tempOwner != null) {
                tempOwner.dispose();
            }
        }
    }
    
    // The option pane of the approval dialog
    record ApprovalPane(
        JOptionPane optionPane,
        JButton connectButton,
        JButton cancelButton,
        DelayedClose closer
    ) {
        static ApprovalPane of(String message, int closeDelayMillis) {
            // JOptionPane closes the dialog at once when a button it made is pressed, but leaves buttons handed to it as components to the caller.
            JButton connectButton = new JButton("Connect");
            JButton cancelButton = new JButton("Cancel");
            
            // Create a JOptionPane that keeps the dialog on top
            JOptionPane optionPane = new JOptionPane(message,
                    JOptionPane.INFORMATION_MESSAGE,
                    JOptionPane.DEFAULT_OPTION,
                    null,
                    new Object[] { connectButton, cancelButton },
                    connectButton);
            
            DelayedClose closer = new DelayedClose(optionPane, closeDelayMillis);
            connectButton.addActionListener(event -> closer.choose(connectButton));
            cancelButton.addActionListener(event -> closer.choose(cancelButton));
            
            // JOptionPane binds Esc to the action "close", which would close the dialog at once.
            optionPane.getActionMap().put("close", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    closer.choose(cancelButton);
                }
            });
            return new ApprovalPane(optionPane, connectButton, cancelButton, closer);
        }
        
        boolean approved() {
            return optionPane.getValue() == connectButton;
        }
    }
    
    // Top-left corner of the primary screen's work area, which excludes the taskbar
    private static Point topLeftOfPrimaryScreen() {
        GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration();
        return topLeftOf(gc.getBounds(), Toolkit.getDefaultToolkit().getScreenInsets(gc), SCREEN_MARGIN);
    }
    
    // Top-left corner of the screen inside its insets and the margin
    static Point topLeftOf(Rectangle screenBounds, Insets screenInsets, int margin) {
        return new Point(screenBounds.x + screenInsets.left + margin,
                screenBounds.y + screenInsets.top + margin);
    }
}
