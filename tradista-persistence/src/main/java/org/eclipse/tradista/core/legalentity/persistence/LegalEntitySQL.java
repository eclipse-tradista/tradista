package org.eclipse.tradista.core.legalentity.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.DESCRIPTION;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.LONG_NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ROLE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.SHORT_NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.TIME_ZONE;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;

/********************************************************************************
 * Copyright (c) 2015 Olivier Asuncion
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

public class LegalEntitySQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field SHORT_NAME_FIELD = new Field(SHORT_NAME);

	public static final Field LONG_NAME_FIELD = new Field(LONG_NAME);

	public static final Field ROLE_FIELD = new Field(ROLE);

	public static final Field TIME_ZONE_FIELD = new Field(TIME_ZONE);

	public static final Field DESCRIPTION_FIELD = new Field(DESCRIPTION);

	private static final Field[] FIELDS = { ID_FIELD, SHORT_NAME_FIELD, LONG_NAME_FIELD, ROLE_FIELD, TIME_ZONE_FIELD,
			DESCRIPTION_FIELD };

	public static final Table LEGAL_ENTITY_TABLE = new Table("LEGAL_ENTITY", FIELDS);

	public static long saveLegalEntity(LegalEntity legalEntity) {
		long legalEntityId = 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveLegalEntity = (legalEntity.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, LEGAL_ENTITY_TABLE, SHORT_NAME_FIELD,
								LONG_NAME_FIELD, ROLE_FIELD, TIME_ZONE_FIELD, DESCRIPTION_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, LEGAL_ENTITY_TABLE,
								SHORT_NAME_FIELD, LONG_NAME_FIELD, ROLE_FIELD, TIME_ZONE_FIELD, DESCRIPTION_FIELD)) {
			if (legalEntity.getId() != 0) {
				stmtSaveLegalEntity.setLong(6, legalEntity.getId());
			}
			stmtSaveLegalEntity.setString(1, legalEntity.getShortName());
			stmtSaveLegalEntity.setString(2, legalEntity.getLongName());
			stmtSaveLegalEntity.setString(3, legalEntity.getRole().name());
			if (legalEntity.getTimeZone() != null) {
				stmtSaveLegalEntity.setString(4, legalEntity.getTimeZone().getId());
			} else {
				stmtSaveLegalEntity.setNull(4, Types.VARCHAR);
			}
			stmtSaveLegalEntity.setString(5, legalEntity.getDescription());
			stmtSaveLegalEntity.executeUpdate();

			if (legalEntity.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveLegalEntity.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						legalEntityId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating legal entity failed, no generated key obtained.");
					}
				}
			} else {
				legalEntityId = legalEntity.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		legalEntity.setId(legalEntityId);
		return legalEntityId;
	}

	public static LegalEntity getLegalEntityById(long id) {
		LegalEntity legalEntity = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetLegalEntityById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetLegalEntityById.setLong(1, id);
			try (ResultSet results = stmtGetLegalEntityById.executeQuery()) {
				while (results.next()) {
					legalEntity = buildLegalEntity(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return legalEntity;
	}

	public static Set<LegalEntity> getAllLegalEntities() {
		Set<LegalEntity> legalEntities = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllLegalEntities = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
				ResultSet results = stmtGetAllLegalEntities.executeQuery()) {
			while (results.next()) {
				if (legalEntities == null) {
					legalEntities = new HashSet<>();
				}
				legalEntities.add(buildLegalEntity(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return legalEntities;
	}

	public static Set<LegalEntity> getAllProcessingOrgs() {
		return getLegalEntitiesByRole(LegalEntity.Role.PROCESSING_ORG);
	}

	public static Set<LegalEntity> getAllCounterparties() {
		return getLegalEntitiesByRole(LegalEntity.Role.COUNTERPARTY);
	}

	private static Set<LegalEntity> getLegalEntitiesByRole(LegalEntity.Role role) {
		Set<LegalEntity> entities = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ROLE_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllLegalEntities = con.prepareStatement(sqlQuery.toString())) {
			stmtGetAllLegalEntities.setString(1, role.name());
			try (ResultSet results = stmtGetAllLegalEntities.executeQuery()) {
				while (results.next()) {
					if (entities == null) {
						entities = new HashSet<>();
					}
					entities.add(buildLegalEntity(results));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return entities;
	}

	public static Set<LegalEntity> getLegalEntitiesByShortNameAndRole(String shortName, LegalEntity.Role role) {
		Set<LegalEntity> legalEntities = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
		if (!shortName.contains("%")) {
			TradistaDBUtil.addParameterizedFilter(sqlQuery, SHORT_NAME_FIELD);
		} else {
			TradistaDBUtil.addParameterizedLikeFilter(sqlQuery, SHORT_NAME_FIELD);
		}
		if (role != null) {
			TradistaDBUtil.addParameterizedFilter(sqlQuery, ROLE_FIELD);
		}
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmt = con.prepareStatement(sqlQuery.toString())) {
			stmt.setString(1, shortName);
			if (role != null) {
				stmt.setString(2, role.name());
			}
			try (ResultSet results = stmt.executeQuery()) {
				while (results.next()) {
					if (legalEntities == null) {
						legalEntities = new HashSet<>();
					}
					legalEntities.add(buildLegalEntity(results));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return legalEntities;
	}

	public static LegalEntity getLegalEntityByShortName(String shortName) {
		LegalEntity legalEntity = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, SHORT_NAME_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmt = con.prepareStatement(sqlQuery.toString())) {
			stmt.setString(1, shortName);
			try (ResultSet results = stmt.executeQuery()) {
				while (results.next()) {
					legalEntity = buildLegalEntity(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return legalEntity;
	}

	public static LegalEntity getLegalEntityByLongName(String longName) {
		LegalEntity legalEntity = null;
		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(LEGAL_ENTITY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, LONG_NAME_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmt = con.prepareStatement(sqlQuery.toString())) {
			stmt.setString(1, longName);
			try (ResultSet results = stmt.executeQuery()) {
				while (results.next()) {
					legalEntity = buildLegalEntity(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return legalEntity;
	}

	private static LegalEntity buildLegalEntity(ResultSet results) throws SQLException {
		LegalEntity legalEntity = new LegalEntity(results.getString(SHORT_NAME_FIELD.getName()));
		legalEntity.setId(results.getLong(ID_FIELD.getName()));
		legalEntity.setLongName(results.getString(LONG_NAME_FIELD.getName()));
		legalEntity.setDescription(results.getString(DESCRIPTION_FIELD.getName()));
		legalEntity.setRole(LegalEntity.Role.valueOf(results.getString(ROLE_FIELD.getName())));
		String tz = results.getString(TIME_ZONE_FIELD.getName());
		if (tz != null && !tz.isBlank()) {
			legalEntity.setTimeZone(ZoneId.of(tz));
		}
		return legalEntity;
	}

}