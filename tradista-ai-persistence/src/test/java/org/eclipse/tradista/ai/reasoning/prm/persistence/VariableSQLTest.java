package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.eclipse.tradista.ai.reasoning.prm.model.Type;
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

class VariableSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("VALUE.sql", "VARIABLE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM VARIABLE", "DELETE FROM VALUE");
	}

	@Test
	void testSaveVariable() throws Exception {
		Variable variable = new Variable(Type.DECIMAL, "varX");
		long id = VariableSQL.saveVariable(variable);
		assertTrue(id > 0);
		assertEquals(id, variable.getId());

		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement(
						"SELECT v.ID, v.TYPE, v.NAME FROM VALUE v INNER JOIN VARIABLE vr ON v.ID = vr.VARIABLE_ID WHERE v.ID = ?")) {
			stmt.setLong(1, id);
			try (ResultSet rs = stmt.executeQuery()) {
				assertTrue(rs.next());
				assertEquals("Decimal", rs.getString("TYPE"));
				assertEquals("varX", rs.getString("NAME"));
			}
		}
	}

	@Test
	void testUpdateVariable() throws Exception {
		Variable variable = new Variable(Type.DECIMAL, "varX");
		long id = VariableSQL.saveVariable(variable);

		Variable toUpdate = new Variable(Type.DECIMAL, "varXUpdated");
		toUpdate.setId(id);
		long updatedId = VariableSQL.saveVariable(toUpdate);
		assertEquals(id, updatedId);

		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement("SELECT NAME FROM VALUE WHERE ID = ?")) {
			stmt.setLong(1, id);
			try (ResultSet rs = stmt.executeQuery()) {
				assertTrue(rs.next());
				assertEquals("varXUpdated", rs.getString("NAME"));
			}
		}
	}

}