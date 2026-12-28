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

package org.eclipse.tradista.core.workflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.model.Deactivatable;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkflowBusinessDelegateTest {

	@Mock
	private WorkflowService workflowService;

	@InjectMocks
	private WorkflowBusinessDelegate businessDelegate;

	@Test
	void testInitStatusNullObjectThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.initStatus(null));
	}

	@Test
	void testInitStatusBlankWorkflowThrowsException() {
		WorkflowObject wo = mock(WorkflowObject.class);
		when(wo.getWorkflow()).thenReturn(StringUtils.EMPTY);
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.initStatus(wo));
	}

	@Test
	void testInitStatusSetsInitialStatus() throws TradistaBusinessException {
		Status draft = new Status();
		draft.setName(StatusConstants.DRAFT);
		when(workflowService.getInitialStatus(Deactivatable.DEFAULT_WORKFLOW)).thenReturn(draft);

		RatingAgency agency = new RatingAgency("S&P");
		RatingAgency initialized = businessDelegate.initStatus(agency);

		assertSame(agency, initialized);
		assertEquals(draft, agency.getStatus());
	}

}