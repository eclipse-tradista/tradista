package org.eclipse.tradista.ai.reasoning.common.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.tradista.ai.reasoning.common.model.Formula;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;

/********************************************************************************
 * Copyright (c) 2019 Olivier Asuncion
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

public class FormulaSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field FORMULA_FIELD = new Field("FORMULA");

	public static final Table FORMULA_TABLE = new Table("FORMULA", new Field[] { ID_FIELD, FORMULA_FIELD });

	public static long saveFormula(Formula formula) {
		long formulaId = 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFormula = (formula.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, FORMULA_TABLE, FORMULA_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, FORMULA_TABLE, FORMULA_FIELD)) {
			if (formula.getId() != 0) {
				stmtSaveFormula.setLong(2, formula.getId());
			}
			stmtSaveFormula.setString(1, formula.getFormula());
			stmtSaveFormula.executeUpdate();

			if (formula.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveFormula.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						formulaId = generatedKeys.getLong(1);
						formula.setId(formulaId);
					} else {
						throw new SQLException("Creating formula failed, no generated key obtained.");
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

	public static List<Formula> getAllFormulas() {
		List<Formula> formulas = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFormulas = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(FORMULA_TABLE));
				ResultSet results = stmtGetFormulas.executeQuery()) {
			while (results.next()) {
				if (formulas == null) {
					formulas = new ArrayList<>();
				}
				long id = results.getLong(ID_FIELD.getName());
				String formula = results.getString(FORMULA_FIELD.getName());
				Formula frm = new Formula(formula, id);
				formulas.add(frm);
			}

		} catch (SQLException | TradistaBusinessException e) {
			throw new TradistaTechnicalException(e);
		}
		return formulas;
	}

	public static boolean saveFormulas(Formula... formulas) {
		boolean saved = true;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFormula = TradistaDBUtil.buildInsertPreparedStatement(con, FORMULA_TABLE,
						FORMULA_FIELD);
				PreparedStatement stmtUpdateFormula = TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
						FORMULA_TABLE, FORMULA_FIELD)) {
			for (Formula formula : formulas) {
				if (formula.getId() == 0) {
					stmtSaveFormula.setString(1, formula.getFormula());
					stmtSaveFormula.addBatch();
				} else {
					stmtUpdateFormula.setString(1, formula.getFormula());
					stmtUpdateFormula.setLong(2, formula.getId());
					stmtUpdateFormula.addBatch();
				}
			}

			stmtSaveFormula.executeBatch();
			stmtUpdateFormula.executeBatch();

		} catch (SQLException sqle) {
			saved = false;
			throw new TradistaTechnicalException(sqle);
		}
		return saved;
	}

}