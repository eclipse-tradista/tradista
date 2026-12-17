package org.eclipse.tradista.core.exchange.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.exchange.model.Exchange;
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

class ExchangeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "EXCHANGE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Calendar cal;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM EXCHANGE", "DELETE FROM WEEK_END",
				"DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		cal = new Calendar("PAR_EX");
		cal.setName("Paris Exchange Cal");
		CalendarSQL.saveCalendar(cal);
	}

	@Test
	void testSaveAndGetExchange() {
		Exchange ex = new Exchange("XPAR");
		ex.setName("Euronext Paris");
		ex.setOtc(false);
		ex.setCalendar(cal);
		long id = ExchangeSQL.saveExchange(ex);
		assertTrue(id > 0);

		Exchange byId = ExchangeSQL.getExchangeById(id);
		assertNotNull(byId);
		assertEquals("Euronext Paris", byId.getName());
		assertEquals(id, ExchangeSQL.getExchangeByCode("XPAR").getId());
		assertEquals(id, ExchangeSQL.getExchangeByName("Euronext Paris").getId());
	}

	@Test
	void testUpdateExchangeAndGetAll() {
		Exchange ex = new Exchange("XPAR");
		ex.setName("Euronext Paris");
		ex.setOtc(false);
		ex.setCalendar(cal);
		long id = ExchangeSQL.saveExchange(ex);

		ex.setName("Euronext Paris Updated");
		ex.setOtc(true);
		ExchangeSQL.saveExchange(ex);

		Exchange updated = ExchangeSQL.getExchangeById(id);
		assertEquals("Euronext Paris Updated", updated.getName());
		assertTrue(updated.isOtc());

		Set<Exchange> all = ExchangeSQL.getAllExchanges();
		assertNotNull(all);
		assertEquals(1, all.size());
	}

}