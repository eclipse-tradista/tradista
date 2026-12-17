package org.eclipse.tradista.security.gcrepo.persistence;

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
import org.eclipse.tradista.security.bond.model.Bond;
import org.eclipse.tradista.security.bond.persistence.BondSQL;
import org.eclipse.tradista.security.gcrepo.model.GCBasket;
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

class GCBasketSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "INDEX.sql", "BOND.sql",
			"EQUITY.sql", "GCBASKET.sql", "GCBASKET_SECURITY.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Bond bond;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM GCBASKET_SECURITY",
				"DELETE FROM GCBASKET", "DELETE FROM EQUITY", "DELETE FROM BOND", "DELETE FROM INDEX",
				"DELETE FROM SECURITY", "DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE",
				"DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("GCB_CAL");
		cal.setName("GCB Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity issuer = new LegalEntity("GCB_ISSUER");
		issuer.setLongName("GCB Issuer");
		issuer.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(issuer);

		bond = Bond.builder(exchange, "FR0000111111").build();
		bond.setIssuer(issuer);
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

	private GCBasket createSampleBasket(String name) {
		GCBasket basket = new GCBasket();
		basket.setName(name);
		basket.setSecurities(Set.of(bond));
		return basket;
	}

	@Test
	void testSaveAndGetById() {
		long id = GCBasketSQL.saveGCBasket(createSampleBasket("EUR_GOV_BASKET"));
		assertTrue(id > 0);

		GCBasket loaded = GCBasketSQL.getGCBasketById(id);
		assertNotNull(loaded);
		assertEquals("EUR_GOV_BASKET", loaded.getName());
		assertEquals(1, loaded.getSecurities().size());
	}

	@Test
	void testUpdateAndGetByName() {
		long id = GCBasketSQL.saveGCBasket(createSampleBasket("EUR_GOV_BASKET_1"));

		GCBasket loaded = GCBasketSQL.getGCBasketById(id);
		loaded.setName("EUR_GOV_BASKET_UPD");
		GCBasketSQL.saveGCBasket(loaded);

		GCBasket byName = GCBasketSQL.getGCBasketByName("EUR_GOV_BASKET_UPD");
		assertNotNull(byName);
		assertEquals(id, byName.getId());
	}

	@Test
	void testGetAll() {
		GCBasketSQL.saveGCBasket(createSampleBasket("EUR_GOV_BASKET_ALL"));

		Set<GCBasket> all = GCBasketSQL.getAllGCBaskets();
		assertNotNull(all);
		assertEquals(1, all.size());
	}

}