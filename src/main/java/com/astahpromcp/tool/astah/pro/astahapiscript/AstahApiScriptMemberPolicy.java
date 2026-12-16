package com.astahpromcp.tool.astah.pro.astahapiscript;

import com.change_vision.jude.api.inf.model.IDiagram;
import com.change_vision.jude.api.inf.model.ITemplateBinding;
import com.change_vision.jude.api.inf.net.NetworkAccessor;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import com.change_vision.jude.api.inf.system.SystemPropertyAccessor;
import com.change_vision.jude.api.inf.ui.IWindow;
import com.change_vision.jude.api.inf.view.IDiagramViewManager;
import com.change_vision.jude.api.inf.view.IIconManager;
import com.change_vision.jude.api.inf.view.ILookAndFeelManager;
import com.change_vision.jude.api.inf.view.IProjectViewManager;
import com.change_vision.jude.api.inf.view.IViewManager;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

// Decides which members of a Java object an astah api script may get or set. AstahApiScriptLinkerExporter applies it.
final class AstahApiScriptMemberPolicy {
    
    static final String API_PACKAGE = "com.change_vision.jude.api.inf.";
    
    private static final Set<String> OBJECT_MEMBERS = Set.of("toString", "equals", "hashCode");
    
    private static final List<Class<?>> VALUE_TYPES = List.of(Point2D.class, Rectangle2D.class, Color.class);
    
    // The members of these types that only read. 'length' is the size of a collection, as a script writes it.
    private static final Map<Class<?>, Set<String>> READ_ONLY_MEMBERS = Map.of(
            Collection.class, Set.of("size", "isEmpty", "contains", "containsAll", "iterator", "toArray", "length"),
            List.class, Set.of("get", "indexOf", "lastIndexOf"),
            Map.Entry.class, Set.of("getKey", "getValue"),
            Iterator.class, Set.of("hasNext", "next"),
            Throwable.class, Set.of("getMessage", "getLocalizedMessage", "getCause"));
    
    private static final String REACHES_FILES = "reaches files or the network";
    private static final String SAVES_PROJECT = "would save the project, which only the 'save_proj' and 'save_proj_as' tool functions may do, and only as their descriptions allow";
    private static final String DISCARDS_PROJECT = "would discard the open project with its unsaved edits";
    private static final String OUTLIVES_SCRIPT = "would keep running after the script has ended";
    private static final String HANDS_OUT_A_MAP = "hands out a whole java.util.Map, which an astah api script could change";
    
    // A member of the Astah API that the script may not use, with the reason it is told
    private record Denial(Class<?> type, String member, String reason) {
    }
    
    private static final List<Denial> DENIALS = Stream.of(
            denials(ProjectAccessor.class, SAVES_PROJECT, "save", "saveAs"),
            denials(ProjectAccessor.class, REACHES_FILES, "open", "exportXMI", "importXMI", "easyCompare", "easyMerge", "addReferenceProject", "changeReferenceProject", "updateReferenceProject", "removeReferenceProject", "clearReferenceProject"),
            denials(ProjectAccessor.class, DISCARDS_PROJECT, "create", "close"),
            denials(ProjectAccessor.class, OUTLIVES_SCRIPT, "addProjectEventListener", "addEntityEditListener"),
            denials(IDiagram.class, REACHES_FILES, "exportImage"),
            denials(NetworkAccessor.class, REACHES_FILES, "openConnection"),
            denials(SystemPropertyAccessor.class, "reaches the settings of Astah", "getSystemProperties"),
            denials(IIconManager.class, REACHES_FILES, "createScalableIcon"),
            denials(ILookAndFeelManager.class, REACHES_FILES, "getResourceWithThemeAware"),
            denials(IViewManager.class, "hands out the window of Astah", "getMainFrame"),
            denials(IDiagramViewManager.class, OUTLIVES_SCRIPT, "addEntitySelectionListener", "addDropTargetListener", "addDiagramEditorSelectionListener"),
            denials(IProjectViewManager.class, OUTLIVES_SCRIPT, "addEntitySelectionListener"),
            // getProperty and getViewProperty still read one value at a time
            denials(IPresentation.class, HANDS_OUT_A_MAP, "getProperties"),
            denials(IDiagram.class, HANDS_OUT_A_MAP, "getProperties"),
            denials(IDiagramViewManager.class, HANDS_OUT_A_MAP, "getViewProperties"),
            denials(ITemplateBinding.class, HANDS_OUT_A_MAP, "getActualMap", "getQualifiedActualMap"),
            denials(IWindow.class, HANDS_OUT_A_MAP, "getParameters"))
            .flatMap(List::stream)
            .toList();
    
    // The members a script may use on an object of a type, before the denials
    private static final ClassValue<Set<String>> ALLOWED_MEMBERS = new ClassValue<>() {
        @Override
        protected Set<String> computeValue(Class<?> type) {
            Set<String> names = new HashSet<>();
            OBJECT_MEMBERS.forEach(name -> addWithPropertyName(names, name));
            
            for (Class<?> supertype : supertypesOf(type)) {
                if (supertype.getName().startsWith(API_PACKAGE)) {
                    for (Method method : supertype.getDeclaredMethods()) {
                        if (Modifier.isPublic(method.getModifiers())) {
                            addWithPropertyName(names, method.getName());
                        }
                    }
                }
                
                Set<String> readOnly = READ_ONLY_MEMBERS.get(supertype);
                if (readOnly != null) {
                    readOnly.forEach(name -> addWithPropertyName(names, name));
                }
            }
            
            for (Class<?> valueType : VALUE_TYPES) {
                if (valueType.isAssignableFrom(type)) {
                    for (Method method : type.getMethods()) {
                        if (method.getDeclaringClass() != Object.class) {
                            addWithPropertyName(names, method.getName());
                        }
                    }
                }
            }
            return Set.copyOf(names);
        }
    };
    
    // Every member name of a type, allowed or not, as methods and as properties
    private static final ClassValue<Set<String>> MEMBER_NAMES = new ClassValue<>() {
        @Override
        protected Set<String> computeValue(Class<?> type) {
            Set<String> names = new HashSet<>();
            for (Method method : type.getMethods()) {
                addWithPropertyName(names, method.getName());
            }
            return Set.copyOf(names);
        }
    };
    
    private AstahApiScriptMemberPolicy() {
    }
    
    // Whether the policy decides the members of objects of this type. Static access to a class goes through a StaticClass,
    // which the ClassFilter has already let through, and neither Dynalink's own method objects nor Java arrays have a
    // member that reaches outside them. Strings, booleans and most numbers never get here: Nashorn links them as
    // JavaScript primitives before this.
    static boolean governs(Class<?> type) {
        return !type.isArray() && !type.getName().startsWith("jdk.dynalink.");
    }
    
    static boolean isCollection(Class<?> type) {
        return Collection.class.isAssignableFrom(type);
    }
    
    // Whether a script reading this name of an object of this type is reading an element -- list[i] -- rather than a
    // member. A name that is a member of the list, such as 'add', is a member, allowed or not; one named at run time is
    // read as an element, which never reaches a member.
    static boolean readsAsElement(Class<?> type, Object name) {
        if (!List.class.isAssignableFrom(type)) {
            return false;
        }
        return name == null || !MEMBER_NAMES.get(type).contains(String.valueOf(name));
    }
    
    // Whether a script may get the member of this name on an object of this type
    static boolean allows(Class<?> type, Object name) {
        return refusalFor(type, name, false) == null;
    }
    
    // Why a script may not get, or set, the member of this name on an object of this type, or null when it may.
    static String refusalFor(Class<?> type, Object name, boolean setting) {
        if (setting && isCollection(type)) {
            return "a collection is read-only in an astah api script";
        }
        if (name == null) {
            return "a member named at run time cannot be checked, so name it in the script itself";
        }
        
        String member = String.valueOf(name);
        for (Denial denial : DENIALS) {
            if (denial.member().equals(member) && denial.type().isAssignableFrom(type)) {
                return "'" + member + "' " + denial.reason();
            }
        }
        if (!ALLOWED_MEMBERS.get(type).contains(member)) {
            return "'" + member + "' is not a member an astah api script may use on this object";
        }
        return null;
    }
    
    // A denied getter is denied under its property name as well, as a script may write astah.mainFrame for astah.getMainFrame()
    private static List<Denial> denials(Class<?> type, String reason, String... members) {
        List<Denial> denials = new ArrayList<>();
        for (String member : members) {
            Set<String> names = new LinkedHashSet<>();
            addWithPropertyName(names, member);
            names.forEach(name -> denials.add(new Denial(type, name, reason)));
        }
        return denials;
    }
    
    // Adds a method name, and the property name a script may use for it when it is a getter, a setter or an is-method
    private static void addWithPropertyName(Set<String> names, String methodName) {
        names.add(methodName);
        
        int prefix = methodName.startsWith("get") || methodName.startsWith("set") ? 3 : methodName.startsWith("is") ? 2 : 0;
        if (prefix > 0 && methodName.length() > prefix && Character.isUpperCase(methodName.charAt(prefix))) {
            names.add(Character.toLowerCase(methodName.charAt(prefix)) + methodName.substring(prefix + 1));
        }
    }
    
    private static List<Class<?>> supertypesOf(Class<?> type) {
        List<Class<?>> found = new ArrayList<>();
        List<Class<?>> pending = new ArrayList<>(List.of(type));
        Set<Class<?>> seen = new HashSet<>();
        while (!pending.isEmpty()) {
            Class<?> next = pending.remove(pending.size() - 1);
            if (next == null || !seen.add(next)) {
                continue;
            }
            found.add(next);
            pending.add(next.getSuperclass());
            pending.addAll(Arrays.asList(next.getInterfaces()));
        }
        return found;
    }
}
