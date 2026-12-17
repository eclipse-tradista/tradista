package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.lang.reflect.Field;
import java.nio.file.Path;

import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.FunctionCall;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionSQL;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.NormalProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ProbabilityLaw;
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

class ProbabilityLawSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql"))
			.addScripts("VALUE.sql", "VARIABLE.sql", "CONSTANT.sql", "FUNCTION.sql", "PARAMETER.sql",
					"FUNCTION_CALL.sql", "FUNCTION_CALL_VALUE.sql", "PREDICATE.sql", "PROBABILITY_DISTRIBUTION.sql",
					"NORMAL_PROBABILITY_DISTRIBUTION.sql", "COMPLEX_PROBABILITY_DISTRIBUTION.sql", "IF_EXPRESSION.sql",
					"PROBABILITY_LAW.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PROBABILITY_LAW",
				"DELETE FROM IF_EXPRESSION", "DELETE FROM COMPLEX_PROBABILITY_DISTRIBUTION",
				"DELETE FROM NORMAL_PROBABILITY_DISTRIBUTION", "DELETE FROM PROBABILITY_DISTRIBUTION",
				"DELETE FROM PREDICATE", "DELETE FROM FUNCTION_CALL_VALUE", "DELETE FROM FUNCTION_CALL",
				"DELETE FROM PARAMETER", "DELETE FROM \"FUNCTION\"", "DELETE FROM VARIABLE", "DELETE FROM CONSTANT",
				"DELETE FROM VALUE");
	}

	private static void setProbabilityDistribution(ProbabilityLaw law, ProbabilityDistribution dist) throws Exception {
		Field field = ProbabilityLaw.class.getDeclaredField("probabilityDistribution");
		field.setAccessible(true);
		field.set(law, dist);
	}

	private static ProbabilityLaw createAndSaveProbabilityLaw(String functionName) throws Exception {
		Function fn = new Function(functionName);
		fn.setReturnType(Type.DECIMAL);
		FunctionSQL.saveFunction(fn);

		FunctionCall fc = new FunctionCall();
		fc.setFunction(fn);

		NormalProbabilityDistribution dist = new NormalProbabilityDistribution((short) 1, (short) 1);

		ProbabilityLaw law = new ProbabilityLaw();
		law.setFunction(fc);
		setProbabilityDistribution(law, dist);
		ProbabilityLawSQL.saveProbabilityLaw(law);
		return law;
	}

	private static long getDistIdForLaw(long lawId) throws Exception {
		try (var con = DB.getDataSource().getConnection();
				var stmt = con
						.prepareStatement("SELECT PROBABILITY_DISTRIBUTION_ID FROM PROBABILITY_LAW WHERE ID = ?")) {
			stmt.setLong(1, lawId);
			try (var rs = stmt.executeQuery()) {
				assertTrue(rs.next());
				return rs.getLong(1);
			}
		}
	}

	@Test
	void testSaveAndGetProbabilityLawById() throws Exception {
		ProbabilityLaw law = createAndSaveProbabilityLaw("fxRate");
		assertTrue(law.getId() > 0);

		ProbabilityLaw byId = ProbabilityLawSQL.getProbabilityLawById(law.getId());
		assertNotNull(byId);
		assertEquals("fxRate", byId.getFunction().getFunction().getName());
		assertNull(ProbabilityLawSQL.getProbabilityLawById(999999L));
	}

	@Test
	void testGetProbabilityLawByProbabilityDistributionId() throws Exception {
		ProbabilityLaw law = createAndSaveProbabilityLaw("fxRateDist");
		long distId = getDistIdForLaw(law.getId());
		assertTrue(distId > 0);

		ProbabilityLaw byDistId = ProbabilityLawSQL.getProbabilityLawByProbabilityDistributionId(distId);
		assertNotNull(byDistId);
		assertEquals(law.getId(), byDistId.getId());
		assertNull(ProbabilityLawSQL.getProbabilityLawByProbabilityDistributionId(999999L));
	}

	@Test
	void testGetProbabilityLawByFunctionName() throws Exception {
		ProbabilityLaw law = createAndSaveProbabilityLaw("fxRateByName");

		ProbabilityLaw byFuncName = ProbabilityLawSQL.getProbabilityLawByFunctionName("fxRateByName");
		assertNotNull(byFuncName);
		assertEquals(law.getId(), byFuncName.getId());
		assertNull(ProbabilityLawSQL.getProbabilityLawByFunctionName("unknown"));
	}

	@Test
	void testUpdateProbabilityLaw() throws Exception {
		ProbabilityLaw law = createAndSaveProbabilityLaw("fxRateUpdate");
		long distId = getDistIdForLaw(law.getId());

		ProbabilityLaw byId = ProbabilityLawSQL.getProbabilityLawById(law.getId());
		NormalProbabilityDistribution dist = new NormalProbabilityDistribution((short) 2, (short) 2);
		dist.setId(distId);
		setProbabilityDistribution(byId, dist);

		long updatedId = ProbabilityLawSQL.saveProbabilityLaw(byId);
		assertEquals(law.getId(), updatedId);
	}

}