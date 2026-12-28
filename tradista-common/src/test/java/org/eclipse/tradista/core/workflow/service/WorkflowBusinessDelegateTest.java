package org.eclipse.tradista.core.workflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;

import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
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

class WorkflowBusinessDelegateTest {

	private WorkflowBusinessDelegate businessDelegate;
	private WorkflowService workflowService;

	@BeforeEach
	void setUp() throws Exception {
		businessDelegate = new WorkflowBusinessDelegate();
		workflowService = mock(WorkflowService.class);
		Field field = WorkflowBusinessDelegate.class.getDeclaredField("workflowService");
		field.setAccessible(true);
		field.set(businessDelegate, workflowService);
	}

	@Test
	void testInitStatusNullObjectThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.initStatus(null));
	}

	@Test
	void testInitStatusBlankWorkflowThrowsException() {
		WorkflowObject wo = mock(WorkflowObject.class);
		when(wo.getWorkflow()).thenReturn("");
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.initStatus(wo));
	}

	@Test
	void testInitStatusSetsInitialStatus() throws TradistaBusinessException {
		Status draft = new Status();
		draft.setName(StatusConstants.DRAFT);
		when(workflowService.getInitialStatus("Deactivatable")).thenReturn(draft);

		RatingAgency agency = new RatingAgency("S&P");
		RatingAgency initialized = businessDelegate.initStatus(agency);

		assertSame(agency, initialized);
		assertEquals(draft, agency.getStatus());
	}

}