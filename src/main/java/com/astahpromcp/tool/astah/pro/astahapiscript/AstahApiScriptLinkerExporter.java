package com.astahpromcp.tool.astah.pro.astahapiscript;

import jdk.dynalink.CallSiteDescriptor;
import jdk.dynalink.NamedOperation;
import jdk.dynalink.NamespaceOperation;
import jdk.dynalink.Operation;
import jdk.dynalink.StandardNamespace;
import jdk.dynalink.StandardOperation;
import jdk.dynalink.linker.GuardedInvocation;
import jdk.dynalink.linker.GuardingDynamicLinker;
import jdk.dynalink.linker.GuardingDynamicLinkerExporter;
import jdk.dynalink.linker.LinkRequest;
import jdk.dynalink.linker.LinkerServices;
import jdk.dynalink.linker.support.Guards;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

// Puts AstahApiScriptMemberPolicy in front of the linkers Nashorn links the members of Java objects with, in the engine
// an astah api script runs in. AstahApiScriptSandbox makes Nashorn find it there and nowhere else.
public final class AstahApiScriptLinkerExporter extends GuardingDynamicLinkerExporter {
    
    private static final MethodHandle REFUSE;
    
    static {
        try {
            REFUSE = MethodHandles.lookup().findStatic(AstahApiScriptLinkerExporter.class, "refuse",
                    MethodType.methodType(Object.class, String.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    
    @Override
    public List<GuardingDynamicLinker> get() {
        return List.of(new PolicyLinker());
    }
    
    private static Object refuse(String message) {
        throw new SecurityException(message);
    }
    
    private static final class PolicyLinker implements GuardingDynamicLinker {
        
        @Override
        public GuardedInvocation getGuardedInvocation(LinkRequest request, LinkerServices linkerServices) throws Exception {
            Object receiver = request.getReceiver();
            if (receiver == null || !AstahApiScriptMemberPolicy.governs(receiver.getClass())) {
                return null;
            }
            
            CallSiteDescriptor descriptor = request.getCallSiteDescriptor();
            Operation operation = descriptor.getOperation();
            Operation namespaced = NamedOperation.getBaseOperation(operation);
            Operation base = NamespaceOperation.getBaseOperation(namespaced);
            if (base != StandardOperation.GET && base != StandardOperation.SET) {
                // A call gets its method first, which comes through here as a GET
                return null;
            }
            
            Class<?> type = receiver.getClass();
            Object name = NamedOperation.getName(operation);
            boolean setting = base == StandardOperation.SET;
            
            // list[i] is read as an element and never as a member, so that a name given at run time cannot reach a method of the list that the policy does not allow.
            if (!setting && !AstahApiScriptMemberPolicy.allows(type, name) && AstahApiScriptMemberPolicy.readsAsElement(type, name)) {
                if (isElementOnly(namespaced)) {
                    // Already narrowed below; the linkers that follow read the element
                    return null;
                }
                if (NamespaceOperation.contains(namespaced, StandardOperation.GET, StandardNamespace.ELEMENT)) {
                    Operation elementOnly = StandardOperation.GET.withNamespace(StandardNamespace.ELEMENT);
                    CallSiteDescriptor elementDescriptor =
                            descriptor.changeOperation(name == null ? elementOnly : elementOnly.named(name));
                    return linkerServices.getGuardedInvocation(request.replaceArguments(elementDescriptor, request.getArguments()));
                }
            }
            
            String refusal = AstahApiScriptMemberPolicy.refusalFor(type, name, setting);
            if (refusal == null) {
                // Linked as it would be without this linker, by the ones that follow
                return null;
            }
            return refusing(descriptor, type, "Refused in an astah api script: " + refusal + ".");
        }
        
        private static boolean isElementOnly(Operation namespaced) {
            return namespaced instanceof NamespaceOperation namespaceOperation
                    && namespaceOperation.getNamespaces().length == 1
                    && namespaceOperation.getNamespaces()[0] == StandardNamespace.ELEMENT;
        }
        
        // An invocation that throws, for as long as the receiver is of the same class
        private static GuardedInvocation refusing(CallSiteDescriptor descriptor, Class<?> receiverType, String message) {
            MethodType type = descriptor.getMethodType();
            MethodHandle invocation = MethodHandles.dropArguments(
                    MethodHandles.insertArguments(REFUSE, 0, message), 0, type.parameterList()).asType(type);
            MethodHandle guard = MethodHandles.dropArguments(
                    Guards.getClassGuard(receiverType), 1, type.parameterList().subList(1, type.parameterCount()))
                    .asType(type.changeReturnType(boolean.class));
            return new GuardedInvocation(invocation, guard);
        }
    }
}
