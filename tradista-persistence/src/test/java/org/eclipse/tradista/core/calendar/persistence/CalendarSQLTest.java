package org.eclipse.tradista.core.calendar.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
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

class CalendarSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM HOLIDAY", "DELETE FROM WEEK_END",
				"DELETE FROM CALENDAR");
	}

	@Test
	void testSaveAndGetCalendarByCode() {
		Calendar cal = new Calendar("PAR");
		cal.setName("Paris");
		cal.setWeekEnd(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
		cal.setHolidays(Set.of(LocalDate.of(2026, 1, 1)));

		long id = CalendarSQL.saveCalendar(cal);
		assertTrue(id > 0);

		Calendar loaded = CalendarSQL.getCalendarByCode("PAR");
		assertNotNull(loaded);
		assertEquals("Paris", loaded.getName());
		assertEquals(2, loaded.getWeekEnd().size());
		assertEquals(1, loaded.getHolidays().size());
	}

	@Test
	void testUpdateAndGetCalendarByIdAndCodes() {
		Calendar cal = new Calendar("PAR");
		cal.setName("Paris");
		cal.setHolidays(Set.of(LocalDate.of(2026, 1, 1)));
		long id = CalendarSQL.saveCalendar(cal);

		cal.setName("Paris Updated");
		cal.setHolidays(Set.of(LocalDate.of(2026, 12, 25)));
		CalendarSQL.saveCalendar(cal);

		Calendar reloaded = CalendarSQL.getCalendarById(id);
		assertEquals("Paris Updated", reloaded.getName());
		assertTrue(reloaded.getHolidays().contains(LocalDate.of(2026, 12, 25)));
		assertTrue(CalendarSQL.getAllCalendarCodes().contains("PAR"));
	}

}