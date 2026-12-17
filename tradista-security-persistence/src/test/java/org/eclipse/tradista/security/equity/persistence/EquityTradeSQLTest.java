package org.eclipse.tradista.security.equity.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.security.equity.model.Equity;
import org.eclipse.tradista.security.equity.model.EquityTrade;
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

class EquityTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "EQUITY.sql", "BOOK.sql",
			"WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "EQUITY_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testEquityTradeCRUDAndQueries() {
		Calendar cal = new Calendar("EQT_CAL");
		cal.setName("Equity Trade Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity po = new LegalEntity("PO_EQ");
		po.setLongName("Processing Org Equity");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = new LegalEntity("CPTY_EQ");
		cpty.setLongName("Counterparty Equity");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = new Book("BOOK_EQ", po);
		BookSQL.saveBook(book);

		Equity equity = Equity.builder(exchange, "FR0000120271").build();
		equity.setIssuer(cpty);
		equity.setCurrency(eur);
		equity.setIssueDate(LocalDate.of(2020, 1, 1));
		equity.setIssuePrice(new BigDecimal("50.00"));
		equity.setTradingSize(1L);
		equity.setTotalIssued(1000000L);
		equity.setPayDividend(false);
		equity.setActiveFrom(LocalDate.of(2020, 1, 1));
		equity.setActiveTo(LocalDate.of(2040, 1, 1));
		EquitySQL.saveEquity(equity);

		EquityTrade trade = EquityTrade.of(equity);
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 3, 1));
		trade.setSettlementDate(LocalDate.of(2026, 3, 3));
		trade.setAmount(new BigDecimal("55.00"));
		trade.setQuantity(new BigDecimal("50"));
		trade.setCounterparty(cpty);
		trade.setBook(book);

		long tradeId = EquityTradeSQL.saveEquityTrade(trade);
		assertTrue(tradeId > 0);

		EquityTrade loaded = EquityTradeSQL.getTradeById(tradeId, false);
		assertNotNull(loaded);
		assertEquals(0, new BigDecimal("50").compareTo(loaded.getQuantity()));
		assertEquals("FR0000120271", loaded.getProduct().getIsin());

		loaded.setQuantity(new BigDecimal("75"));
		EquityTradeSQL.saveEquityTrade(loaded);

		EquityTrade updated = EquityTradeSQL.getTradeById(tradeId, false);
		assertEquals(0, new BigDecimal("75").compareTo(updated.getQuantity()));

		List<EquityTrade> before = EquityTradeSQL.getEquityTradesBeforeTradeDateByEquityAndBookIds(
				LocalDate.of(2026, 3, 10), equity.getId(), book.getId());
		assertNotNull(before);
		assertEquals(1, before.size());
	}

}