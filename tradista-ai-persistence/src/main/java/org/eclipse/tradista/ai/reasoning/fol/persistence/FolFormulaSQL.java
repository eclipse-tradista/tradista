package org.eclipse.tradista.ai.reasoning.fol.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.tradista.ai.reasoning.fol.model.FolFormula;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;

/********************************************************************************
 * Copyright (c) 2017 Olivier Asuncion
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

public class FolFormulaSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field FORMULA_FIELD = new Field("FORMULA");

	public static final Table FOL_FORMULA_TABLE = new Table("FOL_FORMULA", new Field[] { ID_FIELD, FORMULA_FIELD });

	public static long saveFolFormula(FolFormula formula) {
		long formulaId = 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFolFormula = (formula.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, FOL_FORMULA_TABLE, FORMULA_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, FOL_FORMULA_TABLE,
								FORMULA_FIELD)) {
			if (formula.getId() != 0) {
				stmtSaveFolFormula.setLong(2, formula.getId());
			}
			stmtSaveFolFormula.setString(1, formula.getFormula());
			stmtSaveFolFormula.executeUpdate();

			if (formula.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveFolFormula.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						formulaId = generatedKeys.getLong(1);
						formula.setId(formulaId);
					} else {
						throw new SQLException("Creating fol formula failed, no generated key obtained.");
					}
				}
			} else {
				formulaId = formula.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return formulaId;
	}

	public static List<FolFormula> getAllFolFormulas() {
		List<FolFormula> folFormulas = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFolFormulas = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(FOL_FORMULA_TABLE));
				ResultSet results = stmtGetFolFormulas.executeQuery()) {
			while (results.next()) {
				if (folFormulas == null) {
					folFormulas = new ArrayList<>();
				}
				long id = results.getLong(ID_FIELD.getName());
				String formula = results.getString(FORMULA_FIELD.getName());
				FolFormula folFormula = new FolFormula(formula, id);
				folFormulas.add(folFormula);
			}

		} catch (SQLException | TradistaBusinessException e) {
			throw new TradistaTechnicalException(e);
		}
		return folFormulas;
	}

	public static boolean saveFolFormulas(FolFormula... formulas) {
		boolean saved = true;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFolFormula = TradistaDBUtil.buildInsertPreparedStatement(con,
						FOL_FORMULA_TABLE, FORMULA_FIELD);
				PreparedStatement stmtUpdateFolFormula = TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
						FOL_FORMULA_TABLE, FORMULA_FIELD)) {
			for (FolFormula formula : formulas) {
				if (formula.getId() == 0) {
					stmtSaveFolFormula.setString(1, formula.getFormula());
					stmtSaveFolFormula.addBatch();
				} else {
					stmtUpdateFolFormula.setString(1, formula.getFormula());
					stmtUpdateFolFormula.setLong(2, formula.getId());
					stmtUpdateFolFormula.addBatch();
				}
			}

			stmtSaveFolFormula.executeBatch();
			stmtUpdateFolFormula.executeBatch();

		} catch (SQLException sqle) {
			saved = false;
			throw new TradistaTechnicalException(sqle);
		}
		return saved;
	}

}