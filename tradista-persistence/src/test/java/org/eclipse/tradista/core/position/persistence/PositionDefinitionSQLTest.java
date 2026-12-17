package org.eclipse.tradista.core.position.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.pricing.persistence.PricingParameterSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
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

class PositionDefinitionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql", "INDEX.sql",
					"BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql", "QUOTE_SET.sql", "CURVE.sql", "INTEREST_RATE_CURVE.sql",
					"FX_CURVE.sql", "PRICING_PARAMETER.sql", "PRICING_PARAMETER_VALUE.sql",
					"PRICING_PARAMETER_INDEX_CURVE.sql", "PRICING_PARAMETER_DISCOUNT_CURVE.sql",
					"PRICING_PARAMETER_FX_CURVE.sql", "PRICING_PARAMETER_CUSTOM_PRICER.sql", "POSITION_DEFINITION.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM POSITION_DEFINITION",
				"DELETE FROM PRICING_PARAMETER", "DELETE FROM QUOTE_SET", "DELETE FROM BOOK", "DELETE FROM CURRENCY",
				"DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSaveAndGetPositionDefinition() {
		PositionDefinition pd = createAndSavePositionDefinition("POS_DEF_1", "EUR");

		assertNotNull(PositionDefinitionSQL.getPositionDefinitionById(pd.getId()));
		assertNotNull(PositionDefinitionSQL.getPositionDefinitionByName("POS_DEF_1"));
		assertNotNull(
				PositionDefinitionSQL.getPositionDefinitionByNameAndPoId("POS_DEF_1", pd.getProcessingOrg().getId()));
	}

	@Test
	void testGetAllAndFilteredPositionDefinitions() {
		PositionDefinition pd = createAndSavePositionDefinition("POS_DEF_2", "USD");

		assertEquals(1, PositionDefinitionSQL.getAllPositionDefinitionNames().size());
		assertEquals(1, PositionDefinitionSQL.getAllPositionDefinitions().size());
		assertEquals(1, PositionDefinitionSQL.getPositionDefinitionsByPoId(pd.getProcessingOrg().getId()).size());
		assertEquals(1, PositionDefinitionSQL.getAllRealTimePositionDefinitions().size());
		Set<String> byPp = PositionDefinitionSQL
				.getPositionDefinitionsByPricingParametersSetId(pd.getPricingParameter().getId());
		assertNotNull(byPp);
		assertTrue(byPp.contains("POS_DEF_2"));
	}

	@Test
	void testUpdateAndDeletePositionDefinition() {
		PositionDefinition pd = createAndSavePositionDefinition("POS_DEF_3", "GBP");

		pd.setRealTime(false);
		PositionDefinitionSQL.savePositionDefinition(pd);
		assertNull(PositionDefinitionSQL.getAllRealTimePositionDefinitions());

		assertTrue(PositionDefinitionSQL.deletePositionDefinition("POS_DEF_3", pd.getProcessingOrg().getId()));
		assertNull(PositionDefinitionSQL.getPositionDefinitionById(pd.getId()));
	}

	private PositionDefinition createAndSavePositionDefinition(String name, String ccyCode) {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		Book book = TradistaTestUtil.createBook(po);
		book.setId(BookSQL.saveBook(book));

		Currency ccy = TradistaTestUtil.createCurrency("Currency " + ccyCode);
		ccy.setId(CurrencySQL.saveCurrency(ccy));

		QuoteSet qs = new QuoteSet("QS_" + name, po);
		qs.setId(QuoteSetSQL.saveQuoteSet(qs));

		PricingParameter pp = TradistaTestUtil.createPricingParameter(po);
		pp.setQuoteSet(qs);
		pp.setId(PricingParameterSQL.savePricingParameter(pp));

		PositionDefinition pd = TradistaTestUtil.createPositionDefinition(name, po);
		pd.setBook(book);
		pd.setCurrency(ccy);
		pd.setPricingParameter(pp);
		pd.setRealTime(true);
		long pdId = PositionDefinitionSQL.savePositionDefinition(pd);
		assertTrue(pdId > 0);
		return pd;
	}

}