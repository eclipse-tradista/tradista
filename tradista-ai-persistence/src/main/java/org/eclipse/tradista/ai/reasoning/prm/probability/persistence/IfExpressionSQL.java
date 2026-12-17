package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;

import org.eclipse.tradista.ai.reasoning.prm.probability.model.IfExpression;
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

public class IfExpressionSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD = new Field(
			"COMPLEX_PROBABILITY_DISTRIBUTION_ID");

	public static final Field POSITION_FIELD = new Field("POSITION");

	public static final Field PREDICATE_ID_FIELD = new Field("PREDICATE_ID");

	public static final Field IF_CLAUSE_ID_FIELD = new Field("IF_CLAUSE_ID");

	public static final Field ELSE_CLAUSE_ID_FIELD = new Field("ELSE_CLAUSE_ID");

	private static final Field[] FIELDS = { ID_FIELD, COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD, POSITION_FIELD,
			PREDICATE_ID_FIELD, IF_CLAUSE_ID_FIELD, ELSE_CLAUSE_ID_FIELD };

	public static final Table IF_EXPRESSION_TABLE = new Table("IF_EXPRESSION", FIELDS);

	public static boolean deleteIfExpressions(Set<IfExpression> ifExpressions) {
		if (ifExpressions == null || ifExpressions.isEmpty()) {
			return true;
		}
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtDeleteIfExpression = TradistaDBUtil.buildDeletePreparedStatement(con,
						IF_EXPRESSION_TABLE, ID_FIELD)) {
			for (IfExpression expression : ifExpressions) {
				stmtDeleteIfExpression.setLong(1, expression.getId());
				stmtDeleteIfExpression.executeUpdate();
				ProbabilityDistributionSQL.deleteProbabilityDistribution(expression.getIfClause());
				ProbabilityDistributionSQL.deleteProbabilityDistribution(expression.getElseClause());
				PredicateSQL.deletePredicate(expression.getCondition());
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return true;
	}

	public static long saveIfExpression(IfExpression ifExpression) {
		long ifExpressionId = 0;
		boolean exists = ifExpression.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveIfExpression = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, IF_EXPRESSION_TABLE,
								COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD, POSITION_FIELD, PREDICATE_ID_FIELD,
								IF_CLAUSE_ID_FIELD, ELSE_CLAUSE_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, IF_EXPRESSION_TABLE,
								COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD, POSITION_FIELD, PREDICATE_ID_FIELD,
								IF_CLAUSE_ID_FIELD, ELSE_CLAUSE_ID_FIELD)) {
			if (exists) {
				stmtSaveIfExpression.setLong(6, ifExpression.getId());
			}
			stmtSaveIfExpression.setLong(1, ifExpression.getComplexProbabilityDistribution().getId());
			stmtSaveIfExpression.setShort(2, ifExpression.getPosition());
			stmtSaveIfExpression.setLong(3, PredicateSQL.savePredicate(ifExpression.getCondition()));
			stmtSaveIfExpression.setLong(4,
					ProbabilityDistributionSQL.saveProbabilityDistribution(ifExpression.getIfClause()));
			stmtSaveIfExpression.setLong(5,
					ProbabilityDistributionSQL.saveProbabilityDistribution(ifExpression.getElseClause()));
			stmtSaveIfExpression.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveIfExpression.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						ifExpressionId = generatedKeys.getLong(1);
						ifExpression.setId(ifExpressionId);
					} else {
						throw new SQLException("Creating if expression failed, no generated key obtained.");
					}
				}
			} else {
				ifExpressionId = ifExpression.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return ifExpressionId;
	}

	public static IfExpression getIfExpression(long id) {
		IfExpression ifExpression = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(IF_EXPRESSION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetIfExpressionById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetIfExpressionById.setLong(1, id);
			try (ResultSet results = stmtGetIfExpressionById.executeQuery()) {
				while (results.next()) {
					ifExpression = new IfExpression();
					ifExpression.setId(results.getLong(ID_FIELD.getName()));
					ifExpression.setPosition(results.getShort(POSITION_FIELD.getName()));
					ifExpression
							.setCondition(PredicateSQL.getPredicateById(results.getLong(PREDICATE_ID_FIELD.getName())));
					ifExpression.setIfClause(ProbabilityDistributionSQL
							.getProbabilityDistributionById(results.getLong(IF_CLAUSE_ID_FIELD.getName())));
					ifExpression.setElseClause(ProbabilityDistributionSQL
							.getProbabilityDistributionById(results.getLong(ELSE_CLAUSE_ID_FIELD.getName())));
				}
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return ifExpression;
	}

}