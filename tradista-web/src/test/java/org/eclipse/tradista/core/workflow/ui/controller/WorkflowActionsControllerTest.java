package org.eclipse.tradista.core.workflow.ui.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
import org.eclipse.tradista.core.workflow.service.WorkflowBusinessDelegate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 * 
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/

class WorkflowActionsControllerTest {

	private WorkflowActionsController controller;
	private WorkflowBusinessDelegate workflowBusinessDelegate;

	@BeforeEach
	void setUp() throws Exception {
		controller = new WorkflowActionsController();
		workflowBusinessDelegate = mock(WorkflowBusinessDelegate.class);
		Field field = WorkflowActionsController.class.getDeclaredField("workflowBusinessDelegate");
		field.setAccessible(true);
		field.set(controller, workflowBusinessDelegate);
	}

	@Test
	void testGetAvailableActionsWithNullObjectOrStatus() {
		assertTrue(controller.getAvailableActions(null).isEmpty());
		assertTrue(controller.getAvailableActions(new RatingAgency("S&P")).isEmpty());
	}

	@Test
	void testGetAvailableActionsForDeactivatable() throws TradistaBusinessException {
		RatingAgency agency = new RatingAgency("S&P");
		Status active = new Status();
		active.setName("ACTIVE");
		agency.setStatus(active);

		when(workflowBusinessDelegate.resolveWorkflow(agency)).thenReturn("Deactivatable");
		when(workflowBusinessDelegate.getAvailableActionsFromStatus("Deactivatable", active))
				.thenReturn(Set.of("DEACTIVATE"));

		assertEquals(List.of("DEACTIVATE"), controller.getAvailableActions(agency));
	}

	@Test
	void testGetAvailableActionsSortedForWorkflowObject() throws TradistaBusinessException {
		WorkflowObject wo = mock(WorkflowObject.class);
		Status allocated = new Status();
		allocated.setName("ALLOCATED");
		when(wo.getStatus()).thenReturn(allocated);
		when(wo.getWorkflow()).thenReturn("GCRepo");
		when(workflowBusinessDelegate.getAvailableActionsFromStatus("GCRepo", allocated))
				.thenReturn(Set.of("TERMINATE", "PARTIALLY_TERMINATE", "REPRICE"));

		assertEquals(List.of("PARTIALLY_TERMINATE", "REPRICE", "TERMINATE"), controller.getAvailableActions(wo));
	}

	@Test
	void testFormatActionLabel() {
		assertEquals("", controller.formatActionLabel(null));
		assertEquals("New", controller.formatActionLabel("NEW"));
		assertEquals("Deactivate", controller.formatActionLabel("DEACTIVATE"));
		assertEquals("Partially Terminate", controller.formatActionLabel("PARTIALLY_TERMINATE"));
	}

}