package org.eclipse.tradista.ir.irforward.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
import org.eclipse.tradista.core.daycountconvention.persistence.DayCountConventionSQL;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.interestpayment.model.InterestPayment;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.model.Product;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.ir.irforward.model.IRForwardTrade;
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

class IRForwardTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"EXCHANGE.sql", "PRODUCT.sql", "CURRENCY.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"INDEX.sql", "DAY_COUNT_CONVENTION.sql", "TRADE.sql", "IRFORWARD_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM IRFORWARD_TRADE", "DELETE FROM TRADE",
				"DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY", "DELETE FROM DAY_COUNT_CONVENTION", "DELETE FROM INDEX",
				"DELETE FROM CURRENCY");
	}

	private IRForwardTrade<Product> createAndSaveIRForwardTrade() throws Exception {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		CurrencySQL.saveCurrency(eur);

		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = TradistaTestUtil.createCounterparty();
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);

		Index index = new Index("EURIBOR");
		index.setPrefixed(false);
		IndexSQL.saveIndex(index);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		DayCountConvention dcc = DayCountConventionSQL.getAllDayCountConventions().iterator().next();

		IRForwardTrade<Product> trade = new IRForwardTrade.ConcreteBuilder<Product>().build();
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 1, 10));
		trade.setSettlementDate(LocalDate.of(2026, 1, 12));
		trade.setMaturityDate(LocalDate.of(2026, 7, 12));
		trade.setAmount(new BigDecimal("1000000"));
		trade.setCurrency(eur);
		trade.setCounterparty(cpty);
		trade.setBook(book);
		trade.setFrequency(Tenor.THREE_MONTHS);
		trade.setReferenceRateIndex(index);
		trade.setReferenceRateIndexTenor(Tenor.THREE_MONTHS);
		trade.setDayCountConvention(dcc);
		trade.setInterestPayment(InterestPayment.END_OF_PERIOD);
		trade.setInterestFixing(InterestPayment.BEGINNING_OF_PERIOD);
		IRForwardTradeSQL.saveIRForwardTrade(trade);
		return trade;
	}

	@Test
	void testSaveAndGetById() throws Exception {
		IRForwardTrade<Product> trade = createAndSaveIRForwardTrade();
		assertTrue(trade.getId() > 0);

		IRForwardTrade<Product> loaded = IRForwardTradeSQL.getTradeById(trade.getId());
		assertNotNull(loaded);
		assertEquals(Tenor.THREE_MONTHS, loaded.getFrequency());
		assertEquals(InterestPayment.END_OF_PERIOD, loaded.getInterestPayment());
		assertEquals(LocalDate.of(2026, 7, 12), loaded.getMaturityDate());
	}

	@Test
	void testUpdateIRForwardTrade() throws Exception {
		IRForwardTrade<Product> trade = createAndSaveIRForwardTrade();
		IRForwardTrade<Product> loaded = IRForwardTradeSQL.getTradeById(trade.getId());
		loaded.setFrequency(Tenor.SIX_MONTHS);
		IRForwardTradeSQL.saveIRForwardTrade(loaded);

		assertEquals(Tenor.SIX_MONTHS, IRForwardTradeSQL.getTradeById(trade.getId()).getFrequency());
	}

}