package com.astahpromcp.tool.astah.pro;

import com.astahpromcp.tool.ResponseSupport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class CallModelChangesTest {
    
    private static final String ERROR_TEXT = "Exception @tool=dummy_tool: failure";
    
    private static String textOf(McpSchema.CallToolResult result) {
        return ((McpSchema.TextContent) result.content().get(0)).text();
    }
    
    @Test
    void annotate_ok_leavesTheErrorOfACallThatRecordedNothingAsItIs() {
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            assertSame(error, scope.annotate(error));
        }
    }
    
    @Test
    void annotate_ok_putsTheNoticeInFrontOfTheTextOfTheError() {
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        
        McpSchema.CallToolResult annotated;
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            CallModelChanges.recordCommit(null);
            annotated = scope.annotate(error);
        }
        
        assertTrue(annotated.isError(), "It stays an error");
        assertEquals(1, annotated.content().size(), "The error stays one text");
        assertEquals("This call may have changed the model, because an edit it made was committed before it failed. Check the model before repeating the call.\n" + ERROR_TEXT,
                textOf(annotated));
    }
    
    @Test
    void annotate_ok_leavesASuccessAsItIs() {
        McpSchema.CallToolResult success = ResponseSupport.success(Map.of("ok", true));
        
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            CallModelChanges.recordCommit(null);
            assertSame(success, scope.annotate(success), "Only an error needs saying that the model may have changed");
        }
    }
    
    @Test
    void annotate_ok_keepsTheRestOfTheContentsAndTheStructuredContent() {
        McpSchema.TextContent second = McpSchema.TextContent.builder("second").build();
        McpSchema.CallToolResult error = McpSchema.CallToolResult.builder()
                .content(List.of(McpSchema.TextContent.builder(ERROR_TEXT).build(), second))
                .isError(true)
                .structuredContent(Map.of("detail", "kept"))
                .build();
        
        McpSchema.CallToolResult annotated;
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            CallModelChanges.recordUnconfirmedRollback();
            annotated = scope.annotate(error);
        }
        
        assertEquals(2, annotated.content().size());
        assertTrue(textOf(annotated).endsWith("\n" + ERROR_TEXT), textOf(annotated));
        assertSame(second, annotated.content().get(1));
        assertEquals(Map.of("detail", "kept"), annotated.structuredContent());
    }
    
    @Test
    void annotate_ok_addsTheNoticeAsATextWhenTheErrorStartsWithSomethingElse() {
        McpSchema.ImageContent image = McpSchema.ImageContent.builder("AAAA", "image/png").build();
        McpSchema.CallToolResult error = McpSchema.CallToolResult.builder()
                .content(List.of(image))
                .isError(true)
                .build();
        
        McpSchema.CallToolResult annotated;
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            CallModelChanges.recordCommit(null);
            annotated = scope.annotate(error);
        }
        
        assertEquals(2, annotated.content().size());
        assertTrue(textOf(annotated).startsWith("This call may have changed the model"), textOf(annotated));
        assertSame(image, annotated.content().get(1));
    }
    
    @Test
    void annotate_ok_namesBothCausesWhenACommitAndAnUnconfirmedRollbackWereRecorded() {
        McpSchema.CallToolResult annotated;
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            CallModelChanges.recordCommit(null);
            CallModelChanges.recordUnconfirmedRollback();
            annotated = scope.annotate(ResponseSupport.error(ERROR_TEXT));
        }
        
        assertTrue(textOf(annotated).startsWith("This call may have changed the model, because an edit it made was committed before it failed, and the rollback of another could not be confirmed."),
                textOf(annotated));
    }
    
    // The thread goes on to run other calls, so what one call recorded must be gone once it is closed.
    @Test
    void open_ok_startsEveryCallWithoutWhatAnEarlierCallRecorded() {
        try (CallModelChanges.Scope earlier = CallModelChanges.open()) {
            CallModelChanges.recordCommit(null);
        }
        
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        try (CallModelChanges.Scope later = CallModelChanges.open()) {
            assertSame(error, later.annotate(error));
        }
    }
    
    @Test
    void recordCommit_ok_recordsNothingWithoutAnOpenRecord() {
        assertDoesNotThrow(() -> CallModelChanges.recordCommit(null));
        assertDoesNotThrow(CallModelChanges::recordUnconfirmedRollback);
        
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            assertSame(error, scope.annotate(error), "What happened outside any call belongs to no call");
        }
    }
    
    // A call made inside another changed the model on the outer call's behalf as well.
    @Test
    void close_ok_handsWhatAnInnerCallRecordedOnToTheOuterCall() {
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        
        try (CallModelChanges.Scope outer = CallModelChanges.open()) {
            try (CallModelChanges.Scope inner = CallModelChanges.open()) {
                CallModelChanges.recordCommit(null);
            }
            assertNotSame(error, outer.annotate(error));
        }
    }
    
    // Recording belongs to the thread of the call: another thread, such as the runner of an mcp tool script, has no record open.
    @Test
    void recordCommit_ok_recordsNothingFromAnotherThread() throws Exception {
        McpSchema.CallToolResult error = ResponseSupport.error(ERROR_TEXT);
        
        try (CallModelChanges.Scope scope = CallModelChanges.open()) {
            Thread other = new Thread(() -> CallModelChanges.recordCommit(null));
            other.start();
            other.join();
            
            assertSame(error, scope.annotate(error));
        }
    }
}
