package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Set;

import org.eclipse.tradista.ai.reasoning.prm.model.Function;
import org.eclipse.tradista.ai.reasoning.prm.model.Parameter;
import org.eclipse.tradista.ai.reasoning.prm.model.Type;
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

class FunctionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("FUNCTION.sql", "PARAMETER.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PARAMETER", "DELETE FROM \"FUNCTION\"");
	}

	private static Function createSampleFunction(String name) {
		Function fn = new Function(name);
		fn.setReturnType(Type.DECIMAL);
		Parameter p1 = new Parameter(null, (short) 1);
		p1.setType(Type.STRING);
		fn.addParameter(p1);
		Parameter p2 = new Parameter(null, (short) 2);
		p2.setType(Type.INTEGER);
		fn.addParameter(p2);
		return fn;
	}

	private static int countParameters(long functionId) throws Exception {
		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement("SELECT COUNT(*) FROM PARAMETER WHERE FUNCTION_ID = ?")) {
			stmt.setLong(1, functionId);
			try (ResultSet rs = stmt.executeQuery()) {
				assertTrue(rs.next());
				return rs.getInt(1);
			}
		}
	}

	@Test
	void testSaveAndGetFunctionById() throws Exception {
		Function fn = createSampleFunction("npv");
		long id = FunctionSQL.saveFunction(fn);
		assertTrue(id > 0);
		assertEquals(id, fn.getId());

		Function byId = FunctionSQL.getFunctionById(id);
		assertNotNull(byId);
		assertEquals("npv", byId.getName());
		assertEquals("Decimal", byId.getReturnType().getName());
		assertEquals(2, countParameters(id));
		assertNull(FunctionSQL.getFunctionById(999999L));
	}

	@Test
	void testGetFunctionByName() {
		Function fn = createSampleFunction("pv");
		long id = FunctionSQL.saveFunction(fn);

		Function byName = FunctionSQL.getFunctionByName("pv");
		assertNotNull(byName);
		assertEquals(id, byName.getId());
		assertNull(FunctionSQL.getFunctionByName("nonExistent"));
	}

	@Test
	void testUpdateFunction() throws Exception {
		Function fn = createSampleFunction("npv");
		long id = FunctionSQL.saveFunction(fn);

		Function toUpdate = new Function("npv");
		toUpdate.setId(id);
		toUpdate.setReturnType(Type.INTEGER);
		Parameter p3 = new Parameter(null, (short) 1);
		p3.setType(Type.DECIMAL);
		toUpdate.setParameters(Set.of(p3));
		FunctionSQL.saveFunction(toUpdate);

		Function updated = FunctionSQL.getFunctionById(id);
		assertEquals("Integer", updated.getReturnType().getName());
		assertEquals(1, countParameters(id));
	}

}