package com.astahpromcp.tool.astah.pro;

import com.astahpromcp.tool.astah.pro.model.outputdto.NamedElementDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.model.IDiagram;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.presentation.IPresentation;
import com.change_vision.jude.api.inf.project.ModelFinder;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import io.modelcontextprotocol.spec.McpSchema;
import org.apache.commons.lang3.tuple.Pair;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

public class TestSupport {
    
    private static TestSupport instance;
    private final ProjectAccessor projectAccessor;
    
    private TestSupport() {
        AstahAPI astahApi = null;
        try {
            astahApi = AstahAPI.getAstahAPI();
        } catch (ClassNotFoundException e) {
            fail("Failed to obtain the Astah API", e);
        }
        projectAccessor = astahApi.getProjectAccessor();
    }
    
    public static TestSupport instance() {
        if (instance == null) {
            instance = new TestSupport();
        }
        return instance;
    }
    
    public INamedElement getNamedElementByClassAndName(Class<? extends INamedElement> clazz, String name) {
        try {
            INamedElement[] namedElements = projectAccessor.findElements(clazz, name);
            
            if (namedElements.length != 1) {
                return null;
            }
            return namedElements[0];
            
        } catch (Exception e) {
            return null;
        }
    }
    
    public INamedElement getNamedElementById(String id) {
        try {
            INamedElement[] namedElements = projectAccessor.findElements(new ModelFinder() {
                @Override
                public boolean isTarget(INamedElement element) {
                    return element.getId().equals(id);
                }
            });
            
            if (namedElements.length != 1) {
                return null;
            }
            return namedElements[0];
            
        } catch (Exception e) {
            return null;
        }
    }
    
    public List<INamedElement> getNamedElementsByClass(Class<? extends INamedElement> clazz) {
        try {
            return List.of(projectAccessor.findElements(clazz));
        } catch (Exception e) {
            return List.of();
        }
    }
    
    public IPresentation getPresentationByTypeAndLabel(String presentationType, String label) {
        try {
            INamedElement[] namedElements = projectAccessor.findElements(IDiagram.class);
            
            List<IPresentation> presentations = new ArrayList<>();
            for (INamedElement namedElement : namedElements) {
                IDiagram diagram = (IDiagram) namedElement;
                for (IPresentation presentation : diagram.getPresentations()) {
                    if (presentation.getType().equals(presentationType)
                        && presentation.getLabel().equals(label)) {
                        presentations.add(presentation);
                    }
                }
            }
            
            if (presentations.size() != 1) {
                return null;
            }
            return presentations.get(0);
            
        } catch (Exception e) {
            return null;
        }
    }
    
    public IPresentation getPresentationById(String id) {
        try {
            INamedElement[] namedElements = projectAccessor.findElements(IDiagram.class);
            
            List<IPresentation> presentations = new ArrayList<>();
            for (INamedElement namedElement : namedElements) {
                IDiagram diagram = (IDiagram) namedElement;
                for (IPresentation presentation : diagram.getPresentations()) {
                    if (presentation.getID().equals(id)) {
                        presentations.add(presentation);
                    }
                }
            }
            
            if (presentations.size() != 1) {
                return null;
            }
            return presentations.get(0);
            
        } catch (Exception e) {
            return null;
        }
    }
    
    public int countNamedElementsByClassAndName(Class<? extends INamedElement> clazz, String name) throws Exception {
        return projectAccessor.findElements(clazz, name).length;
    }
    
    public int countNamedElementsById(String id) throws Exception {
        return projectAccessor.findElements(new ModelFinder() {
            @Override
            public boolean isTarget(INamedElement element) {
                return element.getId().equals(id);
            }
        }).length;
    }
    
    public <T extends INamedElement> T assertCreatedUnder(String id, Class<T> type, String name, INamedElement owner) {
        INamedElement element = getNamedElementById(id);
        assertNotNull(element, () -> "No element was found with the ID " + id);
        assertInstanceOf(type, element);
        assertEquals(name, element.getName());
        assertNotNull(element.getOwner(), () -> name + " has no owner");
        assertEquals(owner.getId(), element.getOwner().getId(), () -> name + " is not directly under " + owner.getName());
        return type.cast(element);
    }

    public <T extends IPresentation> T assertPresentationCreatedOn(String id, Class<T> type, IDiagram diagram, String presentationType) throws Exception {
        List<IPresentation> presentations = Arrays.stream(diagram.getPresentations())
            .filter(presentation -> presentation.getID().equals(id))
            .toList();
        assertEquals(1, presentations.size(), () -> "The presentation " + id + " is not on the diagram " + diagram.getName());
        IPresentation presentation = presentations.get(0);
        assertInstanceOf(type, presentation);
        assertEquals(presentationType, presentation.getType());
        return type.cast(presentation);
    }

    public static void assertDescribes(INamedElement element, NamedElementDTO dto) {
        assertNotNull(dto);
        assertEquals(element.getId(), dto.element().id());
        assertEquals(element.getName(), dto.name());
    }

    public static int countPresentationsById(IDiagram diagram, String id) throws Exception {
        int count = 0;
        for (IPresentation presentation : diagram.getPresentations()) {
            if (presentation.getID().equals(id)) {
                count++;
            }
        }
        return count;
    }
    
    @SuppressWarnings("unchecked")
    public <T> T invokeToolMethodReturningDto(Method method, Object tool, Object inputDTO, Class<T> resultType) throws Exception {
        return (T) method.invoke(
            tool,
            inputDTO);
    }
    
    @SuppressWarnings("unchecked")
    public List<McpSchema.Content> invokeToolMethodReturningContents(Method method, Object tool, Object inputDTO) throws Exception {
        return (List<McpSchema.Content>) method.invoke(
            tool,
            inputDTO);
    }
    
    @SuppressWarnings("unchecked")
    public <T> T invokeToolMethodReturningDtoAndContents(Method method, Object tool, Object inputDTO, Class<T> resultType) throws Exception {
        Pair<T, ?> pair = (Pair<T, ?>) method.invoke(
            tool,
            inputDTO);
        return pair.getLeft();
    }
    
    public static Method getAccessibleMethod(Class<?> clazz, String methodName, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Method method = clazz.getDeclaredMethod(methodName, parameterTypes);
        method.setAccessible(true);
        return method;
    }
    
    public static Field getAccessibleField(Class<?> clazz, String fieldName)
            throws NoSuchFieldException {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field;
    }
}
