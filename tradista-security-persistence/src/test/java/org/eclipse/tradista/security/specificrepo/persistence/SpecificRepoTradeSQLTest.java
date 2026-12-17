package org.eclipse.tradista.security.specificrepo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;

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
import org.eclipse.tradista.security.bond.persistence.BondSQL;
import org.eclipse.tradista.security.specificrepo.model.SpecificRepoTrade;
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

class SpecificRepoTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "INDEX.sql", "BOND.sql",
			"EQUITY.sql", "GCBASKET.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "REPO_TRADE.sql",
			"PARTIAL_TERMINATION.sql", "GCREPO_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Currency eur;
	private LegalEntity cpty;
	private Book book;
	private Bond bond;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM GCREPO_TRADE",
				"DELETE FROM PARTIAL_TERMINATION", "DELETE FROM REPO_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK",
				"DELETE FROM EQUITY", "DELETE FROM BOND", "DELETE FROM INDEX", "DELETE FROM SECURITY",
				"DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE", "DELETE FROM CURRENCY",
				"DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("SR_CAL");
		cal.setName("SR Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity po = new LegalEntity("PO_SR");
		po.setLongName("PO SR");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		cpty = new LegalEntity("CPTY_SR");
		cpty.setLongName("Cpty SR");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		book = new Book("BOOK_SR", po);
		BookSQL.saveBook(book);

		bond = Bond.builder(exchange, "FR0000888888").build();
		bond.setIssuer(cpty);
		bond.setCurrency(eur);
		bond.setIssueDate(LocalDate.of(2025, 1, 1));
		bond.setIssuePrice(new BigDecimal("100.00"));
		bond.setCoupon(new BigDecimal("2.50"));
		bond.setPrincipal(new BigDecimal("1000.00"));
		bond.setMaturityDate(LocalDate.of(2030, 1, 1));
		bond.setDatedDate(LocalDate.of(2025, 1, 1));
		bond.setCouponType("Fixed");
		bond.setCouponFrequency(Tenor.ONE_YEAR);
		BondSQL.saveBond(bond);
	}

	private SpecificRepoTrade createSampleTrade(BigDecimal repoRate) {
		return SpecificRepoTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 2, 1))
				.settlementDate(LocalDate.of(2026, 2, 3)).amount(new BigDecimal("250000")).currency(eur)
				.counterparty(cpty).book(book).product(bond).repoRate(repoRate).marginRate(new BigDecimal("102.00"))
				.endDate(LocalDate.of(2026, 6, 3)).rightOfSubstitution(false).rightOfReuse(true)
				.crossCurrencyCollateral(false).terminableOnDemand(false).noticePeriod((short) 0).build();
	}

	@Test
	void testSaveAndGetById() {
		long tradeId = SpecificRepoTradeSQL.saveSpecificRepoTrade(createSampleTrade(new BigDecimal("2.80")));
		assertTrue(tradeId > 0);

		SpecificRepoTrade loaded = SpecificRepoTradeSQL.getTradeById(tradeId);
		assertNotNull(loaded);
		assertNotNull(loaded.getSecurity());
		assertEquals("FR0000888888", loaded.getSecurity().getIsin());
		assertEquals(0, new BigDecimal("2.80").compareTo(loaded.getRepoRate()));
	}

	@Test
	void testUpdate() {
		long tradeId = SpecificRepoTradeSQL.saveSpecificRepoTrade(createSampleTrade(new BigDecimal("2.80")));

		SpecificRepoTrade loaded = SpecificRepoTradeSQL.getTradeById(tradeId);
		loaded.setRepoRate(new BigDecimal("2.95"));
		SpecificRepoTradeSQL.saveSpecificRepoTrade(loaded);

		SpecificRepoTrade updated = SpecificRepoTradeSQL.getTradeById(tradeId);
		assertNotNull(updated);
		assertEquals(0, new BigDecimal("2.95").compareTo(updated.getRepoRate()));
	}

}