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

package org.eclipse.tradista.core.rating.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.model.Deactivatable;
import org.eclipse.tradista.core.rating.model.Ratable;
import org.eclipse.tradista.core.rating.model.Rating;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.rating.model.RatingAssignment;
import org.eclipse.tradista.core.rating.persistence.RatingSQL;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.service.LocalWorkflowService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RatingServiceBeanTest {

	@Mock
	private LocalWorkflowService workflowService;

	@InjectMocks
	private RatingServiceBean serviceBean;

	@Test
	void testDeleteRatingAgencyWithAssignmentsThrowsException() {
		RatingAgency agency = new RatingAgency("S&P");
		agency.setId(1L);
		Rating rating = new Rating("AAA", agency);
		rating.setId(10L);
		RatingAssignment assignment = new RatingAssignment(mock(Ratable.class), rating, java.time.LocalDate.now());

		try (MockedStatic<RatingSQL> mockedSql = mockStatic(RatingSQL.class)) {
			mockedSql.when(() -> RatingSQL.getRatingsByAgencyId(1L)).thenReturn(Set.of(rating));
			mockedSql.when(() -> RatingSQL.getRatingAssignmentsByRatingId(10L)).thenReturn(Set.of(assignment));

			TradistaBusinessException ex = assertThrows(TradistaBusinessException.class,
					() -> serviceBean.deleteRatingAgency(1L));
			assertEquals(
					"This agency is used by existing ratings and cannot be deleted. You can deactivate it instead.",
					ex.getMessage());
			mockedSql.verify(() -> RatingSQL.deleteRating(anyLong()), never());
			mockedSql.verify(() -> RatingSQL.deleteRatingAgency(anyLong()), never());
		}
	}

	@Test
	void testDeleteRatingAgencyWithoutAssignmentsDeletesRatingsAndAgency() throws TradistaBusinessException {
		RatingAgency agency = new RatingAgency("Fitch");
		agency.setId(2L);
		Rating rating = new Rating("AA", agency);
		rating.setId(20L);

		try (MockedStatic<RatingSQL> mockedSql = mockStatic(RatingSQL.class)) {
			mockedSql.when(() -> RatingSQL.getRatingsByAgencyId(2L)).thenReturn(Set.of(rating));
			mockedSql.when(() -> RatingSQL.getRatingAssignmentsByRatingId(20L)).thenReturn(Set.of());
			mockedSql.when(() -> RatingSQL.deleteRating(20L)).thenReturn(true);
			mockedSql.when(() -> RatingSQL.deleteRatingAgency(2L)).thenReturn(true);

			assertTrue(serviceBean.deleteRatingAgency(2L));
			mockedSql.verify(() -> RatingSQL.deleteRating(20L));
			mockedSql.verify(() -> RatingSQL.deleteRatingAgency(2L));
		}
	}

	@Test
	void testSaveNewRatingAgencyForcesInitialStatus() throws TradistaBusinessException {
		RatingAgency agency = new RatingAgency("S&P");
		Status forgedStatus = new Status();
		forgedStatus.setName(StatusConstants.ACTIVE);
		agency.setStatus(forgedStatus);

		Status draftStatus = new Status();
		draftStatus.setId(30L);
		draftStatus.setName(StatusConstants.DRAFT);
		draftStatus.setWorkflowName(Deactivatable.DEFAULT_WORKFLOW);

		Status activeStatus = new Status();
		activeStatus.setId(31L);
		activeStatus.setName(StatusConstants.ACTIVE);
		activeStatus.setWorkflowName(Deactivatable.DEFAULT_WORKFLOW);

		when(workflowService.getInitialStatus(Deactivatable.DEFAULT_WORKFLOW)).thenReturn(draftStatus);
		when(workflowService.applyAction(agency, ActionConstants.CREATE)).thenAnswer(inv -> {
			assertEquals(StatusConstants.DRAFT, agency.getStatus().getName());
			agency.setStatus(activeStatus);
			return agency;
		});

		try (MockedStatic<RatingSQL> mockedSql = mockStatic(RatingSQL.class)) {
			mockedSql.when(() -> RatingSQL.saveRatingAgency(agency)).thenReturn(1L);

			assertEquals(1L, serviceBean.saveRatingAgency(agency));
			assertEquals(StatusConstants.ACTIVE, agency.getStatus().getName());
		}
	}

}