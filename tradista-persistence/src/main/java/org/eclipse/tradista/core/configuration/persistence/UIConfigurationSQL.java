package org.eclipse.tradista.core.configuration.persistence;

import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.common.persistence.util.UnaryFunctionExpression;
import org.eclipse.tradista.core.configuration.model.UIConfiguration;
import org.eclipse.tradista.core.user.model.User;

/********************************************************************************
 * Copyright (c) 2017 Olivier Asuncion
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

public class UIConfigurationSQL {

	public static final Field DECIMAL_SEPARATOR_FIELD = new Field("DECIMAL_SEPARATOR");

	public static final Field GROUPING_SEPARATOR_FIELD = new Field("GROUPING_SEPARATOR");

	public static final Field ROUNDING_MODE_FIELD = new Field("ROUNDING_MODE");

	public static final Field DECIMAL_DIGITS_FIELD = new Field("DECIMAL_DIGITS");

	public static final Field STYLE_FIELD = new Field("STYLE");

	public static final Field USER_ID_FIELD = new Field("USER_ID");

	private static final Field[] FIELDS = { DECIMAL_SEPARATOR_FIELD, GROUPING_SEPARATOR_FIELD, ROUNDING_MODE_FIELD,
			DECIMAL_DIGITS_FIELD, STYLE_FIELD, USER_ID_FIELD };

	public static final Table UI_CONFIGURATION_TABLE = new Table("UI_CONFIGURATION", FIELDS);

	public static UIConfiguration getUIConfiguration(User user) {
		UIConfiguration uiConfiguration = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(UI_CONFIGURATION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, USER_ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetUIConfiguration = con.prepareStatement(sqlQuery.toString())) {
			stmtGetUIConfiguration.setLong(1, user.getId());
			try (ResultSet results = stmtGetUIConfiguration.executeQuery()) {
				while (results.next()) {
					uiConfiguration = new UIConfiguration(user);
					DecimalFormat uiDecimalFormat = new DecimalFormat();
					uiDecimalFormat.setParseBigDecimal(true);
					DecimalFormatSymbols dfs = new DecimalFormatSymbols();
					String decimalSeparator = results.getString(DECIMAL_SEPARATOR_FIELD.getName());
					dfs.setDecimalSeparator(decimalSeparator.charAt(0));
					String groupingSeparator = results.getString(GROUPING_SEPARATOR_FIELD.getName());
					dfs.setGroupingSeparator(groupingSeparator.charAt(0));
					uiDecimalFormat.setDecimalFormatSymbols(dfs);
					short decimalDigits = results.getShort(DECIMAL_DIGITS_FIELD.getName());
					if (decimalDigits != 0) {
						uiDecimalFormat.setMaximumFractionDigits(decimalDigits);
					}
					String roundingMode = results.getString(ROUNDING_MODE_FIELD.getName());
					if (roundingMode != null) {
						uiDecimalFormat.setRoundingMode(RoundingMode.valueOf(roundingMode));
					}
					uiConfiguration.setDecimalFormat(uiDecimalFormat);
					uiConfiguration.setStyle(results.getString(STYLE_FIELD.getName()));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return uiConfiguration;
	}

	public static void saveUIConfiguration(UIConfiguration uiConfiguration) {
		String countSql = TradistaDBUtil.buildSelectQuery(new UnaryFunctionExpression(USER_ID_FIELD, "COUNT"),
				UI_CONFIGURATION_TABLE);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtCountUIConfiguration = con.prepareStatement(countSql);
				ResultSet results = stmtCountUIConfiguration.executeQuery()) {
			short count = 0;
			while (results.next()) {
				count = results.getShort(1);
			}
			try (PreparedStatement stmtSaveUIConfiguration = (count > 0)
					? TradistaDBUtil.buildUpdatePreparedStatement(con, (Field) null, UI_CONFIGURATION_TABLE,
							DECIMAL_SEPARATOR_FIELD, GROUPING_SEPARATOR_FIELD, ROUNDING_MODE_FIELD,
							DECIMAL_DIGITS_FIELD, STYLE_FIELD, USER_ID_FIELD)
					: TradistaDBUtil.buildInsertPreparedStatement(con, UI_CONFIGURATION_TABLE, DECIMAL_SEPARATOR_FIELD,
							GROUPING_SEPARATOR_FIELD, ROUNDING_MODE_FIELD, DECIMAL_DIGITS_FIELD, STYLE_FIELD,
							USER_ID_FIELD)) {
				stmtSaveUIConfiguration.setString(1, String
						.valueOf(uiConfiguration.getDecimalFormat().getDecimalFormatSymbols().getDecimalSeparator()));
				stmtSaveUIConfiguration.setString(2, String
						.valueOf(uiConfiguration.getDecimalFormat().getDecimalFormatSymbols().getGroupingSeparator()));
				if (uiConfiguration.getDecimalFormat().getRoundingMode() != null) {
					stmtSaveUIConfiguration.setString(3, uiConfiguration.getDecimalFormat().getRoundingMode().name());
				} else {
					stmtSaveUIConfiguration.setNull(3, java.sql.Types.VARCHAR);
				}
				if (uiConfiguration.getDecimalFormat().getMaximumFractionDigits() != 0) {
					stmtSaveUIConfiguration.setShort(4,
							(short) uiConfiguration.getDecimalFormat().getMaximumFractionDigits());
				} else {
					stmtSaveUIConfiguration.setNull(4, java.sql.Types.VARCHAR);
				}
				stmtSaveUIConfiguration.setString(5, uiConfiguration.getStyle());
				stmtSaveUIConfiguration.setLong(6, uiConfiguration.getUser().getId());
				stmtSaveUIConfiguration.executeUpdate();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

}