package org.eclipse.tradista.core.position.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.position.model.Position;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.pricing.persistence.PricingParameterSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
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

class PositionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql",
			"HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql", "INDEX.sql", "BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql",
			"QUOTE_SET.sql", "CURVE.sql", "INTEREST_RATE_CURVE.sql", "FX_CURVE.sql", "PRICING_PARAMETER.sql",
			"PRICING_PARAMETER_VALUE.sql", "PRICING_PARAMETER_INDEX_CURVE.sql", "PRICING_PARAMETER_DISCOUNT_CURVE.sql",
			"PRICING_PARAMETER_FX_CURVE.sql", "PRICING_PARAMETER_CUSTOM_PRICER.sql", "POSITION_DEFINITION.sql",
			"POSITION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testSaveAndGetPositions() {
		LegalEntity po = new LegalEntity("PO_POS");
		po.setLongName("PO Position");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);
		po.setId(poId);

		Book book = new Book("BOOK_POS", po);
		long bookId = BookSQL.saveBook(book);
		book.setId(bookId);

		Currency ccy = new Currency("USD");
		ccy.setName("US Dollar");
		long ccyId = CurrencySQL.saveCurrency(ccy);
		ccy.setId(ccyId);

		QuoteSet qs = new QuoteSet("QS_POS", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);
		qs.setId(qsId);

		PricingParameter pp = new PricingParameter("PP_POS", po);
		pp.setQuoteSet(qs);
		long ppId = PricingParameterSQL.savePricingParameter(pp);
		pp.setId(ppId);

		PositionDefinition pd = new PositionDefinition("POS_DEF_POS", po);
		pd.setBook(book);
		pd.setCurrency(ccy);
		pd.setPricingParameter(pp);
		long pdId = PositionDefinitionSQL.savePositionDefinition(pd);
		pd.setId(pdId);

		try (MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConstruction(
				ConfigurationBusinessDelegate.class, (mock, ctx) -> {
					when(mock.getScale()).thenReturn((short) 2);
					when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
				})) {
			LocalDate valueDate = LocalDate.of(2026, 6, 15);
			Position p1 = new Position();
			p1.setPositionDefinition(pd);
			p1.setPnl(new BigDecimal("100.123"));
			p1.setRealizedPnl(new BigDecimal("40.00"));
			p1.setUnrealizedPnl(new BigDecimal("60.12"));
			p1.setQuantity(new BigDecimal("10.00"));
			p1.setAveragePrice(new BigDecimal("101.50"));
			p1.setValueDateTime(LocalDateTime.of(2026, 6, 15, 10, 0));

			long posId = PositionSQL.savePosition(p1);
			assertTrue(posId > 0);
			p1.setId(posId);

			p1.setPnl(new BigDecimal("120.50"));
			PositionSQL.savePosition(p1);

			Position p2 = new Position();
			p2.setPositionDefinition(pd);
			p2.setPnl(new BigDecimal("200.00"));
			p2.setRealizedPnl(new BigDecimal("50.00"));
			p2.setUnrealizedPnl(new BigDecimal("150.00"));
			p2.setValueDateTime(LocalDateTime.of(2026, 6, 15, 15, 0));
			PositionSQL.savePositions(List.of(p2));

			List<Position> list = PositionSQL.getPositionsByDefinitionAndValueDates(pdId, valueDate, valueDate);
			assertNotNull(list);
			assertEquals(2, list.size());

			Position last = PositionSQL.getLastPositionByDefinitionNameAndValueDate("POS_DEF_POS", valueDate);
			assertNotNull(last);
			assertEquals(0, new BigDecimal("200.00").compareTo(last.getPnl()));
		}
	}

}