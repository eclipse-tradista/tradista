package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.FunctionCall;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
import org.eclipse.tradista.ai.reasoning.prm.model.Value;
import org.eclipse.tradista.ai.reasoning.prm.model.Variable;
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

class FunctionCallSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("VALUE.sql", "VARIABLE.sql",
					"CONSTANT.sql", "FUNCTION.sql", "PARAMETER.sql", "FUNCTION_CALL.sql", "FUNCTION_CALL_VALUE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FUNCTION_CALL_VALUE",
				"DELETE FROM FUNCTION_CALL", "DELETE FROM PARAMETER", "DELETE FROM \"FUNCTION\"",
				"DELETE FROM VARIABLE", "DELETE FROM CONSTANT", "DELETE FROM VALUE");
	}

	private static FunctionCall createSampleFunctionCall() {
		Function fn = new Function("spotRate");
		fn.setReturnType(Type.DECIMAL);
		FunctionSQL.saveFunction(fn);

		Variable var1 = new Variable(Type.STRING, "ccy");
		VariableSQL.saveVariable(var1);
		Constant const1 = new Constant(Type.INTEGER, "10");
		ConstantSQL.saveConstant(const1);

		FunctionCall fc = new FunctionCall();
		fc.setFunction(fn);
		Set<Value> params = new LinkedHashSet<>();
		params.add(var1);
		params.add(const1);
		fc.setParameters(params);
		return fc;
	}

	@Test
	void testSaveAndGetFunctionCallById() {
		FunctionCall fc = createSampleFunctionCall();
		long id = FunctionCallSQL.saveFunctionCall(fc);
		assertTrue(id > 0);
		assertEquals(id, fc.getId());

		FunctionCall loaded = FunctionCallSQL.getFunctionCallById(id);
		assertNotNull(loaded);
		assertEquals("spotRate", loaded.getFunction().getName());
		assertEquals(2, loaded.getParameters().size());
		assertNull(FunctionCallSQL.getFunctionCallById(999999L));
	}

	@Test
	void testUpdateFunctionCall() {
		FunctionCall fc = createSampleFunctionCall();
		long id = FunctionCallSQL.saveFunctionCall(fc);

		Constant const2 = new Constant(Type.INTEGER, "20");
		ConstantSQL.saveConstant(const2);

		FunctionCall loaded = FunctionCallSQL.getFunctionCallById(id);
		loaded.setParameters(Set.of(const2));
		FunctionCallSQL.saveFunctionCall(loaded);

		FunctionCall updated = FunctionCallSQL.getFunctionCallById(id);
		assertEquals(1, updated.getParameters().size());
		assertEquals("20", updated.getParameters().iterator().next().getName());
	}

	@Test
	void testDeleteFunctionCall() {
		FunctionCall fc = createSampleFunctionCall();
		long id = FunctionCallSQL.saveFunctionCall(fc);

		assertTrue(FunctionCallSQL.deleteFunctionCall(id));
		assertNull(FunctionCallSQL.getFunctionCallById(id));
	}

}