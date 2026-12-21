package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionCallSQL;
import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionSQL;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityLaw;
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

public class ProbabilityLawSQL {

	public static final Table PROBABILITY_LAW_TABLE = new Table("PROBABILITY_LAW");
	public static final Field ID_FIELD = PROBABILITY_LAW_TABLE.addField(ID);
	public static final Field FUNCTION_CALL_ID_FIELD = PROBABILITY_LAW_TABLE.addField("FUNCTION_CALL_ID");
	public static final Field PROBABILITY_DISTRIBUTION_ID_FIELD = PROBABILITY_LAW_TABLE
			.addField("PROBABILITY_DISTRIBUTION_ID");

	private static final Field[] FIELDS = { ID_FIELD, FUNCTION_CALL_ID_FIELD, PROBABILITY_DISTRIBUTION_ID_FIELD };

	private static final Join PL_FC_JOIN = Join.innerEq(FunctionCallSQL.FUNCTION_CALL_TABLE, FUNCTION_CALL_ID_FIELD,
			FunctionCallSQL.ID_FIELD);

	private static final Join FC_FUNC_JOIN = Join.innerEq(FunctionSQL.FUNCTION_TABLE, FunctionCallSQL.FUNCTION_ID_FIELD,
			FunctionSQL.ID_FIELD);

	public static long saveProbabilityLaw(ProbabilityLaw probabilityLaw) {
		long probabilityLawId = 0;
		boolean exists = probabilityLaw.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveProbabilityLaw = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, PROBABILITY_LAW_TABLE,
								FUNCTION_CALL_ID_FIELD, PROBABILITY_DISTRIBUTION_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, PROBABILITY_LAW_TABLE,
								FUNCTION_CALL_ID_FIELD, PROBABILITY_DISTRIBUTION_ID_FIELD)) {
			long functionCallId = FunctionCallSQL.saveFunctionCall(probabilityLaw.getFunction());
			if (exists) {
				stmtSaveProbabilityLaw.setLong(3, probabilityLaw.getId());
			}
			long probabilityDistributionId = ProbabilityDistributionSQL
					.saveProbabilityDistribution(probabilityLaw.getProbabilityDistribution());
			stmtSaveProbabilityLaw.setLong(1, functionCallId);
			stmtSaveProbabilityLaw.setLong(2, probabilityDistributionId);
			stmtSaveProbabilityLaw.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveProbabilityLaw.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						probabilityLawId = generatedKeys.getLong(1);
						probabilityLaw.setId(probabilityLawId);
					} else {
						throw new SQLException("Creating probability law failed, no generated key obtained.");
					}
				}
			} else {
				probabilityLawId = probabilityLaw.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return probabilityLawId;
	}

	public static ProbabilityLaw getProbabilityLawByProbabilityDistributionId(long probabilityDistributionId) {
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(PROBABILITY_LAW_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, PROBABILITY_DISTRIBUTION_ID_FIELD);
		return getProbabilityLaw(sqlQuery.toString(), stmt -> stmt.setLong(1, probabilityDistributionId));
	}

	public static ProbabilityLaw getProbabilityLawByFunctionName(String name) {
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(FIELDS, PROBABILITY_LAW_TABLE, PL_FC_JOIN, FC_FUNC_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, FunctionSQL.NAME_FIELD);
		return getProbabilityLaw(sqlQuery.toString(), stmt -> stmt.setString(1, name));
	}

	public static ProbabilityLaw getProbabilityLawById(long id) {
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(PROBABILITY_LAW_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		return getProbabilityLaw(sqlQuery.toString(), stmt -> stmt.setLong(1, id));
	}

	@FunctionalInterface
	private interface StatementBinder {
		void bind(PreparedStatement stmt) throws SQLException;
	}

	private static ProbabilityLaw getProbabilityLaw(String sqlQuery, StatementBinder binder) {
		ProbabilityLaw pLaw = null;
		try (Connection con = TradistaDB.getConnection(); PreparedStatement stmt = con.prepareStatement(sqlQuery)) {
			binder.bind(stmt);
			try (ResultSet results = stmt.executeQuery()) {
				while (results.next()) {
					pLaw = new ProbabilityLaw();
					pLaw.setId(results.getLong(ID_FIELD.getName()));
					pLaw.setFunction(
							FunctionCallSQL.getFunctionCallById(results.getLong(FUNCTION_CALL_ID_FIELD.getName())));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return pLaw;
	}

}