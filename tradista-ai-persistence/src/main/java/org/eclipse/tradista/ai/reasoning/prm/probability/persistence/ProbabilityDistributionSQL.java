package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.probability.model.ComplexProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ContinuousProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityDistribution;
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

public class ProbabilityDistributionSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Table PROBABILITY_DISTRIBUTION_TABLE = new Table("PROBABILITY_DISTRIBUTION",
			new Field[] { ID_FIELD });

	public static final Field CONTINUOUS_PROBABILITY_DISTRIBUTION_ID_FIELD = new Field(
			"CONTINUOUS_PROBABILITY_DISTRIBUTION_ID");

	public static final Table CONTINUOUS_PROBABILITY_DISTRIBUTION_TABLE = new Table(
			"CONTINUOUS_PROBABILITY_DISTRIBUTION", new Field[] { CONTINUOUS_PROBABILITY_DISTRIBUTION_ID_FIELD });

	private static final Join PD_COMPLEX_JOIN = Join.leftOuterEq(
			ComplexProbabilityDistributionSQL.COMPLEX_PROBABILITY_DISTRIBUTION_TABLE, ID_FIELD,
			ComplexProbabilityDistributionSQL.COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD);

	private static final Join PD_CONTINUOUS_JOIN = Join.leftOuterEq(CONTINUOUS_PROBABILITY_DISTRIBUTION_TABLE, ID_FIELD,
			CONTINUOUS_PROBABILITY_DISTRIBUTION_ID_FIELD);

	private static final Field[] SELECT_FIELDS = { ID_FIELD,
			ComplexProbabilityDistributionSQL.COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD };

	public static long saveProbabilityDistribution(ProbabilityDistribution probabilityDistribution) {
		long probabilityDistributionId;
		if (probabilityDistribution instanceof ComplexProbabilityDistribution) {
			probabilityDistributionId = ComplexProbabilityDistributionSQL
					.saveComplexProbabilityDistribution((ComplexProbabilityDistribution) probabilityDistribution);
		} else {
			// TODO So far, only continuous probability distribution are managed
			// Question: do we keep the 'instanceof' mechanism ?
			probabilityDistributionId = NormalProbabilityDistributionSQL
					.saveNormalProbabilityDistribution((ContinuousProbabilityDistribution) probabilityDistribution);
		}
		return probabilityDistributionId;
	}

	public static boolean deleteProbabilityDistribution(ProbabilityDistribution probabilityDistribution) {
		boolean bDeleted;
		if (probabilityDistribution instanceof ComplexProbabilityDistribution) {
			bDeleted = ComplexProbabilityDistributionSQL
					.deleteComplexProbabilityDistribution((ComplexProbabilityDistribution) probabilityDistribution);
		} else {
			// TODO So far, only continuous probability distribution are managed
			// Question: do we keep the 'instanceof' mechanism ?
			bDeleted = NormalProbabilityDistributionSQL
					.deleteNormalProbabilityDistribution(probabilityDistribution.getId());
		}
		return bDeleted;
	}

	public static ProbabilityDistribution getProbabilityDistributionById(long id) {
		ProbabilityDistribution probabilityDistribution = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, PROBABILITY_DISTRIBUTION_TABLE, PD_COMPLEX_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetProbabilityDistributionById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetProbabilityDistributionById.setLong(1, id);
			try (ResultSet results = stmtGetProbabilityDistributionById.executeQuery()) {
				while (results.next()) {
					long complexId = results.getLong(
							ComplexProbabilityDistributionSQL.COMPLEX_PROBABILITY_DISTRIBUTION_ID_FIELD.getName());
					if (complexId != 0) {
						probabilityDistribution = ComplexProbabilityDistributionSQL
								.getComplexProbabilityDistributionById(complexId);
					} else {
						probabilityDistribution = NormalProbabilityDistributionSQL
								.getNormalProbabilityDistributionById(results.getLong(ID_FIELD.getName()));
					}
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return probabilityDistribution;
	}

}