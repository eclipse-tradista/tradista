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
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.pricing.persistence.PricingParameterSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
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

	@Test
	void testPositionDefinitionCRUD() {
		LegalEntity po = new LegalEntity("PO_PD");
		po.setLongName("PO PosDef");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);
		po.setId(poId);

		Book book = new Book("BOOK_PD", po);
		long bookId = BookSQL.saveBook(book);
		book.setId(bookId);

		Currency ccy = new Currency("EUR");
		ccy.setName("Euro");
		long ccyId = CurrencySQL.saveCurrency(ccy);
		ccy.setId(ccyId);

		QuoteSet qs = new QuoteSet("QS_PD", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);
		qs.setId(qsId);

		PricingParameter pp = new PricingParameter("PP_PD", po);
		pp.setQuoteSet(qs);
		long ppId = PricingParameterSQL.savePricingParameter(pp);
		pp.setId(ppId);

		PositionDefinition pd = new PositionDefinition("POS_DEF_1", po);
		pd.setBook(book);
		pd.setCurrency(ccy);
		pd.setPricingParameter(pp);
		pd.setRealTime(true);

		long pdId = PositionDefinitionSQL.savePositionDefinition(pd);
		assertTrue(pdId > 0);

		assertNotNull(PositionDefinitionSQL.getPositionDefinitionById(pdId));
		assertNotNull(PositionDefinitionSQL.getPositionDefinitionByName("POS_DEF_1"));
		assertNotNull(PositionDefinitionSQL.getPositionDefinitionByNameAndPoId("POS_DEF_1", poId));
		assertEquals(1, PositionDefinitionSQL.getAllPositionDefinitionNames().size());
		assertEquals(1, PositionDefinitionSQL.getAllPositionDefinitions().size());
		assertEquals(1, PositionDefinitionSQL.getPositionDefinitionsByPoId(poId).size());
		assertEquals(1, PositionDefinitionSQL.getAllRealTimePositionDefinitions().size());
		Set<String> byPp = PositionDefinitionSQL.getPositionDefinitionsByPricingParametersSetId(ppId);
		assertNotNull(byPp);
		assertTrue(byPp.contains("POS_DEF_1"));

		pd.setRealTime(false);
		PositionDefinitionSQL.savePositionDefinition(pd);
		assertNull(PositionDefinitionSQL.getAllRealTimePositionDefinitions());

		assertTrue(PositionDefinitionSQL.deletePositionDefinition("POS_DEF_1", poId));
		assertNull(PositionDefinitionSQL.getPositionDefinitionById(pdId));
	}

}