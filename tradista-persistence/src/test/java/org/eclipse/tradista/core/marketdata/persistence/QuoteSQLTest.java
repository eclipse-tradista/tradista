package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.QuoteValue;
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

class QuoteSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql", "QUOTE.sql", "QUOTE_VALUE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private QuoteSet qs;
	private Quote q;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM QUOTE_VALUE", "DELETE FROM QUOTE",
				"DELETE FROM QUOTE_SET", "DELETE FROM LEGAL_ENTITY");
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		qs = new QuoteSet("Q_SET", po);
		QuoteSetSQL.saveQuoteSet(qs);

		q = new Quote("EUR.USD", QuoteType.EXCHANGE_RATE);
		QuoteSQL.saveQuote(q);
	}

	@Test
	void testSaveAndQueryQuotes() {
		assertTrue(q.getId() > 0);
		assertNotNull(QuoteSQL.getQuoteById(q.getId()));
		assertNotNull(QuoteSQL.getQuoteByNameAndType("EUR.USD", QuoteType.EXCHANGE_RATE));
		assertEquals(1, QuoteSQL.getAllQuotes().size());
		assertEquals(1, QuoteSQL.getQuotesByName("EUR%").size());
		assertEquals(List.of("EUR.USD"), QuoteSQL.getAllQuoteNames());
		assertEquals(List.of(QuoteType.EXCHANGE_RATE), QuoteSQL.getQuoteTypesByQuoteName("EUR.USD"));
	}

	@Test
	void testSaveAndQueryQuoteValues() {
		LocalDate qDate = LocalDate.of(2026, 6, 15);
		QuoteValue qv = new QuoteValue(qDate, new BigDecimal("1.1000"), new BigDecimal("1.1010"),
				new BigDecimal("1.0990"), new BigDecimal("1.1005"), new BigDecimal("1.1020"), new BigDecimal("1.0980"),
				new BigDecimal("1.1005"), "REUTERS", q, qDate, qs);

		assertTrue(QuoteSQL.saveQuoteValues(qs.getId(), List.of(qv)));

		QuoteValue loaded = QuoteSQL.getQuoteValueByQuoteSetIdQuoteNameTypeAndDate(qs.getId(), "EUR.USD",
				QuoteType.EXCHANGE_RATE, qDate);
		assertNotNull(loaded);
		assertEquals(0, new BigDecimal("1.1000").compareTo(loaded.getBid()));

		assertEquals(1, QuoteSQL.getQuoteValuesByQuoteSetIdQuoteNameAndDate(qs.getId(), "EUR%", qDate).size());
		assertEquals(1, QuoteSQL.getQuoteValueByQuoteSetIdQuoteNameTypeAndDates(qs.getId(), "EUR.USD",
				QuoteType.EXCHANGE_RATE, qDate, qDate).size());
		assertEquals(1, QuoteSQL.getQuoteValuesByQuoteSetIdQuoteNameTypeAndDate(qs.getId(), "EUR.USD",
				QuoteType.EXCHANGE_RATE, Year.of(2026), Month.JUNE).size());

		Set<QuoteValue> byNames = QuoteSQL.getQuoteValuesByQuoteSetIdTypeDateAndQuoteNames(qs.getId(),
				QuoteType.EXCHANGE_RATE, qDate, "EUR.USD");
		assertEquals(1, byNames.size());
	}

	@Test
	void testUpdateQuoteValuesByMonthAndDeleteQuote() {
		LocalDate qDate = LocalDate.of(2026, 6, 15);
		QuoteValue qv = new QuoteValue(qDate, new BigDecimal("1.1100"), new BigDecimal("1.1010"),
				new BigDecimal("1.0990"), new BigDecimal("1.1005"), new BigDecimal("1.1020"), new BigDecimal("1.0980"),
				new BigDecimal("1.1005"), "REUTERS", q, qDate, qs);

		assertTrue(QuoteSQL.saveQuoteValues(qs.getId(), "EUR.USD", QuoteType.EXCHANGE_RATE, List.of(qv), Year.of(2026),
				Month.JUNE));
		assertEquals(0, new BigDecimal("1.1100").compareTo(QuoteSQL
				.getQuoteValueByQuoteSetIdQuoteNameTypeAndDate(qs.getId(), "EUR.USD", QuoteType.EXCHANGE_RATE, qDate)
				.getBid()));

		assertTrue(QuoteSQL.deleteQuote("EUR.USD", QuoteType.EXCHANGE_RATE));
		assertNull(QuoteSQL.getQuoteById(q.getId()));
	}

}