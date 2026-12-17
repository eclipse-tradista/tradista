package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.util.Set;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.FunctionCall;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.persistence.ConstantSQL;
import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionSQL;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.ComplexProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.IfExpression;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.NormalProbabilityDistribution;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Operator;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Predicate;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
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

class ComplexProbabilityDistributionSQLTest {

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

	@Test
	void testComplexProbabilityDistributionCRUD() {
		Function fn = new Function("vol");
		fn.setReturnType(Type.DECIMAL);
		FunctionSQL.saveFunction(fn);

		Constant c = new Constant(Type.DECIMAL, "0.2");
		ConstantSQL.saveConstant(c);

		FunctionCall fc = new FunctionCall();
		fc.setFunction(fn);

		Predicate pred = new Predicate();
		pred.setFunctionCall(fc);
		pred.setOperator(Operator.EQUALS);
		pred.setValue(c);
		pred.setResult(true);

		ComplexProbabilityDistribution cpd = new ComplexProbabilityDistribution();
		long id = ComplexProbabilityDistributionSQL.saveComplexProbabilityDistribution(cpd);
		assertTrue(id > 0);
		assertEquals(id, cpd.getId());

		ComplexProbabilityDistribution cpdRef = new ComplexProbabilityDistribution();
		cpdRef.setId(id);

		IfExpression ifExpr = new IfExpression();
		ifExpr.setComplexProbabilityDistribution(cpdRef);
		ifExpr.setPosition((short) 1);
		ifExpr.setCondition(pred);
		ifExpr.setIfClause(new NormalProbabilityDistribution((short) 5, (short) 1));
		ifExpr.setElseClause(new NormalProbabilityDistribution((short) 10, (short) 2));

		cpd.setIfExpressions(Set.of(ifExpr));
		ComplexProbabilityDistributionSQL.saveComplexProbabilityDistribution(cpd);

		ComplexProbabilityDistribution loaded = ComplexProbabilityDistributionSQL
				.getComplexProbabilityDistributionById(id);
		assertNotNull(loaded);
		assertEquals(1, loaded.getIfExpressions().size());

		assertTrue(ComplexProbabilityDistributionSQL.deleteComplexProbabilityDistribution(loaded));
		ComplexProbabilityDistribution afterDelete = ComplexProbabilityDistributionSQL
				.getComplexProbabilityDistributionById(id);
		assertTrue(afterDelete.getIfExpressions().isEmpty());
	}

}