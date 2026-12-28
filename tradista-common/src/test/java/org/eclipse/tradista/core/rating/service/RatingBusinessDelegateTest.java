package org.eclipse.tradista.core.rating.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.rating.model.Ratable;
import org.eclipse.tradista.core.rating.model.Rating;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.rating.model.RatingAssignment;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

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

class RatingBusinessDelegateTest {

	private RatingBusinessDelegate businessDelegate = new RatingBusinessDelegate();

	@Test
	void testSaveRatingAgencyNameExceeds50Characters() {
		RatingAgency agency = new RatingAgency("A".repeat(51));

		assertThrows(TradistaBusinessException.class, () -> businessDelegate.saveRatingAgency(agency));
	}

	@Test
	void testSaveRatingAgencyBlankOrEmptyName() {
		RatingAgency agency = new RatingAgency(StringUtils.EMPTY);

		assertThrows(TradistaBusinessException.class, () -> businessDelegate.saveRatingAgency(agency));
	}

	@Test
	void testSaveRatingAgencyWithBlankAction() {
		RatingAgency agency = new RatingAgency("S&P");

		assertThrows(TradistaBusinessException.class,
				() -> businessDelegate.saveRatingAgency(agency, StringUtils.EMPTY));
	}

	@Test
	void testSavePersistedRatingAgencyWithoutStatus() {
		RatingAgency agency = new RatingAgency("S&P");
		agency.setId(1L);

		assertThrows(TradistaBusinessException.class, () -> businessDelegate.saveRatingAgency(agency));
	}

	@Test
	void testDeleteRatingAgencyInvalidId() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.deleteRatingAgency(0));
	}

	@Test
	void testSaveRatingWithInactiveAgency() {
		RatingAgency agency = new RatingAgency("S&P");
		Status inactive = new Status();
		inactive.setName(StatusConstants.INACTIVE);
		agency.setStatus(inactive);
		Rating rating = new Rating("AAA", agency);

		assertThrows(TradistaBusinessException.class, () -> businessDelegate.saveRating(rating));
	}

	@Test
	void testSaveRatingAssignmentWithInactiveAgency() {
		RatingAgency agency = new RatingAgency("S&P");
		Status inactive = new Status();
		inactive.setName(StatusConstants.INACTIVE);
		agency.setStatus(inactive);
		Rating rating = new Rating("AAA", agency);
		Ratable ratable = Mockito.mock(Ratable.class);
		RatingAssignment assignment = new RatingAssignment(ratable, rating, LocalDate.of(2026, 1, 1));

		assertThrows(TradistaBusinessException.class, () -> businessDelegate.saveRatingAssignment(assignment));
	}
}
