package org.eclipse.tradista.core.daycountconvention.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;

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

public class DayCountConventionSQL {

	public static final Table DAY_COUNT_CONVENTION_TABLE = new Table("DAY_COUNT_CONVENTION");
	public static final Field ID_FIELD = DAY_COUNT_CONVENTION_TABLE.addField(ID);
	public static final Field NAME_FIELD = DAY_COUNT_CONVENTION_TABLE.addField(NAME);

	public static DayCountConvention getDayCountConventionById(long id) {
		DayCountConvention dayCountConvention = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(DAY_COUNT_CONVENTION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetDayCountConventionById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetDayCountConventionById.setLong(1, id);
			try (ResultSet results = stmtGetDayCountConventionById.executeQuery()) {
				while (results.next()) {
					dayCountConvention = buildDayCountConvention(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return dayCountConvention;
	}

	public static Set<DayCountConvention> getAllDayCountConventions() {
		Set<DayCountConvention> dayCountConventions = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllDayCountConventions = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(DAY_COUNT_CONVENTION_TABLE));
				ResultSet results = stmtGetAllDayCountConventions.executeQuery()) {
			while (results.next()) {
				if (dayCountConventions == null) {
					dayCountConventions = new TreeSet<>();
				}
				dayCountConventions.add(buildDayCountConvention(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return dayCountConventions;
	}

	private static DayCountConvention buildDayCountConvention(ResultSet results) throws SQLException {
		DayCountConvention dayCountConvention = new DayCountConvention(results.getString(NAME_FIELD.getName()));
		dayCountConvention.setId(results.getLong(ID_FIELD.getName()));
		return dayCountConvention;
	}

}