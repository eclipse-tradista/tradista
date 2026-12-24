package org.eclipse.tradista.core.common.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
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

class DeactivatableTest {

	private static final class DummyDeactivatable implements Deactivatable {

		private Status status;

		@Override
		public Status getStatus() {
			return status;
		}

		@Override
		public void setStatus(Status status) {
			this.status = status;
		}
	}

	@Test
	void testDefaultWorkflow() {
		Deactivatable obj = new DummyDeactivatable();
		assertEquals(Deactivatable.DEFAULT_WORKFLOW, obj.getWorkflow());
	}

	@Test
	void testIsActive() {
		Deactivatable obj = new DummyDeactivatable();
		assertFalse(obj.isActive());

		Status activeStatus = new Status();
		activeStatus.setName(StatusConstants.ACTIVE);
		obj.setStatus(activeStatus);
		assertTrue(obj.isActive());

		Status inactiveStatus = new Status();
		inactiveStatus.setName(StatusConstants.INACTIVE);
		obj.setStatus(inactiveStatus);
		assertFalse(obj.isActive());
	}

}