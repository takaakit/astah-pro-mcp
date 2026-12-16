package com.astahpromcp.server;

import com.astahpromcp.tool.astah.pro.EdtSupport;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class SwingApprovalPromptTest {
    
    private static final int CLOSE_DELAY_MS = 200;
    
    @Test
    void buildDialogMessage_ok_namesTheClientPortAndTheServerPort() {
        // The plugin listens on one port per profile, so the dialog must say which of them the client reached, not only where the client came from.
        String message = SwingApprovalPrompt.buildDialogMessage(new ApprovalRequest("127.0.0.1", "localhost", 51325, 18888, "Test-Agent"));
        
        assertTrue(message.contains("127.0.0.1"), message);
        assertTrue(message.contains("localhost"), message);
        assertTrue(message.contains("51325"), message);
        assertTrue(message.contains("18888"), message);
        assertTrue(message.contains("Test-Agent"), message);
    }
    
    @Test
    void ask_ng_approvesNothingWhereNoDialogCanBeShown() throws Exception {
        SwingApprovalPrompt headless = new SwingApprovalPrompt(() -> true);
        
        assertFalse(headless.ask(new ApprovalRequest("127.0.0.1", "localhost", 51325, 18888, "Test-Agent")));
    }
    
    @Test
    void topLeftOf_ok_keepsTheMarginFromTheScreenCorner() {
        Point location = SwingApprovalPrompt.topLeftOf(new Rectangle(0, 0, 1920, 1080), new Insets(0, 0, 48, 0), 16);
        
        assertEquals(new Point(16, 16), location);
    }
    
    @Test
    void topLeftOf_ok_avoidsATaskbarAtTheTopOrTheLeft() {
        // A taskbar at the top or the left shrinks the work area from that side, so the dialog must not be placed under it.
        Point location = SwingApprovalPrompt.topLeftOf(new Rectangle(0, 0, 1920, 1080), new Insets(40, 48, 0, 0), 16);
        
        assertEquals(new Point(64, 56), location);
    }
    
    @Test
    void topLeftOf_ok_startsFromTheOriginOfTheScreen() {
        // A screen left of or above the primary screen has negative coordinates.
        Point location = SwingApprovalPrompt.topLeftOf(new Rectangle(-2560, -200, 2560, 1440), new Insets(0, 0, 0, 0), 16);
        
        assertEquals(new Point(-2544, -184), location);
    }
    
    @Test
    void of_ok_approvesOnlyOnceTheDelayHasPassedAfterConnect() throws Exception {
        SwingApprovalPrompt.ApprovalPane pane = EdtSupport.call(() -> SwingApprovalPrompt.ApprovalPane.of("Message", CLOSE_DELAY_MS));
        CountDownLatch answered = awaitAnswer(pane);
        
        // The value is read in the same task as the press, so the delay cannot have passed yet.
        Object valueRightAfterPress = EdtSupport.call(() -> {
            pane.connectButton().doClick(0);
            return pane.optionPane().getValue();
        });
        
        assertSame(JOptionPane.UNINITIALIZED_VALUE, valueRightAfterPress);
        assertTrue(answered.await(5, TimeUnit.SECONDS));
        assertTrue(EdtSupport.call(pane::approved));
    }
    
    @Test
    void of_ng_refusesOnceTheDelayHasPassedAfterCancel() throws Exception {
        SwingApprovalPrompt.ApprovalPane pane = EdtSupport.call(() -> SwingApprovalPrompt.ApprovalPane.of("Message", CLOSE_DELAY_MS));
        CountDownLatch answered = awaitAnswer(pane);
        
        Object valueRightAfterPress = EdtSupport.call(() -> {
            pane.cancelButton().doClick(0);
            return pane.optionPane().getValue();
        });
        
        assertSame(JOptionPane.UNINITIALIZED_VALUE, valueRightAfterPress);
        assertTrue(answered.await(5, TimeUnit.SECONDS));
        assertFalse(EdtSupport.call(pane::approved));
    }
    
    @Test
    void of_ng_refusesAfterTheDelayRatherThanAtOnceOnEsc() throws Exception {
        SwingApprovalPrompt.ApprovalPane pane = EdtSupport.call(() -> SwingApprovalPrompt.ApprovalPane.of("Message", CLOSE_DELAY_MS));
        CountDownLatch answered = awaitAnswer(pane);
        
        Object valueRightAfterEsc = EdtSupport.call(() -> {
            JOptionPane optionPane = pane.optionPane();
            Object key = optionPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            optionPane.getActionMap().get(key).actionPerformed(new ActionEvent(optionPane, ActionEvent.ACTION_PERFORMED, null));
            return optionPane.getValue();
        });
        
        assertSame(JOptionPane.UNINITIALIZED_VALUE, valueRightAfterEsc);
        assertTrue(answered.await(5, TimeUnit.SECONDS));
        assertFalse(EdtSupport.call(pane::approved));
    }
    
    // Counts down when the value of the pane is set to one of its buttons
    private static CountDownLatch awaitAnswer(SwingApprovalPrompt.ApprovalPane pane) {
        CountDownLatch latch = new CountDownLatch(1);
        pane.optionPane().addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, event -> {
            if (event.getNewValue() instanceof JButton) {
                latch.countDown();
            }
        });
        return latch;
    }
}
