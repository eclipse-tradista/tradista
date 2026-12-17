package org.eclipse.tradista.ai.reasoning.prm.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.TYPE;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.eclipse.tradista.ai.reasoning.prm.model.Variable;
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

public class VariableSQL {

	public static final Field VALUE_ID_FIELD = new Field(ID);

	public static final Field VALUE_TYPE_FIELD = new Field(TYPE);

	public static final Field VALUE_NAME_FIELD = new Field(NAME);

	public static final Table VALUE_TABLE = new Table("VALUE",
			new Field[] { VALUE_ID_FIELD, VALUE_TYPE_FIELD, VALUE_NAME_FIELD });

	public static final Field VARIABLE_ID_FIELD = new Field("VARIABLE_ID");

	public static final Table VARIABLE_TABLE = new Table("VARIABLE", new Field[] { VARIABLE_ID_FIELD });

	public static long saveVariable(Variable variable) {
		long variableId = 0;
		boolean exists = variable.getId() != 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveValue = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, VALUE_TABLE, VALUE_TYPE_FIELD,
								VALUE_NAME_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, VALUE_ID_FIELD, VALUE_TABLE,
								VALUE_TYPE_FIELD, VALUE_NAME_FIELD);
				PreparedStatement stmtSaveVariable = (!exists)
						? TradistaDBUtil.buildInsertPreparedStatement(con, VARIABLE_TABLE, VARIABLE_ID_FIELD)
						: null) {
			if (exists) {
				stmtSaveValue.setLong(3, variable.getId());
			}
			stmtSaveValue.setString(1, variable.getType().getName());
			stmtSaveValue.setString(2, variable.getName());
			stmtSaveValue.executeUpdate();

			if (!exists) {
				try (ResultSet generatedKeys = stmtSaveValue.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						variableId = generatedKeys.getLong(1);
						variable.setId(variableId);
					} else {
						throw new SQLException("Creating variable failed, no generated key obtained.");
					}
				}
				stmtSaveVariable.setLong(1, variableId);
				stmtSaveVariable.executeUpdate();
			} else {
				variableId = variable.getId();
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return variableId;
	}

}