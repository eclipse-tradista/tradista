package org.eclipse.tradista.core.position.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.AVERAGE_PRICE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.PNL;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.POSITION_DEFINITION_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.QUANTITY;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.REALIZED_PNL;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.UNREALIZED_PNL;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.VALUE_DATETIME;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Operator;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.common.persistence.util.UnaryFunctionExpression;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.position.model.Position;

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

public class PositionSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field POSITION_DEFINITION_ID_FIELD = new Field(POSITION_DEFINITION_ID);

	public static final Field PNL_FIELD = new Field(PNL);

	public static final Field REALIZED_PNL_FIELD = new Field(REALIZED_PNL);

	public static final Field UNREALIZED_PNL_FIELD = new Field(UNREALIZED_PNL);

	public static final Field QUANTITY_FIELD = new Field(QUANTITY);

	public static final Field AVERAGE_PRICE_FIELD = new Field(AVERAGE_PRICE);

	public static final Field VALUE_DATETIME_FIELD = new Field(VALUE_DATETIME);

	private static final Field[] FIELDS = { ID_FIELD, POSITION_DEFINITION_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD,
			UNREALIZED_PNL_FIELD, QUANTITY_FIELD, AVERAGE_PRICE_FIELD, VALUE_DATETIME_FIELD };

	public static final Table POSITION_TABLE = new Table("POSITION", FIELDS);

	public static long savePosition(Position position) {
		ConfigurationBusinessDelegate cbs = new ConfigurationBusinessDelegate();
		boolean exists = position.getId() != 0;
		long positionId = 0;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSavePosition = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, POSITION_TABLE, POSITION_DEFINITION_ID_FIELD,
								PNL_FIELD, REALIZED_PNL_FIELD, UNREALIZED_PNL_FIELD, QUANTITY_FIELD,
								AVERAGE_PRICE_FIELD, VALUE_DATETIME_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, POSITION_TABLE,
								POSITION_DEFINITION_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD, UNREALIZED_PNL_FIELD,
								QUANTITY_FIELD, AVERAGE_PRICE_FIELD, VALUE_DATETIME_FIELD)) {
			bindPositionParameters(stmtSavePosition, position, cbs);
			if (!exists) {
				stmtSavePosition.executeUpdate();
				try (ResultSet generatedKeys = stmtSavePosition.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						positionId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating position failed, no generated key obtained.");
					}
				}
			} else {
				stmtSavePosition.setLong(8, position.getId());
				stmtSavePosition.executeUpdate();
				positionId = position.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return positionId;
	}

	public static void savePositions(List<Position> positions) {
		ConfigurationBusinessDelegate cbs = new ConfigurationBusinessDelegate();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSavePosition = TradistaDBUtil.buildInsertPreparedStatement(con, POSITION_TABLE,
						POSITION_DEFINITION_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD, UNREALIZED_PNL_FIELD,
						QUANTITY_FIELD, AVERAGE_PRICE_FIELD, VALUE_DATETIME_FIELD);
				PreparedStatement stmtUpdatePosition = TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
						POSITION_TABLE, POSITION_DEFINITION_ID_FIELD, PNL_FIELD, REALIZED_PNL_FIELD,
						UNREALIZED_PNL_FIELD, QUANTITY_FIELD, AVERAGE_PRICE_FIELD, VALUE_DATETIME_FIELD)) {
			for (Position position : positions) {
				boolean exists = position.getId() != 0;
				if (!exists) {
					bindPositionParameters(stmtSavePosition, position, cbs);
					stmtSavePosition.addBatch();
				} else {
					bindPositionParameters(stmtUpdatePosition, position, cbs);
					stmtUpdatePosition.setLong(8, position.getId());
					stmtUpdatePosition.addBatch();
				}
			}
			stmtSavePosition.executeBatch();
			stmtUpdatePosition.executeBatch();
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

	public static List<Position> getPositionsByDefinitionAndValueDates(long positionDefinitionId,
			LocalDate valueDateFrom, LocalDate valueDateTo) {
		List<Position> positions = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(POSITION_TABLE));
		if (valueDateFrom != null) {
			TradistaDBUtil.addFilter(sqlQuery, VALUE_DATETIME_FIELD, LocalDateTime.of(valueDateFrom, LocalTime.MIN),
					true);
		}
		if (valueDateTo != null) {
			TradistaDBUtil.addFilter(sqlQuery, VALUE_DATETIME_FIELD, LocalDateTime.of(valueDateTo, LocalTime.MAX),
					false);
		}
		TradistaDBUtil.addFilter(sqlQuery, POSITION_DEFINITION_ID_FIELD, positionDefinitionId);

		try (Connection con = TradistaDB.getConnection();
				Statement stmtGetPositionsByDefinitionAndValueDates = con.createStatement();
				ResultSet results = stmtGetPositionsByDefinitionAndValueDates.executeQuery(sqlQuery.toString())) {
			while (results.next()) {
				if (positions == null) {
					positions = new ArrayList<>();
				}
				positions.add(buildPosition(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return positions;
	}

	public static Position getLastPositionByDefinitionNameAndValueDate(String positionDefinitionName,
			LocalDate valueDate) {
		Position position = null;
		StringBuilder posDefSubQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(PositionDefinitionSQL.ID_FIELD, PositionDefinitionSQL.TABLE));
		TradistaDBUtil.addParameterizedFilter(posDefSubQuery, PositionDefinitionSQL.NAME_FIELD);

		StringBuilder maxDateSubQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(UnaryFunctionExpression.max(VALUE_DATETIME_FIELD), POSITION_TABLE));
		TradistaDBUtil.addQueryFilter(maxDateSubQuery, POSITION_DEFINITION_ID_FIELD, posDefSubQuery.toString(), false);
		TradistaDBUtil.addParameterizedFilter(maxDateSubQuery, VALUE_DATETIME_FIELD, true);
		TradistaDBUtil.addParameterizedFilter(maxDateSubQuery, VALUE_DATETIME_FIELD, false, false);

		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(POSITION_TABLE));
		TradistaDBUtil.addQueryFilter(sqlQuery, VALUE_DATETIME_FIELD, Operator.EQUALS, maxDateSubQuery.toString());
		TradistaDBUtil.addOrderBy(sqlQuery, ID_FIELD);
		sqlQuery.append(" DESC");

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetLastPositionByDefinitionNameAndValueDate = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetLastPositionByDefinitionNameAndValueDate.setString(1, positionDefinitionName);
			stmtGetLastPositionByDefinitionNameAndValueDate.setDate(2, Date.valueOf(valueDate));
			stmtGetLastPositionByDefinitionNameAndValueDate.setDate(3, Date.valueOf(valueDate.plusDays(1)));
			try (ResultSet results = stmtGetLastPositionByDefinitionNameAndValueDate.executeQuery()) {
				if (results.next()) {
					position = buildPosition(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return position;
	}

	private static void bindPositionParameters(PreparedStatement stmt, Position position,
			ConfigurationBusinessDelegate cbs) throws SQLException {
		stmt.setLong(1, position.getPositionDefinition().getId());
		stmt.setBigDecimal(2, position.getPnl().setScale(cbs.getScale(), cbs.getRoundingMode()));
		stmt.setBigDecimal(3, position.getRealizedPnl().setScale(cbs.getScale(), cbs.getRoundingMode()));
		stmt.setBigDecimal(4, position.getUnrealizedPnl().setScale(cbs.getScale(), cbs.getRoundingMode()));
		if (position.getQuantity() != null) {
			stmt.setBigDecimal(5, position.getQuantity().setScale(cbs.getScale(), cbs.getRoundingMode()));
		} else {
			stmt.setNull(5, Types.DECIMAL);
		}
		if (position.getAveragePrice() != null) {
			stmt.setBigDecimal(6, position.getAveragePrice().setScale(cbs.getScale(), cbs.getRoundingMode()));
		} else {
			stmt.setNull(6, Types.DECIMAL);
		}
		stmt.setTimestamp(7, Timestamp.valueOf(position.getValueDateTime()));
	}

	private static Position buildPosition(ResultSet results) throws SQLException {
		Position position = new Position();
		position.setId(results.getLong(ID_FIELD.getName()));
		position.setPnl(results.getBigDecimal(PNL_FIELD.getName()));
		position.setRealizedPnl(results.getBigDecimal(REALIZED_PNL_FIELD.getName()));
		position.setUnrealizedPnl(results.getBigDecimal(UNREALIZED_PNL_FIELD.getName()));
		position.setQuantity(results.getBigDecimal(QUANTITY_FIELD.getName()));
		position.setAveragePrice(results.getBigDecimal(AVERAGE_PRICE_FIELD.getName()));
		position.setPositionDefinition(PositionDefinitionSQL
				.getPositionDefinitionById(results.getLong(POSITION_DEFINITION_ID_FIELD.getName())));
		position.setValueDateTime(results.getTimestamp(VALUE_DATETIME_FIELD.getName()).toLocalDateTime());
		return position;
	}

}