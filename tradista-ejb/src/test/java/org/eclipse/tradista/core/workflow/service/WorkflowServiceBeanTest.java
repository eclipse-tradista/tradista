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

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.junit.jupiter.api.Test;

class WorkflowServiceBeanTest {

	private final WorkflowServiceBean serviceBean = new WorkflowServiceBean();

	@Test
	void testApplyActionWithNullObjectThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> serviceBean.applyAction(null, "CREATE"));
	}

	@Test
	void testApplyActionWithBlankActionReturnsSameObject() throws TradistaBusinessException {
		RatingAgency agency = new RatingAgency("S&P");
		Status active = new Status();
		active.setName(StatusConstants.ACTIVE);
		agency.setStatus(active);

		RatingAgency result = serviceBean.applyAction(agency, StringUtils.EMPTY);
		assertSame(agency, result);
		assertEquals(active, result.getStatus());
	}

}