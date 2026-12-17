package org.eclipse.tradista.security.equity.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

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
import org.eclipse.tradista.security.equity.model.Equity;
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

class EquitySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "EQUITY.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Exchange exchange;
	private Currency eur;
	private LegalEntity issuer;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM EQUITY", "DELETE FROM SECURITY",
				"DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE", "DELETE FROM CURRENCY",
				"DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("EQ_CAL");
		cal.setName("Equity Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		issuer = new LegalEntity("EQ_ISSUER");
		issuer.setLongName("Equity Issuer");
		issuer.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(issuer);
	}

	private Equity createSampleEquity(String isin) {
		Equity equity = Equity.builder(exchange, isin).build();
		equity.setIssuer(issuer);
		equity.setCurrency(eur);
		equity.setIssueDate(LocalDate.of(2020, 1, 1));
		equity.setIssuePrice(new BigDecimal("50.00"));
		equity.setTradingSize(1L);
		equity.setTotalIssued(1000000L);
		equity.setPayDividend(true);
		equity.setDividendCurrency(eur);
		equity.setDividendFrequency(Tenor.ONE_YEAR);
		equity.setActiveFrom(LocalDate.of(2020, 1, 1));
		equity.setActiveTo(LocalDate.of(2040, 1, 1));
		return equity;
	}

	@Test
	void testSaveAndGetEquityById() {
		Equity equity = createSampleEquity("FR0000120271");
		long id = EquitySQL.saveEquity(equity);
		assertTrue(id > 0);

		Equity loaded = EquitySQL.getEquityById(id);
		assertNotNull(loaded);
		assertEquals("FR0000120271", loaded.getIsin());
		assertTrue(loaded.isPayDividend());
		assertEquals(1000000L, loaded.getTotalIssued());
	}

	@Test
	void testUpdateEquity() {
		long id = EquitySQL.saveEquity(createSampleEquity("FR0000120272"));

		Equity loaded = EquitySQL.getEquityById(id);
		loaded.setTotalIssued(2000000L);
		EquitySQL.saveEquity(loaded);

		Equity updated = EquitySQL.getEquityById(id);
		assertNotNull(updated);
		assertEquals(2000000L, updated.getTotalIssued());
	}

	@Test
	void testGetAllAndByIsinAndExchangeCode() {
		EquitySQL.saveEquity(createSampleEquity("FR0000120273"));

		Set<Equity> all = EquitySQL.getAllEquities();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<Equity> byIsin = EquitySQL.getEquitiesByIsin("FR0000120273");
		assertNotNull(byIsin);
		assertEquals(1, byIsin.size());

		Equity byIsinAndExchange = EquitySQL.getEquityByIsinAndExchangeCode("FR0000120273", "XPAR");
		assertNotNull(byIsinAndExchange);
		assertEquals("FR0000120273", byIsinAndExchange.getIsin());
	}

	@Test
	void testGetEquitiesByDates() {
		EquitySQL.saveEquity(createSampleEquity("FR0000120274"));

		Set<Equity> byDates = EquitySQL.getEquitiesByDates(null, null, LocalDate.of(2019, 1, 1),
				LocalDate.of(2041, 1, 1));
		assertNotNull(byDates);
		assertEquals(1, byDates.size());
	}

}