package org.eclipse.tradista.core.daterule.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.DayOfWeek;
import java.time.Month;
import java.time.Period;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.daterollconvention.model.DateRollingConvention;
import org.eclipse.tradista.core.daterule.model.DateRule;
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

class DateRuleSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"DATE_RULE.sql", "DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql", "MONTH.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Calendar cal;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM MONTH",
				"DELETE FROM DATE_RULE_SUB_DATE_RULE", "DELETE FROM DATE_RULE_CALENDAR", "DELETE FROM DATE_RULE",
				"DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		cal = new Calendar("DR_CAL");
		cal.setName("DR Calendar");
		CalendarSQL.saveCalendar(cal);
	}

	@Test
	void testSaveGetAndUpdateSimpleDateRule() throws Exception {
		DateRule simple = new DateRule("IMM_3RD_WED");
		simple.setDateRollingConvention(DateRollingConvention.ACTUAL);
		simple.setPosition("3rd");
		simple.setDay(DayOfWeek.WEDNESDAY);
		simple.setDateOffset((short) 0);
		simple.setMonths(Set.of(Month.MARCH, Month.JUNE));
		simple.setCalendars(Set.of(cal));
		long simpleId = DateRuleSQL.saveDateRule(simple);
		assertTrue(simpleId > 0);

		DateRule loaded = DateRuleSQL.getDateRuleById(simpleId);
		assertNotNull(loaded);
		assertEquals(DateRollingConvention.ACTUAL, loaded.getDateRollingConvention());
		assertEquals(2, loaded.getMonths().size());
		assertEquals(1, loaded.getCalendars().size());

		loaded.setDateOffset((short) 2);
		DateRuleSQL.saveDateRule(loaded);
		assertEquals((short) 2, DateRuleSQL.getDateRuleByName("IMM_3RD_WED").getDateOffset());
	}

	@Test
	void testSaveAndGetSequenceDateRuleAndAll() throws Exception {
		DateRule simple = new DateRule("IMM_3RD_WED");
		simple.setDateRollingConvention(DateRollingConvention.ACTUAL);
		simple.setPosition("3rd");
		simple.setDay(DayOfWeek.WEDNESDAY);
		DateRuleSQL.saveDateRule(simple);

		DateRule seq = new DateRule("SEQ_RULE");
		seq.setSequence(true);
		seq.setSteps(List.of(new DateRule.Step(1, simple, Period.ofMonths(3))));
		long seqId = DateRuleSQL.saveDateRule(seq);
		assertTrue(seqId > 0);

		DateRule loadedSeq = DateRuleSQL.getDateRuleById(seqId);
		assertNotNull(loadedSeq);
		assertTrue(loadedSeq.isSequence());
		assertEquals(1, loadedSeq.getSteps().size());

		Set<DateRule> all = DateRuleSQL.getAllDateRules();
		assertNotNull(all);
		assertEquals(2, all.size());
	}

}