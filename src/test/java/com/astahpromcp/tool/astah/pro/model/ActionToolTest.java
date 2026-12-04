package com.astahpromcp.tool.astah.pro.model;

import com.astahpromcp.tool.astah.pro.AstahProToolSupport;
import com.astahpromcp.tool.astah.pro.TestSupport;
import com.astahpromcp.tool.astah.pro.TransactionSupport;
import com.astahpromcp.tool.astah.pro.common.inputdto.IdDTO;
import com.astahpromcp.tool.astah.pro.model.inputdto.ActionWithCallingActivityDTO;
import com.astahpromcp.tool.astah.pro.model.outputdto.ActionDTO;
import com.change_vision.jude.api.inf.AstahAPI;
import com.change_vision.jude.api.inf.model.IAction;
import com.change_vision.jude.api.inf.model.IActivity;
import com.change_vision.jude.api.inf.model.IActivityNode;
import com.change_vision.jude.api.inf.model.INamedElement;
import com.change_vision.jude.api.inf.project.ProjectAccessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

public class ActionToolTest {
    
    private ProjectAccessor projectAccessor;
    private ActionTool tool;
    private Method getInfo;
    private Method setCallingActivity;
    
    @BeforeEach
    void setUp() throws Exception {
        AstahAPI astahApi = AstahAPI.getAstahAPI();
        projectAccessor = astahApi.getProjectAccessor();
        TransactionSupport transactionSupport = new TransactionSupport(projectAccessor.getTransactionManager());
        projectAccessor.open("src/test/resources/modelfile/model/ActionTest.asta");
        AstahProToolSupport astahProToolSupport = new AstahProToolSupport(projectAccessor);
        
        // Tool
        tool = new ActionTool(
            projectAccessor,
            transactionSupport,
            astahProToolSupport);
        
        // getInfo() method
        getInfo = TestSupport.getAccessibleMethod(
            ActionTool.class,
            "getInfo",
            IdDTO.class);
        
        // setCallingActivity() method
        setCallingActivity = TestSupport.getAccessibleMethod(
            ActionTool.class,
            "setCallingActivity",
            ActionWithCallingActivityDTO.class);
    }
    
    @AfterEach
    void tearDown() throws Exception {
        if (projectAccessor != null) {
            projectAccessor.close();
        }
    }
    
    @Test
    void getInfo_ok() throws Exception {
        // Get action
        IAction action = (IAction) TestSupport.instance().getNamedElementByClassAndName(
            IAction.class,
            "Action0");
        
        // Create input DTO
        IdDTO inputDTO = new IdDTO(action.getId());
        
        // ----------------------------------------
        // Call getInfo()
        // ----------------------------------------
        ActionDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            getInfo,
            tool,
            inputDTO,
            ActionDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
    }
    
    @Test
    void setCallingActivity_ok() throws Exception {
        // Get action
        IAction action = (IAction) TestSupport.instance().getNamedElementByClassAndName(
            IAction.class,
            "CallBehaviorAction0");
        
        // Get activity
        IActivity activity = (IActivity) TestSupport.instance().getNamedElementByClassAndName(
            IActivity.class,
            "Activity1");
        
        // Create input DTO
        ActionWithCallingActivityDTO inputDTO = new ActionWithCallingActivityDTO(
            action.getId(),
            activity.getId());
        
        // Check calling activity before setting
        assertNull(action.getCallingActivity());
        
        // ----------------------------------------
        // Call setCallingActivity()
        // ----------------------------------------
        ActionDTO outputDTO = TestSupport.instance().invokeToolMethodReturningDto(
            setCallingActivity,
            tool,
            inputDTO,
            ActionDTO.class);
        
        // Check output DTO
        assertNotNull(outputDTO);
        
        // Check calling activity after setting
        assertNotNull(action.getCallingActivity());
        assertEquals(activity.getId(), action.getCallingActivity().getId());
    }
    
    @Test
    void setCallingActivity_ng_notCallBehaviorAction() throws Exception {
        // Get action
        IAction action = (IAction) TestSupport.instance().getNamedElementByClassAndName(
            IAction.class,
            "Action0");
        assertFalse(action.isCallBehaviorAction());
        
        // Get activity
        IActivity activity = (IActivity) TestSupport.instance().getNamedElementByClassAndName(
            IActivity.class,
            "Activity1");
        
        // Create input DTO
        ActionWithCallingActivityDTO inputDTO = new ActionWithCallingActivityDTO(
            action.getId(),
            activity.getId());
        
        // ----------------------------------------
        // Call setCallingActivity()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setCallingActivity,
                tool,
                inputDTO,
                ActionDTO.class);
        });
        
        // Check error message
        assertTrue(exception.getCause().getMessage().contains("The action 'Action0' (ID: " + action.getId() + ") is not a call behavior action."));
        assertTrue(exception.getCause().getMessage().contains("create_call_behavior_act"));
        
        // Check calling activity is not set
        assertNull(action.getCallingActivity());
    }
    
    @Test
    void setCallingActivity_ng_ownActivity() throws Exception {
        // Get call behavior action
        IAction action = (IAction) TestSupport.instance().getNamedElementByClassAndName(
            IAction.class,
            "CallBehaviorAction0");
        
        // Get activity
        IActivity ownActivity = null;
        for (INamedElement namedElement : TestSupport.instance().getNamedElementsByClass(IActivity.class)) {
            for (IActivityNode activityNode : ((IActivity) namedElement).getActivityNodes()) {
                if (activityNode.getId().equals(action.getId())) {
                    ownActivity = (IActivity) namedElement;
                }
            }
        }
        assertNotNull(ownActivity);
        
        // Create input DTO
        ActionWithCallingActivityDTO inputDTO = new ActionWithCallingActivityDTO(
            action.getId(),
            ownActivity.getId());
        
        // ----------------------------------------
        // Call setCallingActivity()
        // ----------------------------------------
        Exception exception = assertThrows(Exception.class, () -> {
            TestSupport.instance().invokeToolMethodReturningDto(
                setCallingActivity,
                tool,
                inputDTO,
                ActionDTO.class);
        });
        
        // Check error message
        assertTrue(exception.getCause().getMessage().contains("The action 'CallBehaviorAction0' (ID: " + action.getId() + ") is in the activity '" + ownActivity.getName() + "' (ID: " + ownActivity.getId() + "), so it cannot call that activity itself."));
        
        // Check calling activity is not set
        assertNull(action.getCallingActivity());
    }
}
