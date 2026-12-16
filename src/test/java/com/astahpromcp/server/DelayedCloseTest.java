package com.astahpromcp.server;

import com.astahpromcp.tool.astah.pro.EdtSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class DelayedCloseTest {
    
    private static final int DELAY_MS = 200;
    
    private JOptionPane optionPane;
    private JButton first;
    private JButton second;
    private DelayedClose closer;
    
    @BeforeEach
    void setUp() throws Exception {
        EdtSupport.call(() -> {
            optionPane = new JOptionPane();
            first = new JButton("First");
            second = new JButton("Second");
            closer = new DelayedClose(optionPane, DELAY_MS);
            return null;
        });
    }
    
    @Test
    void choose_ok_setsTheAnswerOnlyOnceTheDelayHasPassed() throws Exception {
        CountDownLatch answered = awaitAnswer();
        
        long start = System.nanoTime();
        // The value is read in the same task as the answer, so the delay cannot have passed yet.
        Object valueRightAfterAnswer = EdtSupport.call(() -> {
            closer.choose(first);
            return optionPane.getValue();
        });
        
        assertSame(JOptionPane.UNINITIALIZED_VALUE, valueRightAfterAnswer);
        assertTrue(answered.await(5, TimeUnit.SECONDS));
        assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) >= DELAY_MS);
        assertSame(first, EdtSupport.call(optionPane::getValue));
    }
    
    @Test
    void choose_ng_ignoresEveryAnswerAfterTheFirst() throws Exception {
        CountDownLatch answered = awaitAnswer();
        
        EdtSupport.call(() -> {
            closer.choose(first);
            closer.choose(second);
            return null;
        });
        
        assertTrue(answered.await(5, TimeUnit.SECONDS));
        assertSame(first, EdtSupport.call(optionPane::getValue));
    }
    
    // Counts down when the value of the pane is set to an answer
    private CountDownLatch awaitAnswer() {
        CountDownLatch latch = new CountDownLatch(1);
        optionPane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, event -> {
            if (event.getNewValue() instanceof JButton) {
                latch.countDown();
            }
        });
        return latch;
    }
}
