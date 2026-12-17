package org.eclipse.tradista.fx.common.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;
import java.util.Map;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.fx.common.model.PricingParameterUnrealizedPnlCalculationModule;
import org.eclipse.tradista.fx.common.model.PricingParameterUnrealizedPnlCalculationModule.BookProductTypePair;
import org.eclipse.tradista.fx.common.model.PricingParameterUnrealizedPnlCalculationModule.UnrealizedPnlCalculation;
import org.eclipse.tradista.fx.fx.model.FXTrade;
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

class PricingParameterUnrealizedPnlCalculationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "BOOK.sql", "QUOTE_SET.sql", "PRICING_PARAMETER.sql",
					"PRICING_PARAMETER_UNREALIZED_PNL_CALCULATION.sql")
			.withStatements("INSERT INTO QUOTE_SET (NAME) VALUES ('QS_PNL')",
					"INSERT INTO PRICING_PARAMETER (NAME, QUOTE_SET_ID) VALUES ('PP_PNL', 1)")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Book book;

	@BeforeEach
	void setUpData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM PRICING_PARAMETER_UNREALIZED_PNL_CALCULATION", "DELETE FROM BOOK",
				"DELETE FROM LEGAL_ENTITY");

		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		book = TradistaTestUtil.createBook(po);
		book.setId(BookSQL.saveBook(book));
	}

	@Test
	void testSaveAndGetPricingParameterModule() throws Exception {
		PricingParameterUnrealizedPnlCalculationModule module = new PricingParameterUnrealizedPnlCalculationModule();
		BookProductTypePair pair = new BookProductTypePair(book, FXTrade.FX);
		module.setUnrealizedPnlCalculations(Map.of(pair, UnrealizedPnlCalculation.MARK_TO_MARKET));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterUnrealizedPnlCalculationSQL.savePricingParameterModule(con, module, 1L);

			PricingParameterUnrealizedPnlCalculationModule loaded = PricingParameterUnrealizedPnlCalculationSQL
					.getPricingParameterModuleByPricingParameterId(con, 1L);
			assertNotNull(loaded);
			assertEquals(UnrealizedPnlCalculation.MARK_TO_MARKET, loaded.getUnrealizedPnlCalculations().get(pair));
		}
	}

	@Test
	void testDeletePricingParameterModule() throws Exception {
		PricingParameterUnrealizedPnlCalculationModule module = new PricingParameterUnrealizedPnlCalculationModule();
		BookProductTypePair pair = new BookProductTypePair(book, FXTrade.FX);
		module.setUnrealizedPnlCalculations(Map.of(pair, UnrealizedPnlCalculation.MARK_TO_MODEL));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterUnrealizedPnlCalculationSQL.savePricingParameterModule(con, module, 1L);
			assertTrue(PricingParameterUnrealizedPnlCalculationSQL.deletePricingParameterModule(con, 1L));
			assertNull(
					PricingParameterUnrealizedPnlCalculationSQL.getPricingParameterModuleByPricingParameterId(con, 1L));
		}
	}

}