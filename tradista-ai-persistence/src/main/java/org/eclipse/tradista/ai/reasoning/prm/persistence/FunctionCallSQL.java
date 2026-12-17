package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.FunctionCall;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.model.Value;
import org.eclipse.tradista.ai.reasoning.prm.model.Variable;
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

public class FunctionCallSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field FUNCTION_ID_FIELD = new Field("FUNCTION_ID");

	public static final Table FUNCTION_CALL_TABLE = new Table("FUNCTION_CALL",
			new Field[] { ID_FIELD, FUNCTION_ID_FIELD });

	public static final Field FCV_FUNCTION_CALL_ID_FIELD = new Field("FUNCTION_CALL_ID");

	public static final Field FCV_VALUE_ID_FIELD = new Field("VALUE_ID");

	public static final Field FCV_POSITION_FIELD = new Field("POSITION");

	public static final Table FUNCTION_CALL_VALUE_TABLE = new Table("FUNCTION_CALL_VALUE",
			new Field[] { FCV_FUNCTION_CALL_ID_FIELD, FCV_VALUE_ID_FIELD, FCV_POSITION_FIELD });

	private static final Join FCV_VARIABLE_JOIN = Join.leftOuterEq(VariableSQL.VARIABLE_TABLE, FCV_VALUE_ID_FIELD,
			VariableSQL.VARIABLE_ID_FIELD);

	private static final Join FCV_CONSTANT_JOIN = Join.leftOuterEq(ConstantSQL.CONSTANT_TABLE, FCV_VALUE_ID_FIELD,
			ConstantSQL.CONSTANT_ID_FIELD);

	private static final Join FCV_VALUE_JOIN = Join.leftOuterEq(VariableSQL.VALUE_TABLE, FCV_VALUE_ID_FIELD,
			VariableSQL.VALUE_ID_FIELD);

	private static final Field[] FCV_SELECT_FIELDS = { FCV_VALUE_ID_FIELD, VariableSQL.VARIABLE_ID_FIELD,
			ConstantSQL.CONSTANT_ID_FIELD, VariableSQL.VALUE_TYPE_FIELD, VariableSQL.VALUE_NAME_FIELD };

	public static long saveFunctionCall(FunctionCall functionCall) {
		long functionCallId = 0;
		boolean exists = functionCall.getId() != 0;
		boolean hasParams = functionCall.getParameters() != null && !functionCall.getParameters().isEmpty();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFunctionCall = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, FUNCTION_CALL_TABLE, FUNCTION_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, FUNCTION_CALL_TABLE,
								FUNCTION_ID_FIELD);
				PreparedStatement stmtDeleteFunctionCallValue = exists
						? TradistaDBUtil.buildDeletePreparedStatement(con, FUNCTION_CALL_VALUE_TABLE,
								FCV_FUNCTION_CALL_ID_FIELD)
						: null;
				PreparedStatement stmtSaveFunctionCallValue = hasParams
						? TradistaDBUtil.buildInsertPreparedStatement(con, FUNCTION_CALL_VALUE_TABLE,
								FCV_FUNCTION_CALL_ID_FIELD, FCV_VALUE_ID_FIELD, FCV_POSITION_FIELD)
						: null) {
			if (exists) {
				stmtSaveFunctionCall.setLong(2, functionCall.getId());
			}
			stmtSaveFunctionCall.setLong(1, functionCall.getFunction().getId());
			stmtSaveFunctionCall.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveFunctionCall.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						functionCallId = generatedKeys.getLong(1);
						functionCall.setId(functionCallId);
					} else {
						throw new SQLException("Creating function call failed, no generated key obtained.");
					}
				}
			} else {
				functionCallId = functionCall.getId();
				stmtDeleteFunctionCallValue.setLong(1, functionCallId);
				stmtDeleteFunctionCallValue.executeUpdate();
			}

			if (hasParams) {
				int position = 1;
				for (Value value : functionCall.getParameters()) {
					stmtSaveFunctionCallValue.setLong(1, functionCallId);
					stmtSaveFunctionCallValue.setLong(2, value.getId());
					stmtSaveFunctionCallValue.setLong(3, position);
					stmtSaveFunctionCallValue.addBatch();
					position++;
				}
				stmtSaveFunctionCallValue.executeBatch();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return functionCallId;
	}

	public static boolean deleteFunctionCall(long functionCallId) {
		boolean bDeleted = false;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtDeleteFunctionCallValue = TradistaDBUtil.buildDeletePreparedStatement(con,
						FUNCTION_CALL_VALUE_TABLE, FCV_FUNCTION_CALL_ID_FIELD);
				PreparedStatement stmtDeleteFunctionCall = TradistaDBUtil.buildDeletePreparedStatement(con,
						FUNCTION_CALL_TABLE, ID_FIELD)) {
			stmtDeleteFunctionCallValue.setLong(1, functionCallId);
			stmtDeleteFunctionCallValue.executeUpdate();

			stmtDeleteFunctionCall.setLong(1, functionCallId);
			stmtDeleteFunctionCall.executeUpdate();

			bDeleted = true;
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return bDeleted;
	}

	public static FunctionCall getFunctionCallById(long id) {
		FunctionCall functionCall = null;
		StringBuilder fcQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(FUNCTION_CALL_TABLE));
		TradistaDBUtil.addParameterizedFilter(fcQuery, ID_FIELD);

		StringBuilder fcvQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(FCV_SELECT_FIELDS,
				FUNCTION_CALL_VALUE_TABLE, FCV_VARIABLE_JOIN, FCV_CONSTANT_JOIN, FCV_VALUE_JOIN));
		TradistaDBUtil.addParameterizedFilter(fcvQuery, FCV_FUNCTION_CALL_ID_FIELD);
		TradistaDBUtil.addOrderBy(fcvQuery, FCV_POSITION_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFunctionCallById = con.prepareStatement(fcQuery.toString());
				PreparedStatement stmtGetFunctionCallValuesByFunctionCallId = con
						.prepareStatement(fcvQuery.toString())) {
			stmtGetFunctionCallById.setLong(1, id);
			try (ResultSet results = stmtGetFunctionCallById.executeQuery()) {
				while (results.next()) {
					functionCall = new FunctionCall();
					functionCall.setId(results.getLong(ID_FIELD.getName()));
					functionCall.setFunction(FunctionSQL.getFunctionById(results.getLong(FUNCTION_ID_FIELD.getName())));
				}
			}

			if (functionCall == null) {
				return null;
			}

			stmtGetFunctionCallValuesByFunctionCallId.setLong(1, id);
			try (ResultSet results = stmtGetFunctionCallValuesByFunctionCallId.executeQuery()) {
				Set<Value> parameters = new LinkedHashSet<>();
				while (results.next()) {
					Value value;
					if (results.getLong(VariableSQL.VARIABLE_ID_FIELD.getName()) != 0) {
						value = new Variable(new Type(results.getString(VariableSQL.VALUE_TYPE_FIELD.getName())),
								results.getString(VariableSQL.VALUE_NAME_FIELD.getName()));
						value.setId(results.getLong(VariableSQL.VARIABLE_ID_FIELD.getName()));
					} else {
						value = new Constant(new Type(results.getString(VariableSQL.VALUE_TYPE_FIELD.getName())),
								results.getString(VariableSQL.VALUE_NAME_FIELD.getName()));
						value.setId(results.getLong(ConstantSQL.CONSTANT_ID_FIELD.getName()));
					}
					parameters.add(value);
				}
				functionCall.setParameters(parameters);
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return functionCall;
	}

}