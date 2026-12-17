package org.eclipse.tradista.security.bond.persistence;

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
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.security.bond.model.Bond;
import org.eclipse.tradista.security.bond.model.BondTrade;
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

class BondTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "INDEX.sql", "BOND.sql",
			"BOOK.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "BOND_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Bond bond;
	private LegalEntity cpty;
	private Book book;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM BOND_TRADE", "DELETE FROM TRADE",
				"DELETE FROM BOOK", "DELETE FROM BOND", "DELETE FROM INDEX", "DELETE FROM SECURITY",
				"DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE", "DELETE FROM CURRENCY",
				"DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("BT_CAL");
		cal.setName("Bond Trade Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity po = new LegalEntity("PO1");
		po.setLongName("Processing Org 1");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		cpty = new LegalEntity("CPTY1");
		cpty.setLongName("Counterparty 1");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		book = new Book("BOOK1", po);
		BookSQL.saveBook(book);

		bond = Bond.builder(exchange, "FR0000999999").build();
		bond.setIssuer(cpty);
		bond.setCurrency(eur);
		bond.setIssueDate(LocalDate.of(2025, 1, 10));
		bond.setIssuePrice(new BigDecimal("100.00"));
		bond.setCoupon(new BigDecimal("3.00"));
		bond.setPrincipal(new BigDecimal("1000.00"));
		bond.setMaturityDate(LocalDate.of(2030, 1, 10));
		bond.setDatedDate(LocalDate.of(2025, 1, 10));
		bond.setCouponType("Fixed");
		bond.setCouponFrequency(Tenor.ONE_YEAR);
		BondSQL.saveBond(bond);
	}

	private BondTrade createSampleTrade(BigDecimal quantity) {
		BondTrade trade = BondTrade.of(bond);
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 2, 1));
		trade.setSettlementDate(LocalDate.of(2026, 2, 3));
		trade.setAmount(new BigDecimal("99.50"));
		trade.setQuantity(quantity);
		trade.setCounterparty(cpty);
		trade.setBook(book);
		return trade;
	}

	@Test
	void testSaveAndGetBondTradeById() {
		BondTrade trade = createSampleTrade(new BigDecimal("100"));
		long tradeId = BondTradeSQL.saveBondTrade(trade);
		assertTrue(tradeId > 0);

		BondTrade loaded = BondTradeSQL.getTradeById(tradeId);
		assertNotNull(loaded);
		assertEquals(0, new BigDecimal("100").compareTo(loaded.getQuantity()));
		assertEquals("FR0000999999", loaded.getProduct().getIsin());
	}

	@Test
	void testUpdateBondTrade() {
		long tradeId = BondTradeSQL.saveBondTrade(createSampleTrade(new BigDecimal("100")));

		BondTrade loaded = BondTradeSQL.getTradeById(tradeId);
		loaded.setQuantity(new BigDecimal("200"));
		BondTradeSQL.saveBondTrade(loaded);

		BondTrade updated = BondTradeSQL.getTradeById(tradeId);
		assertNotNull(updated);
		assertEquals(0, new BigDecimal("200").compareTo(updated.getQuantity()));
	}

	@Test
	void testGetBondTradesBeforeTradeDate() {
		BondTradeSQL.saveBondTrade(createSampleTrade(new BigDecimal("100")));

		List<BondTrade> before = BondTradeSQL.getBondTradesBeforeTradeDateByBondAndBookIds(LocalDate.of(2026, 2, 10),
				bond.getId(), book.getId());
		assertNotNull(before);
		assertEquals(1, before.size());
	}

}