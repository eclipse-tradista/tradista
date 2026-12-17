package org.eclipse.tradista.security.bond.persistence;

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
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.security.bond.model.Bond;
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

class BondSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "INDEX.sql", "BOND.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Exchange exchange;
	private Currency eur;
	private LegalEntity issuer;
	private Index index;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM BOND", "DELETE FROM INDEX",
				"DELETE FROM SECURITY", "DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE",
				"DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("BND_CAL");
		cal.setName("Bond Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		issuer = new LegalEntity("BND_ISSUER");
		issuer.setLongName("Bond Issuer");
		issuer.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(issuer);

		index = new Index("EURIBOR");
		index.setDescription("Euribor");
		IndexSQL.saveIndex(index);
	}

	private Bond createSampleBond(String isin) {
		Bond bond = Bond.builder(exchange, isin).build();
		bond.setIssuer(issuer);
		bond.setCurrency(eur);
		bond.setIssueDate(LocalDate.of(2025, 1, 10));
		bond.setIssuePrice(new BigDecimal("100.00"));
		bond.setCoupon(new BigDecimal("3.50"));
		bond.setPrincipal(new BigDecimal("1000.00"));
		bond.setMaturityDate(LocalDate.of(2030, 1, 10));
		bond.setDatedDate(LocalDate.of(2025, 1, 10));
		bond.setCouponType("Fixed");
		bond.setCouponFrequency(Tenor.ONE_YEAR);
		bond.setRedemptionPrice(new BigDecimal("100.00"));
		bond.setRedemptionCurrency(eur);
		bond.setReferenceRateIndex(index);
		bond.setSpread(new BigDecimal("0.25"));
		bond.setLeverageFactor(new BigDecimal("1.00"));
		bond.setCap(new BigDecimal("5.00"));
		bond.setFloor(new BigDecimal("1.00"));
		return bond;
	}

	@Test
	void testSaveAndGetBondById() {
		Bond bond = createSampleBond("FR0000123456");
		long id = BondSQL.saveBond(bond);
		assertTrue(id > 0);

		Bond loaded = BondSQL.getBondById(id);
		assertNotNull(loaded);
		assertEquals("FR0000123456", loaded.getIsin());
		assertEquals(0, new BigDecimal("3.50").compareTo(loaded.getCoupon()));
		assertEquals("EURIBOR", loaded.getReferenceRateIndex().getName());
	}

	@Test
	void testUpdateBond() {
		Bond bond = createSampleBond("FR0000123457");
		long id = BondSQL.saveBond(bond);

		Bond loaded = BondSQL.getBondById(id);
		loaded.setCoupon(new BigDecimal("4.00"));
		BondSQL.saveBond(loaded);

		Bond updated = BondSQL.getBondById(id);
		assertNotNull(updated);
		assertEquals(0, new BigDecimal("4.00").compareTo(updated.getCoupon()));
	}

	@Test
	void testGetAllAndByIsinAndExchangeCode() {
		BondSQL.saveBond(createSampleBond("FR0000123458"));

		Set<Bond> all = BondSQL.getAllBonds();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<Bond> byIsin = BondSQL.getBondsByIsin("FR0000123458");
		assertNotNull(byIsin);
		assertEquals(1, byIsin.size());

		Bond byIsinAndExchange = BondSQL.getBondByIsinAndExchangeCode("FR0000123458", "XPAR");
		assertNotNull(byIsinAndExchange);
		assertEquals("FR0000123458", byIsinAndExchange.getIsin());
	}

	@Test
	void testGetBondsByDatesAndMaturityDate() {
		BondSQL.saveBond(createSampleBond("FR0000123459"));

		Set<Bond> byDates = BondSQL.getBondsByDates(null, null, LocalDate.of(2029, 1, 1), LocalDate.of(2031, 1, 1));
		assertNotNull(byDates);
		assertEquals(1, byDates.size());

		Set<Bond> byMaturity = BondSQL.getBondsByMaturityDate(LocalDate.of(2029, 1, 1), LocalDate.of(2031, 1, 1));
		assertNotNull(byMaturity);
		assertEquals(1, byMaturity.size());
	}

}