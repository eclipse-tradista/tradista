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

package org.eclipse.tradista.core.workflow.model.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.eclipse.tradista.core.common.model.Deactivatable;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.junit.jupiter.api.Test;

import finance.tradista.flow.model.Workflow;

class WorkflowObjectAdapterTest {

	@Test
	void testGettersSettersAndStatusSynchronization() {
		Workflow<WorkflowObjectAdapter<RatingAgency>> flowWorkflow = new Workflow<>();
		flowWorkflow.setId(6L);
		flowWorkflow.setName(Deactivatable.DEFAULT_WORKFLOW);

		RatingAgency agency = new RatingAgency("S&P");
		Status draft = new Status();
		draft.setId(30L);
		draft.setName(StatusConstants.DRAFT);
		draft.setWorkflowName(Deactivatable.DEFAULT_WORKFLOW);
		agency.setStatus(draft);

		WorkflowObjectAdapter<RatingAgency> adapter = new WorkflowObjectAdapter<>(agency, flowWorkflow);

		assertSame(agency, adapter.getObject());
		assertEquals(Deactivatable.DEFAULT_WORKFLOW, adapter.getWorkflow());
		assertEquals(StatusConstants.DRAFT, adapter.getStatus().getName());
		assertEquals(30L, adapter.getStatus().getId());

		finance.tradista.flow.model.Status<WorkflowObjectAdapter<RatingAgency>> flowActive = new finance.tradista.flow.model.Status<>();
		flowActive.setId(31L);
		flowActive.setName(StatusConstants.ACTIVE);
		flowActive.setWorkflow(flowWorkflow);

		adapter.setStatus(flowActive);
		assertEquals(StatusConstants.ACTIVE, agency.getStatus().getName());
		assertEquals(31L, agency.getStatus().getId());
		assertEquals(Deactivatable.DEFAULT_WORKFLOW, agency.getStatus().getWorkflowName());

		RatingAgency replacement = new RatingAgency("Moody's");
		adapter.setObject(replacement);
		assertSame(replacement, adapter.getObject());
		assertNull(adapter.getStatus());
	}

	@Test
	void testWorkflowFallbackWhenFlowWorkflowIsNull() {
		RatingAgency agency = new RatingAgency("Fitch");
		WorkflowObjectAdapter<RatingAgency> adapter = new WorkflowObjectAdapter<>(agency, null);

		assertEquals(Deactivatable.DEFAULT_WORKFLOW, adapter.getWorkflow());

		adapter.setObject(null);
		assertNull(adapter.getWorkflow());
		assertNull(adapter.getStatus());
	}

	@Test
	void testDeepCloneIsolatesWrappedDomainObject() throws CloneNotSupportedException {
		Workflow<WorkflowObjectAdapter<RatingAgency>> flowWorkflow = new Workflow<>();
		flowWorkflow.setId(6L);
		flowWorkflow.setName(Deactivatable.DEFAULT_WORKFLOW);

		RatingAgency agency = new RatingAgency("S&P");
		agency.setId(1L);
		Status draft = new Status();
		draft.setId(30L);
		draft.setName(StatusConstants.DRAFT);
		draft.setWorkflowName(Deactivatable.DEFAULT_WORKFLOW);
		agency.setStatus(draft);

		WorkflowObjectAdapter<RatingAgency> original = new WorkflowObjectAdapter<>(agency, flowWorkflow);
		WorkflowObjectAdapter<RatingAgency> cloned = original.clone();

		assertNotSame(original, cloned);
		assertNotSame(original.getObject(), cloned.getObject());
		assertEquals(original.getObject().getName(), cloned.getObject().getName());
		assertEquals(StatusConstants.DRAFT, cloned.getObject().getStatus().getName());

		finance.tradista.flow.model.Status<WorkflowObjectAdapter<RatingAgency>> flowActive = new finance.tradista.flow.model.Status<>();
		flowActive.setId(31L);
		flowActive.setName(StatusConstants.ACTIVE);
		flowActive.setWorkflow(flowWorkflow);

		cloned.setStatus(flowActive);
		assertEquals(StatusConstants.ACTIVE, cloned.getObject().getStatus().getName());
		assertEquals(StatusConstants.DRAFT, original.getObject().getStatus().getName());
	}

}