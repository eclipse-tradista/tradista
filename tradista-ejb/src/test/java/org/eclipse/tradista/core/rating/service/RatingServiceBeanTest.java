package org.eclipse.tradista.core.rating.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.rating.model.Ratable;
import org.eclipse.tradista.core.rating.model.Rating;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.rating.model.RatingAssignment;
import org.eclipse.tradista.core.rating.persistence.RatingSQL;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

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

class RatingServiceBeanTest {

	private final RatingServiceBean serviceBean = new RatingServiceBean();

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

}