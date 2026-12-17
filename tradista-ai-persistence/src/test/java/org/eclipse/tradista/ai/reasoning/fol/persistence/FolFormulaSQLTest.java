package org.eclipse.tradista.ai.reasoning.fol.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Path;
import java.util.List;

import org.eclipse.tradista.ai.reasoning.fol.model.FolFormula;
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

class FolFormulaSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("FOL_FORMULA.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTable() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FOL_FORMULA");
	}

	@Test
	void testSaveAndGetAllFolFormulas() throws Exception {
		assertNull(FolFormulaSQL.getAllFolFormulas());

		FolFormula f1 = new FolFormula("forall X: (P(X) => Q(X))");
		long id1 = FolFormulaSQL.saveFolFormula(f1);
		assertTrue(id1 > 0);
		assertEquals(id1, f1.getId());

		List<FolFormula> formulas = FolFormulaSQL.getAllFolFormulas();
		assertNotNull(formulas);
		assertEquals(1, formulas.size());
		assertEquals("forall X: (P(X) => Q(X))", formulas.get(0).getFormula());
	}

	@Test
	void testUpdateFolFormula() throws Exception {
		FolFormula f1 = new FolFormula("forall X: (P(X) => Q(X))");
		FolFormulaSQL.saveFolFormula(f1);

		f1.setFormula("exists X: P(X)");
		FolFormulaSQL.saveFolFormula(f1);

		List<FolFormula> formulas = FolFormulaSQL.getAllFolFormulas();
		assertNotNull(formulas);
		assertEquals(1, formulas.size());
		assertEquals("exists X: P(X)", formulas.get(0).getFormula());
	}

	@Test
	void testSaveFolFormulasBatch() throws Exception {
		FolFormula f1 = new FolFormula("exists X: P(X)");
		FolFormulaSQL.saveFolFormula(f1);
		f1.setFormula("exists Y: P(Y)");
		FolFormula f2 = new FolFormula("P(a)");

		assertTrue(FolFormulaSQL.saveFolFormulas(f1, f2));

		List<FolFormula> formulas = FolFormulaSQL.getAllFolFormulas();
		assertNotNull(formulas);
		assertEquals(2, formulas.size());
	}

}