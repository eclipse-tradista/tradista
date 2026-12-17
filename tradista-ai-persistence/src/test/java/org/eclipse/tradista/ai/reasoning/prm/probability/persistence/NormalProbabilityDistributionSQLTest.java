package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;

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

class NormalProbabilityDistributionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql"))
			.addScripts("PROBABILITY_DISTRIBUTION.sql", "NORMAL_PROBABILITY_DISTRIBUTION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM NORMAL_PROBABILITY_DISTRIBUTION",
				"DELETE FROM PROBABILITY_DISTRIBUTION");
	}

	@Test
	void testSaveAndGetNormalProbabilityDistributionById() {
		NormalProbabilityDistribution dist = new NormalProbabilityDistribution((short) 10, (short) 2);
		long id = NormalProbabilityDistributionSQL.saveNormalProbabilityDistribution(dist);
		assertTrue(id > 0);
		assertEquals(id, dist.getId());

		ProbabilityDistribution loaded = NormalProbabilityDistributionSQL.getNormalProbabilityDistributionById(id);
		assertNotNull(loaded);
		assertTrue(loaded instanceof NormalProbabilityDistribution);
		NormalProbabilityDistribution normal = (NormalProbabilityDistribution) loaded;
		assertEquals(10.0, normal.getRealDistributon().getNumericalMean(), 0.001);
		assertEquals(4.0, normal.getRealDistributon().getNumericalVariance(), 0.001);
		assertNull(NormalProbabilityDistributionSQL.getNormalProbabilityDistributionById(999999L));
	}

	@Test
	void testUpdateNormalProbabilityDistribution() {
		NormalProbabilityDistribution dist = new NormalProbabilityDistribution((short) 10, (short) 2);
		long id = NormalProbabilityDistributionSQL.saveNormalProbabilityDistribution(dist);

		NormalProbabilityDistribution updatedDist = new NormalProbabilityDistribution((short) 20, (short) 3);
		updatedDist.setId(id);
		NormalProbabilityDistributionSQL.saveNormalProbabilityDistribution(updatedDist);

		NormalProbabilityDistribution reloaded = (NormalProbabilityDistribution) NormalProbabilityDistributionSQL
				.getNormalProbabilityDistributionById(id);
		assertEquals(20.0, reloaded.getRealDistributon().getNumericalMean(), 0.001);
		assertEquals(9.0, reloaded.getRealDistributon().getNumericalVariance(), 0.001);
	}

	@Test
	void testDeleteNormalProbabilityDistribution() {
		NormalProbabilityDistribution dist = new NormalProbabilityDistribution((short) 10, (short) 2);
		long id = NormalProbabilityDistributionSQL.saveNormalProbabilityDistribution(dist);

		assertTrue(NormalProbabilityDistributionSQL.deleteNormalProbabilityDistribution(id));
		assertNull(NormalProbabilityDistributionSQL.getNormalProbabilityDistributionById(id));
	}

}