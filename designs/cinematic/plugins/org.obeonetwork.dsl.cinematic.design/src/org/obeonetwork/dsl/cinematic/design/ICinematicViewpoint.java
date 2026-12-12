/*******************************************************************************
 * Copyright (c) 2008, 2026 Obeo.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package org.obeonetwork.dsl.cinematic.design;

/**
 * 
 * Constants from the Cinematic Viewpoint to be used in Java.
 * 
 * @author Obeo
 *
 */
public interface ICinematicViewpoint {

	public final static String ID = "Cinematic Views";
	public final static String VIEW_CONTAINER_DIAGRAM_ID = "View Container Mockup";
	public final static String FLOW_DIAGRAM_ID = "Flow Diagram";
	public final static String LAYOUT_DIAGRAM_ID = "Layout Diagram";
	public final static String FLOW_DIAGRAM_ABORT_STATE_ID = "FLD_AbortState";
	public final static String FLOW_DIAGRAM_ACTION_STATE_ID = "FLD_ActionState";
	public final static String FLOW_DIAGRAM_ASYNC_EVENT_STATE_ID = "FLD_AsyncEventState";
	public final static String FLOW_DIAGRAM_DECISION_STATE_ID = "FLD_DecisionState";
	public final static String FLOW_DIAGRAM_FINAL_STATE_ID = "FLD_FinalState";
	public final static String FLOW_DIAGRAM_FLOW_EVENTS_ID = "FLD_FlowEvents";
	public final static String FLOW_DIAGRAM_INITIAL_STATE_ID = "FLD_InitialState";
	public final static String FLOW_DIAGRAM_SUBFLOW_STATE_ID = "FLD_SubflowState";
	public final static String FLOW_DIAGRAM_VIEW_CONTAINER_ID = "FLD_ViewContainer";
	public final static String FLOW_DIAGRAM_VIEW_STATE_ID = "FLD_ViewState";
	public final static int VIEW_CONTAINER_DIAGRAM_DEFAULT_BORDER_SIZE = 2;
	
}
