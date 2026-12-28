package org.eclipse.tradista.core.rating.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.product.model.Product;
import org.eclipse.tradista.core.product.persistence.ProductSQL;
import org.eclipse.tradista.core.rating.model.Ratable;
import org.eclipse.tradista.core.rating.model.Rating;
import org.eclipse.tradista.core.rating.model.RatingAgency;
import org.eclipse.tradista.core.rating.model.RatingAssignment;
import org.eclipse.tradista.core.status.constants.StatusConstants;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.persistence.StatusSQL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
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

class RatingSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("WORKFLOW.sql", "STATUS.sql", "RATING_AGENCY.sql", "RATING.sql", "RATING_ASSIGNMENT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			}).cleanBeforeEach();

	private Status activeStatus;
	private Status inactiveStatus;

	@BeforeEach
	void setupStatuses() throws Exception {
		try (Connection con = TradistaDB.getConnection(); Statement stmt = con.createStatement()) {
			stmt.executeUpdate(
					"INSERT INTO WORKFLOW (ID, DESCRIPTION, NAME) VALUES (1, 'Deactivatable Workflow', 'Deactivatable')");
			stmt.executeUpdate("INSERT INTO STATUS (ID, NAME, WORKFLOW_ID, DTYPE) VALUES (1, '" + StatusConstants.ACTIVE
					+ "', 1, 'Status')");
			stmt.executeUpdate("INSERT INTO STATUS (ID, NAME, WORKFLOW_ID, DTYPE) VALUES (2, '"
					+ StatusConstants.INACTIVE + "', 1, 'Status')");
		}
		activeStatus = StatusSQL.getStatusById(1);
		inactiveStatus = StatusSQL.getStatusById(2);
	}

	@Test
	void testSaveAndGetRatingAgency() {
		RatingAgency agency = new RatingAgency("S&P");
		agency.setStatus(activeStatus);
		long agencyId = RatingSQL.saveRatingAgency(agency);
		assertTrue(agencyId > 0);
		RatingAgency loaded = RatingSQL.getRatingAgencyById(agencyId);
		assertNotNull(loaded);
		assertTrue(loaded.isActive());
		assertEquals("S&P", RatingSQL.getRatingAgencyByName("S&P").getName());
		assertEquals(1, RatingSQL.getAllRatingAgencies().size());
	}

	@Test
	void testDeactivateAndDeleteRatingAgency() {
		RatingAgency agency = new RatingAgency("Moodys");
		agency.setStatus(activeStatus);
		long agencyId = RatingSQL.saveRatingAgency(agency);

		agency.setStatus(inactiveStatus);
		RatingSQL.saveRatingAgency(agency);
		assertFalse(RatingSQL.getRatingAgencyById(agencyId).isActive());

		assertTrue(RatingSQL.deleteRatingAgency(agencyId));
		assertNull(RatingSQL.getRatingAgencyById(agencyId));
	}

	@Test
	void testSaveGetAndDeleteRating() {
		RatingAgency agency = new RatingAgency("Fitch");
		agency.setStatus(activeStatus);
		long agencyId = RatingSQL.saveRatingAgency(agency);

		Rating rating = new Rating("AAA", agency);
		rating.setDescription("Prime");
		long ratingId = RatingSQL.saveRating(rating);
		assertTrue(ratingId > 0);
		assertEquals("AAA", RatingSQL.getRatingById(ratingId).getCode());
		assertEquals(1, RatingSQL.getAllRatings().size());
		assertEquals(1, RatingSQL.getRatingsByAgencyId(agencyId).size());

		assertTrue(RatingSQL.deleteRating(ratingId));
		assertNull(RatingSQL.getRatingById(ratingId));
	}

	@Test
	void testSaveGetAndDeleteRatingAssignment() {
		RatingAgency agency = new RatingAgency("DBRS");
		agency.setStatus(activeStatus);
		RatingSQL.saveRatingAgency(agency);

		Rating rating = new Rating("AA", agency);
		long ratingId = RatingSQL.saveRating(rating);

		Product ratableProduct = mock(Product.class, withSettings().extraInterfaces(Ratable.class));
		when(ratableProduct.getId()).thenReturn(42L);
		Ratable ratable = (Ratable) ratableProduct;

		RatingAssignment assignment = new RatingAssignment(ratable, rating, LocalDate.of(2026, 1, 1));
		assignment.setValidTo(LocalDate.of(2027, 1, 1));
		long assignmentId = RatingSQL.saveRatingAssignment(assignment);
		assertTrue(assignmentId > 0);

		try (MockedStatic<ProductSQL> mockedProductSql = mockStatic(ProductSQL.class)) {
			mockedProductSql.when(() -> ProductSQL.getProductById(42L)).thenReturn(ratableProduct);

			Set<RatingAssignment> byRatable = RatingSQL.getRatingAssignmentsByRatableId(42L,
					ratable.getClass().getSimpleName());
			assertNotNull(byRatable);
			assertEquals(1, byRatable.size());

			Set<RatingAssignment> byRating = RatingSQL.getRatingAssignmentsByRatingId(ratingId);
			assertNotNull(byRating);
			assertEquals(1, byRating.size());
		}

		assertTrue(RatingSQL.deleteRatingAssignment(assignmentId));
	}

}