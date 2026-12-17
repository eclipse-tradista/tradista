package org.eclipse.tradista.core.index.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.DESCRIPTION;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.index.model.Index;

/********************************************************************************
 * Copyright (c) 2016 Olivier Asuncion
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

public class IndexSQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field NAME_FIELD = new Field(NAME);

	public static final Field DESCRIPTION_FIELD = new Field(DESCRIPTION);

	public static final Field IS_PREFIXED_FIELD = new Field("IS_PREFIXED");

	private static final Field[] FIELDS = { ID_FIELD, NAME_FIELD, DESCRIPTION_FIELD, IS_PREFIXED_FIELD };

	public static final Table INDEX_TABLE = new Table("INDEX", FIELDS);

	public static Set<Index> getAllIndexes() {
		Set<Index> indexes = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllIndexes = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(INDEX_TABLE));
				ResultSet results = stmtGetAllIndexes.executeQuery()) {
			while (results.next()) {
				if (indexes == null) {
					indexes = new HashSet<>();
				}
				indexes.add(buildIndex(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return indexes;
	}

	public static long saveIndex(Index index) {
		long indexId = 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveIndex = (index.getId() != 0)
						? TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, INDEX_TABLE, NAME_FIELD,
								DESCRIPTION_FIELD, IS_PREFIXED_FIELD)
						: TradistaDBUtil.buildInsertPreparedStatement(con, INDEX_TABLE, NAME_FIELD, DESCRIPTION_FIELD,
								IS_PREFIXED_FIELD)) {
			if (index.getId() != 0) {
				stmtSaveIndex.setLong(4, index.getId());
			}
			stmtSaveIndex.setString(1, index.getName());
			stmtSaveIndex.setString(2, index.getDescription());
			stmtSaveIndex.setBoolean(3, index.isPrefixed());
			stmtSaveIndex.executeUpdate();

			if (index.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveIndex.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						indexId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating index failed, no generated key obtained.");
					}
				}
			} else {
				indexId = index.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		index.setId(indexId);
		return indexId;
	}

	public static Index getIndexByName(String indexName) {
		Index index = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(INDEX_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, NAME_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetIndexByName = con.prepareStatement(sqlQuery.toString())) {
			stmtGetIndexByName.setString(1, indexName);
			try (ResultSet results = stmtGetIndexByName.executeQuery()) {
				while (results.next()) {
					index = buildIndex(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return index;
	}

	public static Index getIndexById(long indexId) {
		Index index = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(INDEX_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetIndexById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetIndexById.setLong(1, indexId);
			try (ResultSet results = stmtGetIndexById.executeQuery()) {
				while (results.next()) {
					index = buildIndex(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return index;
	}

	private static Index buildIndex(ResultSet results) throws SQLException {
		Index index = new Index(results.getString(NAME_FIELD.getName()));
		index.setId(results.getLong(ID_FIELD.getName()));
		index.setDescription(results.getString(DESCRIPTION_FIELD.getName()));
		index.setPrefixed(results.getBoolean(IS_PREFIXED_FIELD.getName()));
		return index;
	}

}