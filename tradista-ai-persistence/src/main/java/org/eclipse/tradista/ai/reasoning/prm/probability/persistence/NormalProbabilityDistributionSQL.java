package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.eclipse.tradista.ai.reasoning.prm.probability.model.ContinuousProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.NormalProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityDistribution;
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

public class NormalProbabilityDistributionSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field PROBABILITY_DISTRIBUTION_ID_FIELD = new Field("PROBABILITY_DISTRIBUTION_ID");

	public static final Field MEAN_FIELD = new Field("MEAN");

	public static final Field VARIANCE_FIELD = new Field("VARIANCE");

	private static final Field[] FIELDS = { PROBABILITY_DISTRIBUTION_ID_FIELD, MEAN_FIELD, VARIANCE_FIELD };

	public static final Table NORMAL_PROBABILITY_DISTRIBUTION_TABLE = new Table("NORMAL_PROBABILITY_DISTRIBUTION",
			FIELDS);

	public static long saveNormalProbabilityDistribution(ContinuousProbabilityDistribution probabilityDistribution) {
		long normalProbabilityDistributionId = 0;
		boolean exists = probabilityDistribution.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveProbabilityDistribution = (!exists)
						? con.prepareStatement("INSERT INTO PROBABILITY_DISTRIBUTION VALUES (DEFAULT)",
								Statement.RETURN_GENERATED_KEYS)
						: null;
				PreparedStatement stmtSaveNormalProbabilityDistribution = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, NORMAL_PROBABILITY_DISTRIBUTION_TABLE,
								MEAN_FIELD, VARIANCE_FIELD, PROBABILITY_DISTRIBUTION_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, PROBABILITY_DISTRIBUTION_ID_FIELD,
								NORMAL_PROBABILITY_DISTRIBUTION_TABLE, MEAN_FIELD, VARIANCE_FIELD)) {
			if (!exists) {
				stmtSaveProbabilityDistribution.executeUpdate();
				try (ResultSet generatedKeys = stmtSaveProbabilityDistribution.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						normalProbabilityDistributionId = generatedKeys.getLong(1);
						probabilityDistribution.setId(normalProbabilityDistributionId);
					} else {
						throw new SQLException(
								"Creating normal probability distribution failed, no generated key obtained.");
					}
				}
				stmtSaveNormalProbabilityDistribution.setLong(3, normalProbabilityDistributionId);
			} else {
				normalProbabilityDistributionId = probabilityDistribution.getId();
				stmtSaveNormalProbabilityDistribution.setLong(3, probabilityDistribution.getId());
			}
			stmtSaveNormalProbabilityDistribution.setBigDecimal(1,
					new BigDecimal(probabilityDistribution.getRealDistributon().getNumericalMean()));
			stmtSaveNormalProbabilityDistribution.setBigDecimal(2,
					new BigDecimal(probabilityDistribution.getRealDistributon().getNumericalVariance()));
			stmtSaveNormalProbabilityDistribution.executeUpdate();

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return normalProbabilityDistributionId;
	}

	public static boolean deleteNormalProbabilityDistribution(long probabilityDistributionId) {
		boolean bDeleted = false;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtDeleteNormalProbabilityDistribution = TradistaDBUtil.buildDeletePreparedStatement(
						con, NORMAL_PROBABILITY_DISTRIBUTION_TABLE, PROBABILITY_DISTRIBUTION_ID_FIELD);
				PreparedStatement stmtDeleteProbabilityDistribution = TradistaDBUtil.buildDeletePreparedStatement(con,
						ProbabilityDistributionSQL.PROBABILITY_DISTRIBUTION_TABLE,
						ProbabilityDistributionSQL.ID_FIELD)) {
			stmtDeleteNormalProbabilityDistribution.setLong(1, probabilityDistributionId);
			stmtDeleteNormalProbabilityDistribution.executeUpdate();

			stmtDeleteProbabilityDistribution.setLong(1, probabilityDistributionId);
			stmtDeleteProbabilityDistribution.executeUpdate();

			bDeleted = true;
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return bDeleted;
	}

	public static ProbabilityDistribution getNormalProbabilityDistributionById(long id) {
		NormalProbabilityDistribution normalProbabilityDistribution = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(NORMAL_PROBABILITY_DISTRIBUTION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, PROBABILITY_DISTRIBUTION_ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetNormalProbabilityDistributionById = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetNormalProbabilityDistributionById.setLong(1, id);
			try (ResultSet results = stmtGetNormalProbabilityDistributionById.executeQuery()) {
				while (results.next()) {
					double sd = Math.sqrt(results.getBigDecimal(VARIANCE_FIELD.getName()).doubleValue());
					double mean = results.getBigDecimal(MEAN_FIELD.getName()).doubleValue();
					normalProbabilityDistribution = new NormalProbabilityDistribution((short) mean, (short) sd);
					normalProbabilityDistribution.setId(results.getLong(PROBABILITY_DISTRIBUTION_ID_FIELD.getName()));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return normalProbabilityDistribution;
	}

}