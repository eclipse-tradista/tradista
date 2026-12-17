package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.TYPE;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.Parameter;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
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

public class FunctionSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field NAME_FIELD = new Field(NAME);

	public static final Field RETURN_TYPE_FIELD = new Field("RETURN_TYPE");

	public static final Table FUNCTION_TABLE = new Table("\"FUNCTION\"",
			new Field[] { ID_FIELD, NAME_FIELD, RETURN_TYPE_FIELD });

	public static final Field PARAM_ID_FIELD = new Field(ID);

	public static final Field PARAM_POSITION_FIELD = new Field("POSITION");

	public static final Field PARAM_TYPE_FIELD = new Field(TYPE);

	public static final Field PARAM_FUNCTION_ID_FIELD = new Field("FUNCTION_ID");

	public static final Table PARAMETER_TABLE = new Table("PARAMETER",
			new Field[] { PARAM_ID_FIELD, PARAM_POSITION_FIELD, PARAM_TYPE_FIELD, PARAM_FUNCTION_ID_FIELD });

	private static String buildParametersByFunctionIdQuery() {
		StringBuilder sql = new StringBuilder(TradistaDBUtil.buildSelectQuery(PARAMETER_TABLE));
		TradistaDBUtil.addParameterizedFilter(sql, PARAM_FUNCTION_ID_FIELD);
		TradistaDBUtil.addOrderBy(sql, PARAM_POSITION_FIELD);
		return sql.toString();
	}

	public static long saveFunction(Function function) {
		long functionId = 0;
		boolean exists = function.getId() != 0;
		boolean hasParams = function.getParameters() != null && !function.getParameters().isEmpty();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFunction = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, FUNCTION_TABLE, NAME_FIELD,
								RETURN_TYPE_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, FUNCTION_TABLE, NAME_FIELD,
								RETURN_TYPE_FIELD);
				PreparedStatement stmtDeleteParameter = exists
						? TradistaDBUtil.buildDeletePreparedStatement(con, PARAMETER_TABLE, PARAM_FUNCTION_ID_FIELD)
						: null;
				PreparedStatement stmtSaveParameter = hasParams
						? TradistaDBUtil.buildInsertPreparedStatement(con, PARAMETER_TABLE, PARAM_POSITION_FIELD,
								PARAM_TYPE_FIELD, PARAM_FUNCTION_ID_FIELD)
						: null) {
			if (exists) {
				stmtSaveFunction.setLong(3, function.getId());
			}
			stmtSaveFunction.setString(1, function.getName());
			stmtSaveFunction.setString(2, function.getReturnType().getName());
			stmtSaveFunction.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveFunction.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						functionId = generatedKeys.getLong(1);
						function.setId(functionId);
					} else {
						throw new SQLException("Creating function failed, no generated key obtained.");
					}
				}
			} else {
				functionId = function.getId();
				stmtDeleteParameter.setLong(1, functionId);
				stmtDeleteParameter.executeUpdate();
			}

			if (hasParams) {
				int position = 1;
				for (Parameter param : function.getParameters()) {
					stmtSaveParameter.setLong(1, position);
					stmtSaveParameter.setString(2, param.getType().getName());
					stmtSaveParameter.setLong(3, functionId);
					stmtSaveParameter.addBatch();
					position++;
				}
				stmtSaveParameter.executeBatch();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return functionId;
	}

	public static Function getFunctionById(long id) {
		return getFunctionByField(ID_FIELD, stmt -> stmt.setLong(1, id));
	}

	public static Function getFunctionByName(String name) {
		return getFunctionByField(NAME_FIELD, stmt -> stmt.setString(1, name));
	}

	@FunctionalInterface
	private interface StatementBinder {
		void bind(PreparedStatement stmt) throws SQLException;
	}

	private static Function getFunctionByField(Field filterField, StatementBinder binder) {
		Function function = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(FUNCTION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, filterField);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFunction = con.prepareStatement(sqlQuery.toString());
				PreparedStatement stmtGetParametersByFunctionId = con
						.prepareStatement(buildParametersByFunctionIdQuery())) {
			binder.bind(stmtGetFunction);
			try (ResultSet results = stmtGetFunction.executeQuery()) {
				while (results.next()) {
					function = new Function(results.getString(NAME_FIELD.getName()));
					function.setId(results.getLong(ID_FIELD.getName()));
					function.setReturnType(new Type(results.getString(RETURN_TYPE_FIELD.getName())));
				}
			}

			if (function == null) {
				return null;
			}

			stmtGetParametersByFunctionId.setLong(1, function.getId());
			try (ResultSet results = stmtGetParametersByFunctionId.executeQuery()) {
				while (results.next()) {
					Parameter param = new Parameter(function, results.getShort(PARAM_POSITION_FIELD.getName()));
					param.setId(results.getLong(PARAM_ID_FIELD.getName()));
					param.setType(new Type(results.getString(PARAM_TYPE_FIELD.getName())));
					function.addParameter(param);
				}
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return function;
	}

}