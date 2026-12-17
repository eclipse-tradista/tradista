package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.model.Value;
import org.eclipse.tradista.ai.reasoning.prm.model.Variable;
import org.eclipse.tradista.ai.reasoning.prm.persistence.ConstantSQL;
import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionCallSQL;
import org.eclipse.tradista.ai.reasoning.prm.persistence.VariableSQL;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Operator;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Predicate;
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

public class PredicateSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field FUNCTION_CALL_ID_FIELD = new Field("FUNCTION_CALL_ID");

	public static final Field OPERATOR_FIELD = new Field("OPERATOR");

	public static final Field VALUE_ID_FIELD = new Field("VALUE_ID");

	public static final Field RESULT_FIELD = new Field("RESULT");

	private static final Field[] FIELDS = { ID_FIELD, FUNCTION_CALL_ID_FIELD, OPERATOR_FIELD, VALUE_ID_FIELD,
			RESULT_FIELD };

	public static final Table PREDICATE_TABLE = new Table("PREDICATE", FIELDS);

	private static final Join PREDICATE_VARIABLE_JOIN = Join.leftOuterEq(VariableSQL.VARIABLE_TABLE, VALUE_ID_FIELD,
			VariableSQL.VARIABLE_ID_FIELD);

	private static final Join PREDICATE_CONSTANT_JOIN = Join.leftOuterEq(ConstantSQL.CONSTANT_TABLE, VALUE_ID_FIELD,
			ConstantSQL.CONSTANT_ID_FIELD);

	private static final Join PREDICATE_VALUE_JOIN = Join.leftOuterEq(VariableSQL.VALUE_TABLE, VALUE_ID_FIELD,
			VariableSQL.VALUE_ID_FIELD);

	private static final Field[] SELECT_FIELDS = { ID_FIELD, FUNCTION_CALL_ID_FIELD, OPERATOR_FIELD, VALUE_ID_FIELD,
			RESULT_FIELD, VariableSQL.VARIABLE_ID_FIELD, ConstantSQL.CONSTANT_ID_FIELD, VariableSQL.VALUE_TYPE_FIELD,
			VariableSQL.VALUE_NAME_FIELD };

	public static long savePredicate(Predicate predicate) {
		long predicateId = 0;
		boolean exists = predicate.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSavePredicate = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, PREDICATE_TABLE, FUNCTION_CALL_ID_FIELD,
								OPERATOR_FIELD, VALUE_ID_FIELD, RESULT_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, PREDICATE_TABLE,
								FUNCTION_CALL_ID_FIELD, OPERATOR_FIELD, VALUE_ID_FIELD, RESULT_FIELD)) {
			if (exists) {
				stmtSavePredicate.setLong(5, predicate.getId());
			}
			long functionCallId = FunctionCallSQL.saveFunctionCall(predicate.getFunctionCall());
			stmtSavePredicate.setLong(1, functionCallId);
			stmtSavePredicate.setString(2, predicate.getOperator().name());
			stmtSavePredicate.setLong(3, predicate.getValue().getId());
			stmtSavePredicate.setBoolean(4, predicate.isResult());
			stmtSavePredicate.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSavePredicate.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						predicateId = generatedKeys.getLong(1);
						predicate.setId(predicateId);
					} else {
						throw new SQLException("Creating predicate failed, no generated key obtained.");
					}
				}
			} else {
				predicateId = predicate.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return predicateId;
	}

	public static boolean deletePredicate(Predicate predicate) {
		boolean bDeleted = false;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtDeletePredicate = TradistaDBUtil.buildDeletePreparedStatement(con,
						PREDICATE_TABLE, ID_FIELD)) {
			stmtDeletePredicate.setLong(1, predicate.getId());
			stmtDeletePredicate.executeUpdate();
			bDeleted = FunctionCallSQL.deleteFunctionCall(predicate.getFunctionCall().getId());
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return bDeleted;
	}

	public static Predicate getPredicateById(long id) {
		Predicate predicate = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, PREDICATE_TABLE,
				PREDICATE_VARIABLE_JOIN, PREDICATE_CONSTANT_JOIN, PREDICATE_VALUE_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetPredicateById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetPredicateById.setLong(1, id);
			try (ResultSet results = stmtGetPredicateById.executeQuery()) {
				while (results.next()) {
					predicate = new Predicate();
					predicate.setId(results.getLong(ID_FIELD.getName()));
					predicate.setFunctionCall(
							FunctionCallSQL.getFunctionCallById(results.getLong(FUNCTION_CALL_ID_FIELD.getName())));
					predicate.setOperator(Operator.valueOf(results.getString(OPERATOR_FIELD.getName())));
					predicate.setResult(results.getBoolean(RESULT_FIELD.getName()));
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
					predicate.setValue(value);
				}
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return predicate;
	}

}