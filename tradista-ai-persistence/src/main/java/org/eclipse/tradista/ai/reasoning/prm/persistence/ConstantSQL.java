package org.eclipse.tradista.ai.reasoning.prm.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Join;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;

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

public class ConstantSQL {

	public static final Field CONSTANT_ID_FIELD = new Field("CONSTANT_ID");

	public static final Table CONSTANT_TABLE = new Table("CONSTANT", new Field[] { CONSTANT_ID_FIELD });

	private static final Join VALUE_CONSTANT_JOIN = Join.innerEq(CONSTANT_TABLE, VariableSQL.VALUE_ID_FIELD,
			CONSTANT_ID_FIELD);

	private static final Field[] SELECT_FIELDS = { VariableSQL.VALUE_ID_FIELD, VariableSQL.VALUE_NAME_FIELD,
			VariableSQL.VALUE_TYPE_FIELD };

	public static long saveConstant(Constant constant) {
		long constantId = 0;
		boolean exists = constant.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveValue = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, VariableSQL.VALUE_TABLE,
								VariableSQL.VALUE_TYPE_FIELD, VariableSQL.VALUE_NAME_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, VariableSQL.VALUE_ID_FIELD,
								VariableSQL.VALUE_TABLE, VariableSQL.VALUE_TYPE_FIELD, VariableSQL.VALUE_NAME_FIELD);
				PreparedStatement stmtSaveConstant = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, CONSTANT_TABLE, CONSTANT_ID_FIELD)
						: null) {
			stmtSaveValue.setString(1, constant.getType().getName());
			stmtSaveValue.setString(2, constant.getName());
			if (exists) {
				stmtSaveValue.setLong(3, constant.getId());
			}
			stmtSaveValue.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveValue.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						constantId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating constant failed, no generated key obtained.");
					}
				}
				stmtSaveConstant.setLong(1, constantId);
				stmtSaveConstant.executeUpdate();
			} else {
				constantId = constant.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		constant.setId(constantId);
		return constantId;
	}

	public static Constant getConstantByNameAndType(String name, Type type) {
		Constant constant = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, VariableSQL.VALUE_TABLE, VALUE_CONSTANT_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, VariableSQL.VALUE_NAME_FIELD);
		TradistaDBUtil.addParameterizedFilter(sqlQuery, VariableSQL.VALUE_TYPE_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetConstantByNameAndType = con.prepareStatement(sqlQuery.toString())) {
			stmtGetConstantByNameAndType.setString(1, name);
			stmtGetConstantByNameAndType.setString(2, type.getName());
			try (ResultSet results = stmtGetConstantByNameAndType.executeQuery()) {
				while (results.next()) {
					constant = buildConstant(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return constant;
	}

	public static Constant getConstantById(long id) {
		Constant constant = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, VariableSQL.VALUE_TABLE, VALUE_CONSTANT_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, VariableSQL.VALUE_ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetConstantById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetConstantById.setLong(1, id);
			try (ResultSet results = stmtGetConstantById.executeQuery()) {
				while (results.next()) {
					constant = buildConstant(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return constant;
	}

	private static Constant buildConstant(ResultSet results) throws SQLException {
		Constant constant = new Constant(new Type(results.getString(VariableSQL.VALUE_TYPE_FIELD.getName())),
				results.getString(VariableSQL.VALUE_NAME_FIELD.getName()));
		constant.setId(results.getLong(VariableSQL.VALUE_ID_FIELD.getName()));
		return constant;
	}

}