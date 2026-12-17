package org.eclipse.tradista.core.dailypnl.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CALENDAR_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.PNL;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.POSITION_DEFINITION_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.REALIZED_PNL;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.UNREALIZED_PNL;

import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.dailypnl.model.DailyPnl;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.position.persistence.PositionDefinitionSQL;

/********************************************************************************
 * Copyright (c) 2016 Olivier Asuncion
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

public class DailyPnlSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field POSITION_DEFINITION_ID_FIELD = new Field(POSITION_DEFINITION_ID);

	public static final Field CALENDAR_ID_FIELD = new Field(CALENDAR_ID);

	public static final Field PNL_FIELD = new Field(PNL);

	public static final Field REALIZED_PNL_FIELD = new Field(REALIZED_PNL);

	public static final Field UNREALIZED_PNL_FIELD = new Field(UNREALIZED_PNL);

	public static final Field VALUE_DATE_FIELD = new Field("VALUE_DATE");

	private static final Field[] FIELDS = { ID_FIELD, POSITION_DEFINITION_ID_FIELD, CALENDAR_ID_FIELD, PNL_FIELD,
			REALIZED_PNL_FIELD, UNREALIZED_PNL_FIELD, VALUE_DATE_FIELD };

	public static final Table DAILY_PNL_TABLE = new Table("DAILY_PNL", FIELDS);

	public static long saveDailyPnl(DailyPnl dailyPnl) {
		ConfigurationBusinessDelegate configurationBusinessDelegate = new ConfigurationBusinessDelegate();
		boolean exists = dailyPnl.getId() != 0;
		long dailyPnlId = 0;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveDailyPnl = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, DAILY_PNL_TABLE,
								POSITION_DEFINITION_ID_FIELD, CALENDAR_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD,
								UNREALIZED_PNL_FIELD, VALUE_DATE_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, DAILY_PNL_TABLE,
								POSITION_DEFINITION_ID_FIELD, CALENDAR_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD,
								UNREALIZED_PNL_FIELD, VALUE_DATE_FIELD)) {
			short scale = configurationBusinessDelegate.getScale();
			RoundingMode roundingMode = configurationBusinessDelegate.getRoundingMode();
			stmtSaveDailyPnl.setLong(1, dailyPnl.getPositionDefinition().getId());
			stmtSaveDailyPnl.setLong(2, dailyPnl.getCalendar().getId());
			// Derby does not support decimal with a precision greater than 31.
			stmtSaveDailyPnl.setBigDecimal(3, dailyPnl.getPnl().setScale(scale, roundingMode));
			stmtSaveDailyPnl.setBigDecimal(4, dailyPnl.getRealizedPnl().setScale(scale, roundingMode));
			stmtSaveDailyPnl.setBigDecimal(5, dailyPnl.getUnrealizedPnl().setScale(scale, roundingMode));
			stmtSaveDailyPnl.setDate(6, Date.valueOf(dailyPnl.getValueDate()));
			if (!exists) {
				stmtSaveDailyPnl.executeUpdate();
				try (ResultSet generatedKeys = stmtSaveDailyPnl.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						dailyPnlId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating daily pnl failed, no generated key obtained.");
					}
				}
			} else {
				stmtSaveDailyPnl.setLong(7, dailyPnl.getId());
				stmtSaveDailyPnl.executeUpdate();
				dailyPnlId = dailyPnl.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		dailyPnl.setId(dailyPnlId);
		return dailyPnlId;
	}

	public static DailyPnl getDailyPnlByPositionDefinitionCalendarAndValueDate(PositionDefinition positionDefinition,
			Calendar calendar, LocalDate valueDate) {
		DailyPnl dailyPnl = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(DAILY_PNL_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, POSITION_DEFINITION_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(sqlQuery, CALENDAR_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(sqlQuery, VALUE_DATE_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetDailyPnlByPositionDefinitionCalendarAndValueDate = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetDailyPnlByPositionDefinitionCalendarAndValueDate.setLong(1, positionDefinition.getId());
			stmtGetDailyPnlByPositionDefinitionCalendarAndValueDate.setLong(2, calendar.getId());
			stmtGetDailyPnlByPositionDefinitionCalendarAndValueDate.setDate(3, Date.valueOf(valueDate));
			try (ResultSet results = stmtGetDailyPnlByPositionDefinitionCalendarAndValueDate.executeQuery()) {
				while (results.next()) {
					dailyPnl = buildDailyPnl(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return dailyPnl;
	}

	public static Set<DailyPnl> getDailyPnlsByPositionDefinitionCalendarAndValueDate(long positionDefinitionId,
			String calendarCode, LocalDate valueDateFrom, LocalDate valueDateTo) {
		Set<DailyPnl> dailyPnls = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(DAILY_PNL_TABLE));
		TradistaDBUtil.addFilter(sqlQuery, POSITION_DEFINITION_ID_FIELD, positionDefinitionId);
		if (!StringUtils.isEmpty(calendarCode)) {
			StringBuilder subQuery = new StringBuilder(
					TradistaDBUtil.buildSelectQuery(CalendarSQL.ID_FIELD, CalendarSQL.CALENDAR_TABLE));
			TradistaDBUtil.addFilter(subQuery, CalendarSQL.CODE_FIELD, calendarCode);
			TradistaDBUtil.addQueryFilter(sqlQuery, CALENDAR_ID_FIELD, subQuery.toString(), false);
		}
		TradistaDBUtil.addFilter(sqlQuery, VALUE_DATE_FIELD, valueDateFrom, true);
		TradistaDBUtil.addFilter(sqlQuery, VALUE_DATE_FIELD, valueDateTo, false);

		try (Connection con = TradistaDB.getConnection();
				Statement stmtGetDailyPnlsByPositionDefinitionCalendarAndValueDate = con.createStatement();
				ResultSet results = stmtGetDailyPnlsByPositionDefinitionCalendarAndValueDate
						.executeQuery(sqlQuery.toString())) {
			while (results.next()) {
				if (dailyPnls == null) {
					dailyPnls = new HashSet<>();
				}
				dailyPnls.add(buildDailyPnl(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return dailyPnls;
	}

	private static DailyPnl buildDailyPnl(ResultSet results) throws SQLException {
		DailyPnl dailyPnl = new DailyPnl(
				PositionDefinitionSQL
						.getPositionDefinitionById(results.getLong(POSITION_DEFINITION_ID_FIELD.getName())),
				CalendarSQL.getCalendarById(results.getLong(CALENDAR_ID_FIELD.getName())),
				results.getDate(VALUE_DATE_FIELD.getName()).toLocalDate());
		dailyPnl.setId(results.getLong(ID_FIELD.getName()));
		dailyPnl.setPnl(results.getBigDecimal(PNL_FIELD.getName()));
		dailyPnl.setRealizedPnl(results.getBigDecimal(REALIZED_PNL_FIELD.getName()));
		dailyPnl.setUnrealizedPnl(results.getBigDecimal(UNREALIZED_PNL_FIELD.getName()));
		return dailyPnl;
	}

}