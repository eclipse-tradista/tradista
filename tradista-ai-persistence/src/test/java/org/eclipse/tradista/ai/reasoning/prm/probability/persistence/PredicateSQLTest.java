package org.eclipse.tradista.ai.reasoning.prm.probability.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.FunctionCall;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.persistence.ConstantSQL;
import org.eclipse.tradista.ai.reasoning.prm.persistence.FunctionSQL;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Operator;
import org.eclipse.tradista.ai.reasoning.prm.probability.model.Predicate;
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

class PredicateSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql"))
			.addScripts("VALUE.sql", "VARIABLE.sql", "CONSTANT.sql", "FUNCTION.sql", "PARAMETER.sql",
					"FUNCTION_CALL.sql", "FUNCTION_CALL_VALUE.sql", "PREDICATE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PREDICATE",
				"DELETE FROM FUNCTION_CALL_VALUE", "DELETE FROM FUNCTION_CALL", "DELETE FROM PARAMETER",
				"DELETE FROM \"FUNCTION\"", "DELETE FROM VARIABLE", "DELETE FROM CONSTANT", "DELETE FROM VALUE");
	}

	private static Predicate createSamplePredicate() {
		Function fn = new Function("price");
		fn.setReturnType(Type.DECIMAL);
		FunctionSQL.saveFunction(fn);

		Constant c = new Constant(Type.DECIMAL, "100.0");
		ConstantSQL.saveConstant(c);

		FunctionCall fc = new FunctionCall();
		fc.setFunction(fn);

		Predicate predicate = new Predicate();
		predicate.setFunctionCall(fc);
		predicate.setOperator(Operator.GREATER);
		predicate.setValue(c);
		predicate.setResult(true);
		return predicate;
	}

	@Test
	void testSaveAndGetPredicateById() {
		Predicate predicate = createSamplePredicate();
		long id = PredicateSQL.savePredicate(predicate);
		assertTrue(id > 0);
		assertEquals(id, predicate.getId());

		Predicate loaded = PredicateSQL.getPredicateById(id);
		assertNotNull(loaded);
		assertEquals(Operator.GREATER, loaded.getOperator());
		assertEquals("100.0", loaded.getValue().getName());
		assertTrue(loaded.isResult());
		assertNull(PredicateSQL.getPredicateById(999999L));
	}

	@Test
	void testUpdatePredicate() {
		Predicate predicate = createSamplePredicate();
		long id = PredicateSQL.savePredicate(predicate);

		Predicate loaded = PredicateSQL.getPredicateById(id);
		loaded.setOperator(Operator.LESS);
		loaded.setResult(false);
		PredicateSQL.savePredicate(loaded);

		Predicate updated = PredicateSQL.getPredicateById(id);
		assertEquals(Operator.LESS, updated.getOperator());
		assertFalse(updated.isResult());
	}

	@Test
	void testDeletePredicate() {
		Predicate predicate = createSamplePredicate();
		long id = PredicateSQL.savePredicate(predicate);

		Predicate loaded = PredicateSQL.getPredicateById(id);
		assertTrue(PredicateSQL.deletePredicate(loaded));
		assertNull(PredicateSQL.getPredicateById(id));
	}

}