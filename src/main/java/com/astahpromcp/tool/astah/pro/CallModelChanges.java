package com.astahpromcp.tool.astah.pro;

import com.change_vision.jude.api.inf.model.IElement;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// What one directly called tool may have left in the model, so that its error response can say so.
// A direct call that fails has changed nothing, unless an edit it made was committed before the failure, or the rollback of an
// edit could not be confirmed. Only those two are recorded, and only the error response of the call that recorded them says so.
@Slf4j
final class CallModelChanges {
    
    private static final ThreadLocal<CallModelChanges> CURRENT = new ThreadLocal<>();
    
    private boolean committed;
    private boolean rollbackUnconfirmed;
    private final Set<String> committedIds = new LinkedHashSet<>();
    
    private CallModelChanges() {
    }
    
    // Start a fresh record for the call about to run on this thread, so that nothing an earlier call recorded can reach this call's error.
    static Scope open() {
        CallModelChanges outer = CURRENT.get();
        CallModelChanges record = new CallModelChanges();
        CURRENT.set(record);
        return new Scope(record, outer);
    }
    
    // TransactionSupport has committed a transaction of its own. The result is what the edit returned, whose ID the notice names when it has one.
    static void recordCommit(Object result) {
        try {
            CallModelChanges record = CURRENT.get();
            if (record == null) {
                return;
            }
            record.committed = true;
            String id = idOf(result);
            if (id != null && !id.isEmpty()) {
                record.committedIds.add(id);
            }
        } catch (Throwable t) {
            log.warn("Failed to record a committed edit for the error response", t);
        }
    }
    
    // TransactionSupport could not confirm that a failed edit was rolled back.
    static void recordUnconfirmedRollback() {
        try {
            CallModelChanges record = CURRENT.get();
            if (record != null) {
                record.rollbackUnconfirmed = true;
            }
        } catch (Throwable t) {
            log.warn("Failed to record an unconfirmed rollback for the error response", t);
        }
    }
    
    private static String idOf(Object result) {
        try {
            if (result instanceof IElement element) {
                return element.getId();
            }
            if (result instanceof IPresentation presentation) {
                return presentation.getID();
            }
        } catch (Throwable t) {
            log.debug("The committed edit returned an element whose ID could not be read", t);
        }
        return null;
    }
    
    // What the error response of this call has to say, or null when the call changed nothing
    String notice() {
        if (!committed && !rollbackUnconfirmed) {
            return null;
        }
        
        String reason;
        if (committed && rollbackUnconfirmed) {
            reason = "an edit it made was committed before it failed, and the rollback of another could not be confirmed";
        } else if (committed) {
            reason = "an edit it made was committed before it failed";
        } else {
            reason = "the rollback of an edit it made could not be confirmed";
        }
        
        StringBuilder notice = new StringBuilder("This call may have changed the model, because ")
                .append(reason)
                .append(". Check the model before repeating the call.");
        if (!committedIds.isEmpty()) {
            notice.append(committedIds.size() == 1
                            ? " The committed edit returned the element or presentation with ID "
                            : " The committed edits returned the elements or presentations with IDs ")
                    .append(String.join(", ", committedIds))
                    .append(".");
        }
        return notice.toString();
    }
    
    private void absorb(CallModelChanges inner) {
        committed |= inner.committed;
        rollbackUnconfirmed |= inner.rollbackUnconfirmed;
        committedIds.addAll(inner.committedIds);
    }
    
    // One call's hold on its record
    static final class Scope implements AutoCloseable {
        
        private final CallModelChanges record;
        private final CallModelChanges outer;
        
        private Scope(CallModelChanges record, CallModelChanges outer) {
            this.record = record;
            this.outer = outer;
        }
        
        // The result itself unless it is an error of a call that may have changed the model; then the same error with the notice in front of its text.
        McpSchema.CallToolResult annotate(McpSchema.CallToolResult result) {
            if (result == null || !Boolean.TRUE.equals(result.isError())) {
                return result;
            }
            
            try {
                String notice = record.notice();
                if (notice == null) {
                    return result;
                }
                
                // Joined into the first text rather than added before it, so that an error stays one text, as every error this server builds is.
                List<McpSchema.Content> original = result.content() == null ? List.of() : result.content();
                List<McpSchema.Content> contents = new ArrayList<>(original.size() + 1);
                if (!original.isEmpty() && original.get(0) instanceof McpSchema.TextContent first) {
                    contents.add(McpSchema.TextContent.builder(notice + "\n" + first.text()).build());
                    contents.addAll(original.subList(1, original.size()));
                } else {
                    contents.add(McpSchema.TextContent.builder(notice).build());
                    contents.addAll(original);
                }
                
                // The builder refuses a null structured content, which is what an error normally carries
                McpSchema.CallToolResult.Builder annotated = McpSchema.CallToolResult.builder()
                        .content(contents)
                        .isError(true)
                        .meta(result.meta());
                if (result.structuredContent() != null) {
                    annotated.structuredContent(result.structuredContent());
                }
                return annotated.build();
                
            } catch (Throwable t) {
                log.warn("Failed to add the notice that the call may have changed the model to its error", t);
                return result;
            }
        }
        
        // Give the thread back. A call made inside another one hands what it recorded on to the outer call, which changed the model as well.
        @Override
        public void close() {
            if (outer == null) {
                CURRENT.remove();
            } else {
                outer.absorb(record);
                CURRENT.set(outer);
            }
        }
    }
}
