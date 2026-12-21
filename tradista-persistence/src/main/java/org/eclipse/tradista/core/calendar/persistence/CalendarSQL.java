package org.eclipse.tradista.core.calendar.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CALENDAR_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CODE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.DATE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;

/********************************************************************************
 * Copyright (c) 2015 Olivier Asuncion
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

public class CalendarSQL {

	public static final Table CALENDAR_TABLE = new Table("CALENDAR");
	public static final Field ID_FIELD = CALENDAR_TABLE.addField(ID);
	public static final Field CODE_FIELD = CALENDAR_TABLE.addField(CODE);
	public static final Field NAME_FIELD = CALENDAR_TABLE.addField(NAME);

	public static final Table HOLIDAY_TABLE = new Table("HOLIDAY");
	public static final Field HOLIDAY_DATE_FIELD = HOLIDAY_TABLE.addField(DATE);
	public static final Field HOLIDAY_CALENDAR_ID_FIELD = HOLIDAY_TABLE.addField(CALENDAR_ID);

	public static final Table WEEK_END_TABLE = new Table("WEEK_END");
	public static final Field WEEK_END_DAY_FIELD = WEEK_END_TABLE.addField("DAY");
	public static final Field WEEK_END_CALENDAR_ID_FIELD = WEEK_END_TABLE.addField(CALENDAR_ID);

	private static String buildHolidaysByCalendarIdQuery() {
		StringBuilder sql = new StringBuilder(TradistaDBUtil.buildSelectQuery(HOLIDAY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sql, HOLIDAY_CALENDAR_ID_FIELD);
		return sql.toString();
	}

	private static String buildWeekEndByCalendarIdQuery() {
		StringBuilder sql = new StringBuilder(TradistaDBUtil.buildSelectQuery(WEEK_END_TABLE));
		TradistaDBUtil.addParameterizedFilter(sql, WEEK_END_CALENDAR_ID_FIELD);
		return sql.toString();
	}

	public static Calendar getCalendarById(long id) {
		return getCalendarByField(ID_FIELD, stmt -> stmt.setLong(1, id));
	}

	public static Calendar getCalendarByCode(String code) {
		return getCalendarByField(CODE_FIELD, stmt -> stmt.setString(1, code));
	}

	public static Calendar getCalendarByName(String name) {
		return getCalendarByField(NAME_FIELD, stmt -> stmt.setString(1, name));
	}

	@FunctionalInterface
	private interface StatementBinder {
		void bind(PreparedStatement stmt) throws SQLException;
	}

	private static Calendar getCalendarByField(Field filterField, StatementBinder binder) {
		Calendar calendar = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(CALENDAR_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, filterField);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetCalendar = con.prepareStatement(sqlQuery.toString());
				PreparedStatement stmtGetHolidaysByCalendarId = con.prepareStatement(buildHolidaysByCalendarIdQuery());
				PreparedStatement stmtGetWeekEndByCalendarId = con.prepareStatement(buildWeekEndByCalendarIdQuery())) {
			binder.bind(stmtGetCalendar);
			try (ResultSet results = stmtGetCalendar.executeQuery()) {
				while (results.next()) {
					calendar = buildCalendar(results, stmtGetHolidaysByCalendarId, stmtGetWeekEndByCalendarId);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return calendar;
	}

	public static Set<Calendar> getAllCalendars() {
		Set<Calendar> calendars = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetCalendars = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(CALENDAR_TABLE));
				PreparedStatement stmtGetHolidaysByCalendarId = con.prepareStatement(buildHolidaysByCalendarIdQuery());
				PreparedStatement stmtGetWeekEndByCalendarId = con.prepareStatement(buildWeekEndByCalendarIdQuery());
				ResultSet results = stmtGetCalendars.executeQuery()) {
			while (results.next()) {
				if (calendars == null) {
					calendars = new HashSet<>();
				}
				calendars.add(buildCalendar(results, stmtGetHolidaysByCalendarId, stmtGetWeekEndByCalendarId));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return calendars;
	}

	public static Set<String> getAllCalendarCodes() {
		Set<String> codes = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetCalendarCodes = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(CODE_FIELD, CALENDAR_TABLE));
				ResultSet results = stmtGetCalendarCodes.executeQuery()) {
			while (results.next()) {
				if (codes == null) {
					codes = new HashSet<>();
				}
				codes.add(results.getString(CODE_FIELD.getName()));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return codes;
	}

	public static long saveCalendar(Calendar calendar) {
		long calendarId = 0;
		// 1. Check if the calendar already exists
		boolean exists = calendar.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveWeekEndByCalendarId = (calendar.getWeekEnd() != null)
						? TradistaDBUtil.buildInsertPreparedStatement(con, WEEK_END_TABLE, WEEK_END_DAY_FIELD,
								WEEK_END_CALENDAR_ID_FIELD)
						: null;
				PreparedStatement stmtSaveHolidaysByCalendarId = (calendar.getHolidays() != null)
						? TradistaDBUtil.buildInsertPreparedStatement(con, HOLIDAY_TABLE, HOLIDAY_DATE_FIELD,
								HOLIDAY_CALENDAR_ID_FIELD)
						: null) {
			if (!exists) {
				// The calendar doesn't exist
				try (PreparedStatement stmtSaveCalendar = TradistaDBUtil.buildInsertPreparedStatement(con,
						CALENDAR_TABLE, CODE_FIELD, NAME_FIELD)) {
					stmtSaveCalendar.setString(1, calendar.getCode());
					stmtSaveCalendar.setString(2, calendar.getName());
					stmtSaveCalendar.executeUpdate();
					try (ResultSet generatedKeys = stmtSaveCalendar.getGeneratedKeys()) {
						if (generatedKeys.next()) {
							calendarId = generatedKeys.getLong(1);
						} else {
							throw new SQLException("Creating calendar failed, no generated key obtained.");
						}
					}
				}
			} else {
				// The calendar already exists.
				calendarId = calendar.getId();
				// 1. Delete holidays and week ends linked to this calendar.
				try (PreparedStatement stmtDeleteWeekEndByCalendarId = TradistaDBUtil.buildDeletePreparedStatement(con,
						WEEK_END_TABLE, WEEK_END_CALENDAR_ID_FIELD);
						PreparedStatement stmtDeleteHolidaysByCalendarId = TradistaDBUtil
								.buildDeletePreparedStatement(con, HOLIDAY_TABLE, HOLIDAY_CALENDAR_ID_FIELD);
						PreparedStatement stmtUpdateCalendarByCalendarId = TradistaDBUtil
								.buildUpdatePreparedStatement(con, ID_FIELD, CALENDAR_TABLE, NAME_FIELD)) {
					stmtDeleteWeekEndByCalendarId.setLong(1, calendarId);
					stmtDeleteWeekEndByCalendarId.executeUpdate();
					stmtDeleteHolidaysByCalendarId.setLong(1, calendarId);
					stmtDeleteHolidaysByCalendarId.executeUpdate();
					// 2. Update the calendar
					stmtUpdateCalendarByCalendarId.setString(1, calendar.getName());
					stmtUpdateCalendarByCalendarId.setLong(2, calendarId);
					stmtUpdateCalendarByCalendarId.executeUpdate();
				}
			}
			// 3. Insert week end and holidays new values
			saveCalendarDetails(calendar, calendarId, stmtSaveWeekEndByCalendarId, stmtSaveHolidaysByCalendarId);
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		calendar.setId(calendarId);
		return calendarId;
	}

	public static long[] saveCalendars(Set<Calendar> calendars) {
		return saveOrUpdateCalendars(calendars, false);
	}

	public static long[] addHolidays(Set<Calendar> calendars) {
		return saveOrUpdateCalendars(calendars, true);
	}

	private static long[] saveOrUpdateCalendars(Set<Calendar> calendars, boolean mergeHolidays) {
		// First, we retrieve the existing calendars, because we don't want to
		// delete their weekend and name
		// This because Copp Clark data don't contain name and week end, only
		// holidays.
		List<Calendar> calToSave = new ArrayList<>(calendars.size());
		long[] ids = new long[calendars.size()];
		int i = 0;
		for (Calendar cal : calendars) {
			Calendar existingCalendar = getCalendarByCode(cal.getCode());
			if (existingCalendar != null) {
				if (existingCalendar.getName() != null) {
					cal.setName(existingCalendar.getName());
				}
				if (existingCalendar.getWeekEnd() != null) {
					cal.setWeekEnd(existingCalendar.getWeekEnd());
				}
				if (mergeHolidays && existingCalendar.getHolidays() != null) {
					cal.addHolidays(existingCalendar.getHolidays());
				}
			}
			calToSave.add(cal);
		}
		for (Calendar cal : calToSave) {
			ids[i++] = saveCalendar(cal);
		}
		return ids;
	}

	private static Calendar buildCalendar(ResultSet results, PreparedStatement stmtGetHolidaysByCalendarId,
			PreparedStatement stmtGetWeekEndByCalendarId) throws SQLException {
		Calendar calendar = new Calendar(results.getString(CODE_FIELD.getName()));
		long id = results.getLong(ID_FIELD.getName());
		calendar.setId(id);
		calendar.setName(results.getString(NAME_FIELD.getName()));
		stmtGetHolidaysByCalendarId.setLong(1, id);
		stmtGetWeekEndByCalendarId.setLong(1, id);
		try (ResultSet holidaysResults = stmtGetHolidaysByCalendarId.executeQuery();
				ResultSet weekEndResults = stmtGetWeekEndByCalendarId.executeQuery()) {
			Set<DayOfWeek> weekEnd = new HashSet<>();
			Set<LocalDate> nonBusinessDays = new HashSet<>();
			while (holidaysResults.next()) {
				nonBusinessDays.add(holidaysResults.getDate(HOLIDAY_DATE_FIELD.getName()).toLocalDate());
			}
			while (weekEndResults.next()) {
				weekEnd.add(DayOfWeek.valueOf(weekEndResults.getString(WEEK_END_DAY_FIELD.getName())));
			}
			if (!weekEnd.isEmpty()) {
				calendar.setWeekEnd(weekEnd);
			}
			if (!nonBusinessDays.isEmpty()) {
				calendar.setHolidays(nonBusinessDays);
			}
		}
		return calendar;
	}

	private static void saveCalendarDetails(Calendar calendar, long calendarId,
			PreparedStatement stmtSaveWeekEndByCalendarId, PreparedStatement stmtSaveHolidaysByCalendarId)
			throws SQLException {
		if (calendar.getWeekEnd() != null) {
			for (DayOfWeek day : calendar.getWeekEnd()) {
				stmtSaveWeekEndByCalendarId.clearParameters();
				stmtSaveWeekEndByCalendarId.setString(1, day.name());
				stmtSaveWeekEndByCalendarId.setLong(2, calendarId);
				stmtSaveWeekEndByCalendarId.addBatch();
			}
			stmtSaveWeekEndByCalendarId.executeBatch();
		}
		if (calendar.getHolidays() != null) {
			for (LocalDate date : calendar.getHolidays()) {
				stmtSaveHolidaysByCalendarId.clearParameters();
				stmtSaveHolidaysByCalendarId.setDate(1, java.sql.Date.valueOf(date));
				stmtSaveHolidaysByCalendarId.setLong(2, calendarId);
				stmtSaveHolidaysByCalendarId.addBatch();
			}
			stmtSaveHolidaysByCalendarId.executeBatch();
		}
	}

}