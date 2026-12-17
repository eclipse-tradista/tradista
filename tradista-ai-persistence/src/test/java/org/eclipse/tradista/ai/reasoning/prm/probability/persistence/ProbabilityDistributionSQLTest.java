package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;

import org.eclipse.tradista.ai.reasoning.prm.probability.model.ComplexProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.NormalProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityDistribution;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedStatic;

/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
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

class ProbabilityDistributionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql"))
			.addScripts("VALUE.sql", "VARIABLE.sql", "CONSTANT.sql", "FUNCTION.sql", "PARAMETER.sql",
					"FUNCTION_CALL.sql", "FUNCTION_CALL_VALUE.sql", "PREDICATE.sql", "PROBABILITY_DISTRIBUTION.sql",
					"NORMAL_PROBABILITY_DISTRIBUTION.sql", "COMPLEX_PROBABILITY_DISTRIBUTION.sql", "IF_EXPRESSION.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM IF_EXPRESSION",
				"DELETE FROM COMPLEX_PROBABILITY_DISTRIBUTION", "DELETE FROM NORMAL_PROBABILITY_DISTRIBUTION",
				"DELETE FROM PROBABILITY_DISTRIBUTION", "DELETE FROM PREDICATE", "DELETE FROM FUNCTION_CALL_VALUE",
				"DELETE FROM FUNCTION_CALL", "DELETE FROM PARAMETER", "DELETE FROM \"FUNCTION\"",
				"DELETE FROM VARIABLE", "DELETE FROM CONSTANT", "DELETE FROM VALUE");
	}

	@Test
	void testSaveGetAndDeleteNormalDistribution() {
		NormalProbabilityDistribution normal = new NormalProbabilityDistribution((short) 15, (short) 4);
		long normalId = ProbabilityDistributionSQL.saveProbabilityDistribution(normal);
		assertTrue(normalId > 0);

		ProbabilityDistribution loadedNormal = ProbabilityDistributionSQL.getProbabilityDistributionById(normalId);
		assertNotNull(loadedNormal);
		assertTrue(loadedNormal instanceof NormalProbabilityDistribution);
		assertEquals(15.0, ((NormalProbabilityDistribution) loadedNormal).getRealDistributon().getNumericalMean(),
				0.001);

		assertTrue(ProbabilityDistributionSQL.deleteProbabilityDistribution(loadedNormal));
		assertNull(ProbabilityDistributionSQL.getProbabilityDistributionById(normalId));
	}

	@Test
	void testSaveGetAndDeleteComplexDistribution() {
		ComplexProbabilityDistribution complex = new ComplexProbabilityDistribution();
		long complexId = ProbabilityDistributionSQL.saveProbabilityDistribution(complex);
		assertTrue(complexId > 0);

		ProbabilityDistribution loadedComplex = ProbabilityDistributionSQL.getProbabilityDistributionById(complexId);
		assertNotNull(loadedComplex);
		assertTrue(loadedComplex instanceof ComplexProbabilityDistribution);
		assertTrue(ProbabilityDistributionSQL.deleteProbabilityDistribution(loadedComplex));
	}

}