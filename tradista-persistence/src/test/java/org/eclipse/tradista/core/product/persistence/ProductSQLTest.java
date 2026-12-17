package org.eclipse.tradista.core.product.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.product.service.ProductBusinessDelegate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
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

class ProductSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "EXCHANGE.sql", "PRODUCT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PRODUCT");
	}

	@Test
	void testGetProductTableByType() {
		assertEquals("BOND", ProductSQL.getProductTableByType("Bond"));
		assertEquals("EQUITY", ProductSQL.getProductTableByType("Equity"));
		assertEquals("EQUITY_OPTION", ProductSQL.getProductTableByType("EquityOption"));
		assertEquals("FUTURE", ProductSQL.getProductTableByType("Future"));
		assertNull(ProductSQL.getProductTableByType("FX"));
	}

	@Test
	void testGetProductByIdNotFound() {
		assertNull(ProductSQL.getProductById(999L));
	}

	@Test
	void testGetProductByIdAndAllProductsByTypeWithDelegate() throws Exception {
		try (Connection con = TradistaDB.getConnection(); Statement stmt = con.createStatement()) {
			stmt.executeUpdate(
					"INSERT INTO PRODUCT (CREATION_TIME, LAST_UPDATE_TIME) VALUES (CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
		}

		try (MockedConstruction<ProductBusinessDelegate> mockedDelegate = mockConstruction(
				ProductBusinessDelegate.class, (mock, ctx) -> {
					when(mock.getAvailableProductTypes()).thenReturn(Set.of("FX"));
					when(mock.getProductFamily("FX")).thenReturn("fx");
				})) {
			assertNull(ProductSQL.getProductById(1L));
			assertNull(ProductSQL.getAllProductsByType("FX"));
		}
	}

}