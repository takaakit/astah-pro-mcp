package com.astahpromcp.tool.astah.pro;

import com.astahpromcp.tool.ResponseSupport;
import com.change_vision.jude.api.inf.editor.ITransactionManager;
import com.change_vision.jude.api.inf.model.IClass;
import com.change_vision.jude.api.inf.presentation.INodePresentation;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class TransactionSupportTest {
    
    // Fake transaction manager that tracks the transaction state and call counts.
    private static class FakeTransactionManager implements ITransactionManager {
        
        private boolean inTransaction;
        private int beginCount;
        private int endCount;
        private int abortCount;
        private boolean failOnAbort;
        private boolean failOnEnd;
        private boolean closeOnFailedEnd;
        
        @Override
        public void beginTransaction() {
            inTransaction = true;
            beginCount++;
        }
        
        @Override
        public void endTransaction() {
            if (failOnEnd) {
                if (closeOnFailedEnd) {
                    inTransaction = false;
                }
                throw new IllegalStateException("commit failure");
            }
            inTransaction = false;
            endCount++;
        }
        
        @Override
        public void abortTransaction() {
            if (failOnAbort) {
                throw new IllegalStateException("abort failure");
            }
            inTransaction = false;
            abortCount++;
        }
        
        @Override
        public boolean isInTransaction() {
            return inTransaction;
        }
    }
    
    @Test
    void call_ok_commitsAndReturnsResult() throws Exception {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        String result = support.call(() -> "done");
        
        assertEquals("done", result);
        assertEquals(1, manager.beginCount, "Transaction should be started once");
        assertEquals(1, manager.endCount, "Transaction should be committed once");
        assertEquals(0, manager.abortCount, "Transaction should not be aborted on success");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void call_ng_abortsWhenActionThrowsException() {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        Exception thrown = assertThrows(IllegalArgumentException.class,
                () -> support.call(() -> {
                    throw new IllegalArgumentException("action failure");
                }));
        
        assertEquals("action failure", thrown.getMessage(), "The action's exception should propagate as is");
        assertEquals(0, manager.endCount, "Transaction should not be committed on failure");
        assertEquals(1, manager.abortCount, "Transaction should be aborted on failure");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void call_ng_abortsWhenActionThrowsError() {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        Error thrown = assertThrows(StackOverflowError.class,
                () -> support.call(() -> {
                    throw new StackOverflowError("action error");
                }));
        
        assertEquals("action error", thrown.getMessage(), "The action's error should propagate as is");
        assertEquals(0, manager.endCount, "Transaction should not be committed on failure");
        assertEquals(1, manager.abortCount, "Transaction should be aborted even when an Error is thrown");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void call_ng_doesNotMaskOriginalFailureWhenAbortFails() {
        FakeTransactionManager manager = new FakeTransactionManager();
        manager.failOnAbort = true;
        TransactionSupport support = new TransactionSupport(manager);
        
        Exception thrown = assertThrows(IllegalArgumentException.class,
                () -> support.call(() -> {
                    throw new IllegalArgumentException("action failure");
                }));
        
        assertEquals("action failure", thrown.getMessage(),
                "The action's exception should propagate even when the abort itself fails");
    }
    
    @Test
    void run_ok_commitsOnSuccess() throws Exception {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        support.run(() -> {
        });
        
        assertEquals(1, manager.beginCount, "Transaction should be started once");
        assertEquals(1, manager.endCount, "Transaction should be committed once");
        assertEquals(0, manager.abortCount, "Transaction should not be aborted on success");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void run_ng_abortsWhenCommandThrowsException() {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        Exception thrown = assertThrows(IllegalArgumentException.class,
                () -> support.run(() -> {
                    throw new IllegalArgumentException("command failure");
                }));
        
        assertEquals("command failure", thrown.getMessage(), "The command's exception should propagate as is");
        assertEquals(0, manager.endCount, "Transaction should not be committed on failure");
        assertEquals(1, manager.abortCount, "Transaction should be aborted on failure");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void run_ng_abortsWhenCommandThrowsError() {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        Error thrown = assertThrows(StackOverflowError.class,
                () -> support.run(() -> {
                    throw new StackOverflowError("command error");
                }));
        
        assertEquals("command error", thrown.getMessage(), "The command's error should propagate as is");
        assertEquals(0, manager.endCount, "Transaction should not be committed on failure");
        assertEquals(1, manager.abortCount, "Transaction should be aborted even when an Error is thrown");
        assertFalse(manager.isInTransaction(), "No transaction should be left open");
    }
    
    @Test
    void call_ok_opensTheSharedTransactionLazilyOnFirstUse() throws Exception {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        FakeTransactionBoundary shared = new FakeTransactionBoundary();
        
        String result;
        TransactionSupport.shareOnThisThread(shared);
        try {
            assertEquals(0, shared.beginCount(), "Sharing it is not opening it");
            result = support.call(() -> "done");
        } finally {
            TransactionSupport.stopSharingOnThisThread();
        }
        
        assertEquals("done", result, "The action should still run");
        assertEquals(1, shared.beginCount(), "The first call opens the shared transaction");
        assertTrue(shared.isInTransaction(), "Committing it is the caller's decision, not this one's");
        assertEquals(0, manager.beginCount, "This call must not also open its own transaction");
    }
    
    @Test
    void call_ok_doesNotReopenAnAlreadyOpenSharedTransaction() throws Exception {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        FakeTransactionBoundary shared = new FakeTransactionBoundary();
        
        TransactionSupport.shareOnThisThread(shared);
        try {
            support.call(() -> "first");
            support.call(() -> "second");
        } finally {
            TransactionSupport.stopSharingOnThisThread();
        }
        
        assertEquals(1, shared.beginCount(), "A second call joins the transaction the first one opened");
    }
    
    @Test
    void call_ng_doesNotAbortTheSharedTransactionOnFailure() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        FakeTransactionBoundary shared = new FakeTransactionBoundary();
        
        Exception thrown;
        TransactionSupport.shareOnThisThread(shared);
        try {
            thrown = assertThrows(IllegalArgumentException.class,
                    () -> support.call(() -> {
                        throw new IllegalArgumentException("action failure");
                    }));
        } finally {
            TransactionSupport.stopSharingOnThisThread();
        }
        
        assertEquals("action failure", thrown.getMessage(), "The action's exception should propagate as is");
        assertTrue(shared.isInTransaction(),
                "The caller decides what a failure means for the whole run it has open");
    }
    
    @Test
    void call_ng_wrapsAFailureToOpenTheSharedTransactionWithAClearMessage() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        TransactionBoundary shared = new FakeTransactionBoundary() {
            @Override
            public void begin() {
                throw new IllegalStateException("someone else holds the transaction");
            }
        };
        
        TransactionSupport.shareOnThisThread(shared);
        try {
            Exception thrown = assertThrows(IllegalStateException.class, () -> support.call(() -> "done"));
            assertTrue(thrown.getMessage().contains("Retry shortly"), thrown.getMessage());
        } finally {
            TransactionSupport.stopSharingOnThisThread();
        }
    }
    
    @Test
    void call_ok_managesItsOwnTransactionAgainOnceSharingStops() throws Exception {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        TransactionSupport.shareOnThisThread(new FakeTransactionBoundary());
        TransactionSupport.stopSharingOnThisThread();
        support.call(() -> "done");
        
        assertEquals(1, manager.beginCount, "Transaction should be started once");
        assertEquals(1, manager.endCount, "Transaction should be committed once");
    }
    
    // Sharing is thread-local: a run turns it on for its own thread only, so a tool call arriving on any other thread still gets its own transaction.
    @Test
    void call_ok_leavesOtherThreadsManagingTheirOwnTransactions() throws Exception {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        TransactionSupport.shareOnThisThread(new FakeTransactionBoundary());
        try {
            AtomicReference<Throwable> failure = new AtomicReference<>();
            Thread other = new Thread(() -> {
                try {
                    support.call(() -> "done");
                } catch (Throwable t) {
                    failure.set(t);
                }
            });
            other.start();
            other.join();
            
            assertNull(failure.get(), "The other thread should have run the action");
            assertEquals(1, manager.beginCount, "The other thread opens its own transaction");
            assertEquals(1, manager.endCount, "The other thread commits its own transaction");
            
        } finally {
            TransactionSupport.stopSharingOnThisThread();
        }
    }
    
    @FunctionalInterface
    private interface Work {
        void run() throws Exception;
    }
    
    // The text the error of a call that did the given work starts with, or null when that error is left as it is
    private static String errorNoticeAfter(Work work) {
        McpSchema.CallToolResult error = ResponseSupport.error("Exception @tool=dummy_tool: failure");
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            try {
                work.run();
            } catch (Exception expected) {
                // The failure is what the error reports; what is asked here is what the error says besides
            }
            McpSchema.CallToolResult annotated = scope.annotate(error);
            return annotated == error ? null : ((McpSchema.TextContent) annotated.content().get(0)).text();
        }
    }
    
    @Test
    void call_ok_recordsTheCommitWithTheIdOfTheElementTheEditReturned() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        IClass created = mock(IClass.class);
        when(created.getId()).thenReturn("class-id");
        
        String notice = errorNoticeAfter(() -> support.call(() -> created));
        
        assertNotNull(notice, "An error after the commit must say the model may have changed");
        assertTrue(notice.contains("was committed"), notice);
        assertTrue(notice.contains("with ID class-id."), notice);
    }
    
    @Test
    void call_ok_recordsTheCommitWithTheIdOfThePresentationTheEditReturned() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        INodePresentation created = mock(INodePresentation.class);
        when(created.getID()).thenReturn("presentation-id");
        
        String notice = errorNoticeAfter(() -> support.call(() -> created));
        
        assertNotNull(notice);
        assertTrue(notice.contains("with ID presentation-id."), notice);
    }
    
    @Test
    void run_ok_recordsTheCommitOfAnEditThatReturnsNothing() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        
        String notice = errorNoticeAfter(() -> support.run(() -> { }));
        
        assertNotNull(notice);
        assertTrue(notice.contains("was committed"), notice);
        assertFalse(notice.contains("ID"), "There is no ID to name: " + notice);
    }
    
    @Test
    void call_ok_returnsTheResultWhenItsIdCannotBeRead() throws Exception {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        IClass created = mock(IClass.class);
        when(created.getId()).thenThrow(new IllegalStateException("id unreadable"));
        
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            assertSame(created, support.call(() -> created));
            String text = ((McpSchema.TextContent) scope.annotate(ResponseSupport.error("failure")).content().get(0)).text();
            assertTrue(text.contains("was committed"), text);
            assertFalse(text.contains("ID"), text);
        }
    }
    
    @Test
    void call_ng_recordsNothingWhenTheRollbackIsConfirmed() {
        FakeTransactionManager manager = new FakeTransactionManager();
        TransactionSupport support = new TransactionSupport(manager);
        
        String notice = errorNoticeAfter(() -> support.call(() -> {
            throw new IllegalArgumentException("action failure");
        }));
        
        assertNull(notice, "A failure that was rolled back changed nothing: " + notice);
        assertEquals(1, manager.abortCount);
    }
    
    @Test
    void call_ng_recordsAnUnconfirmedRollbackWhenTheAbortFails() {
        FakeTransactionManager manager = new FakeTransactionManager();
        manager.failOnAbort = true;
        TransactionSupport support = new TransactionSupport(manager);
        
        String notice = errorNoticeAfter(() -> support.call(() -> {
            throw new IllegalArgumentException("action failure");
        }));
        
        assertNotNull(notice);
        assertTrue(notice.contains("could not be confirmed"), notice);
    }
    
    @Test
    void call_ng_recordsNothingWhenAFailedCommitIsRolledBack() {
        FakeTransactionManager manager = new FakeTransactionManager();
        manager.failOnEnd = true;
        TransactionSupport support = new TransactionSupport(manager);
        
        String notice = errorNoticeAfter(() -> support.call(() -> "done"));
        
        assertNull(notice, "A refused commit that was aborted kept nothing: " + notice);
        assertEquals(1, manager.abortCount);
    }
    
    @Test
    void call_ng_recordsAnUnconfirmedRollbackWhenAFailedCommitLeavesNothingToAbort() {
        FakeTransactionManager manager = new FakeTransactionManager();
        manager.failOnEnd = true;
        manager.closeOnFailedEnd = true;
        TransactionSupport support = new TransactionSupport(manager);
        
        String notice = errorNoticeAfter(() -> support.call(() -> "done"));
        
        assertNotNull(notice);
        assertTrue(notice.contains("could not be confirmed"), notice);
        assertEquals(0, manager.abortCount);
    }
    
    @Test
    void call_ok_recordsNothingInASharedTransaction() {
        TransactionSupport support = new TransactionSupport(new FakeTransactionManager());
        
        String notice = errorNoticeAfter(() -> {
            TransactionSupport.shareOnThisThread(new FakeTransactionBoundary());
            try {
                support.call(() -> "done");
                support.call(() -> {
                    throw new IllegalArgumentException("action failure");
                });
            } finally {
                TransactionSupport.stopSharingOnThisThread();
            }
        });
        
        assertNull(notice, "A shared transaction is the run's to report: " + notice);
    }
}
