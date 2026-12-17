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
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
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

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM POSITION",
				"DELETE FROM POSITION_DEFINITION", "DELETE FROM PRICING_PARAMETER", "DELETE FROM QUOTE_SET",
				"DELETE FROM BOOK", "DELETE FROM CURRENCY", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSaveAndUpdatePosition() {
		PositionDefinition pd = createPositionDefinition("PD_1");
		try (MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConfig()) {
			Position p1 = createPosition(pd, "100.123", LocalDateTime.of(2026, 6, 15, 10, 0));
			long posId = PositionSQL.savePosition(p1);
			assertTrue(posId > 0);
			p1.setId(posId);

			p1.setPnl(new BigDecimal("120.50"));
			PositionSQL.savePosition(p1);

			List<Position> list = PositionSQL.getPositionsByDefinitionAndValueDates(pd.getId(),
					LocalDate.of(2026, 6, 15), LocalDate.of(2026, 6, 15));
			assertNotNull(list);
			assertEquals(1, list.size());
			assertEquals(0, new BigDecimal("120.50").compareTo(list.get(0).getPnl()));
		}
	}

	@Test
	void testSavePositionsBatchAndGetByDefinitionAndValueDates() {
		PositionDefinition pd = createPositionDefinition("PD_2");
		try (MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConfig()) {
			Position p1 = createPosition(pd, "100.00", LocalDateTime.of(2026, 6, 15, 10, 0));
			Position p2 = createPosition(pd, "200.00", LocalDateTime.of(2026, 6, 15, 15, 0));
			PositionSQL.savePositions(List.of(p1, p2));

			List<Position> list = PositionSQL.getPositionsByDefinitionAndValueDates(pd.getId(),
					LocalDate.of(2026, 6, 15), LocalDate.of(2026, 6, 15));
			assertNotNull(list);
			assertEquals(2, list.size());
		}
	}

	@Test
	void testGetLastPositionByDefinitionNameAndValueDate() {
		PositionDefinition pd = createPositionDefinition("PD_3");
		try (MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConfig()) {
			Position p1 = createPosition(pd, "100.00", LocalDateTime.of(2026, 6, 15, 10, 0));
			Position p2 = createPosition(pd, "200.00", LocalDateTime.of(2026, 6, 15, 15, 0));
			PositionSQL.savePositions(List.of(p1, p2));

			Position last = PositionSQL.getLastPositionByDefinitionNameAndValueDate("PD_3", LocalDate.of(2026, 6, 15));
			assertNotNull(last);
			assertEquals(0, new BigDecimal("200.00").compareTo(last.getPnl()));
		}
	}

	private MockedConstruction<ConfigurationBusinessDelegate> mockConfig() {
		return mockConstruction(ConfigurationBusinessDelegate.class, (mock, ctx) -> {
			when(mock.getScale()).thenReturn((short) 2);
			when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
		});
	}

	private PositionDefinition createPositionDefinition(String name) {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		Book book = TradistaTestUtil.createBook(po);
		book.setId(BookSQL.saveBook(book));

		Currency ccy = TradistaTestUtil.createCurrency("Euro");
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
		pd.setId(PositionDefinitionSQL.savePositionDefinition(pd));
		return pd;
	}

	private Position createPosition(PositionDefinition pd, String pnl, LocalDateTime valueDateTime) {
		Position p = new Position();
		p.setPositionDefinition(pd);
		p.setPnl(new BigDecimal(pnl));
		p.setRealizedPnl(new BigDecimal("40.00"));
		p.setUnrealizedPnl(new BigDecimal("60.00"));
		p.setQuantity(new BigDecimal("10.00"));
		p.setAveragePrice(new BigDecimal("101.50"));
		p.setValueDateTime(valueDateTime);
		return p;
	}

}