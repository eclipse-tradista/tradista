package org.eclipse.tradista.core.currency.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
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

class CurrencySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Calendar cal;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM CURRENCY", "DELETE FROM WEEK_END",
				"DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		cal = new Calendar("TGT");
		cal.setName("Target");
		CalendarSQL.saveCalendar(cal);
	}

	@Test
	void testSaveAndGetCurrency() {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		eur.setNonDeliverable(false);
		eur.setCalendar(cal);
		long eurId = CurrencySQL.saveCurrency(eur);
		assertTrue(eurId > 0);

		assertEquals("Euro", CurrencySQL.getCurrencyById(eurId).getName());
		assertEquals("EUR", CurrencySQL.getCurrencyByName("Euro").getIsoCode());
		assertEquals("Euro", CurrencySQL.getCurrencyByIsoCode("EUR").getName());
	}

	@Test
	void testCurrencyExistsAndUpdate() {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		eur.setCalendar(cal);
		long eurId = CurrencySQL.saveCurrency(eur);

		assertTrue(CurrencySQL.currencyExists("EUR"));
		assertFalse(CurrencySQL.currencyExists("XXX"));

		eur.setName("Euro Updated");
		CurrencySQL.saveCurrency(eur);
		assertEquals("Euro Updated", CurrencySQL.getCurrencyById(eurId).getName());
	}

	@Test
	void testGetAllDeliverableAndNonDeliverableCurrencies() {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		eur.setNonDeliverable(false);
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Currency brl = new Currency("BRL");
		brl.setName("Brazilian Real");
		brl.setNonDeliverable(true);
		brl.setFixingDateOffset(2);
		brl.setCalendar(cal);
		CurrencySQL.saveCurrency(brl);

		Set<Currency> all = CurrencySQL.getAllCurrencies();
		assertNotNull(all);
		assertEquals(2, all.size());
		assertEquals(1, CurrencySQL.getDeliverableCurrencies().size());
		assertEquals(1, CurrencySQL.getNonDeliverableCurrencies().size());
	}

}