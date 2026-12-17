package org.eclipse.tradista.ai.reasoning.common.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.tradista.ai.reasoning.common.model.Formula;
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

class FormulaSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("FORMULA.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTable() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FORMULA");
	}

	@Test
	void testSaveAndGetAllFormulas() {
		assertNull(FormulaSQL.getAllFormulas());

		Formula f1 = new Formula("a :- b.");
		long id1 = FormulaSQL.saveFormula(f1);
		assertTrue(id1 > 0);
		assertEquals(id1, f1.getId());

		List<Formula> formulas = FormulaSQL.getAllFormulas();
		assertNotNull(formulas);
		assertEquals(1, formulas.size());
		assertEquals("a :- b.", formulas.get(0).getFormula());
	}

	@Test
	void testUpdateFormula() throws Exception {
		Formula f1 = new Formula("a :- b.");
		long id1 = FormulaSQL.saveFormula(f1);

		Formula f1Updated = new Formula("a :- c.", id1);
		FormulaSQL.saveFormula(f1Updated);

		List<Formula> formulas = FormulaSQL.getAllFormulas();
		assertNotNull(formulas);
		assertEquals(1, formulas.size());
		assertEquals("a :- c.", formulas.get(0).getFormula());
	}

	@Test
	void testSaveFormulasBatch() throws Exception {
		Formula f1 = new Formula("a :- b.");
		long id1 = FormulaSQL.saveFormula(f1);
		Formula f1Updated = new Formula("a :- c.", id1);
		Formula f2 = new Formula("d :- e.");

		assertTrue(FormulaSQL.saveFormulas(f1Updated, f2));

		List<Formula> formulas = FormulaSQL.getAllFormulas();
		assertNotNull(formulas);
		assertEquals(2, formulas.size());
	}

}