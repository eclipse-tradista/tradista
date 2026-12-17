package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;

import org.eclipse.tradista.ai.reasoning.prm.model.Constant;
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

class ConstantSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("VALUE.sql", "CONSTANT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM CONSTANT", "DELETE FROM VALUE");
	}

	@Test
	void testSaveAndGetConstantById() {
		Constant constant = new Constant(Type.INTEGER, "42");
		long id = ConstantSQL.saveConstant(constant);
		assertTrue(id > 0);
		assertEquals(id, constant.getId());

		Constant byId = ConstantSQL.getConstantById(id);
		assertNotNull(byId);
		assertEquals("42", byId.getName());
		assertEquals("Integer", byId.getType().getName());
		assertNull(ConstantSQL.getConstantById(999999L));
	}

	@Test
	void testGetConstantByNameAndType() {
		Constant constant = new Constant(Type.INTEGER, "42");
		long id = ConstantSQL.saveConstant(constant);

		Constant byNameAndType = ConstantSQL.getConstantByNameAndType("42", Type.INTEGER);
		assertNotNull(byNameAndType);
		assertEquals(id, byNameAndType.getId());
		assertNull(ConstantSQL.getConstantByNameAndType("42", Type.STRING));
	}

	@Test
	void testUpdateConstant() {
		Constant constant = new Constant(Type.INTEGER, "42");
		long id = ConstantSQL.saveConstant(constant);

		Constant toUpdate = new Constant(Type.INTEGER, "99");
		toUpdate.setId(id);
		ConstantSQL.saveConstant(toUpdate);

		Constant updated = ConstantSQL.getConstantById(id);
		assertEquals("99", updated.getName());
	}

}