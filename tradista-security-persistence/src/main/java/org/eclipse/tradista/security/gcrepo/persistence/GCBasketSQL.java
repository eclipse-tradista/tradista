package org.eclipse.tradista.security.gcrepo.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.SECURITY_ID;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Join;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.security.bond.persistence.BondSQL;
import org.eclipse.tradista.security.common.model.Security;
import org.eclipse.tradista.security.equity.persistence.EquitySQL;
import org.eclipse.tradista.security.gcrepo.model.GCBasket;

/********************************************************************************
 * Copyright (c) 2023 Olivier Asuncion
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

public class GCBasketSQL {

	public static final Table GCBASKET_TABLE = new Table("GCBASKET");
	public static final Field ID_FIELD = GCBASKET_TABLE.addField(ID);
	public static final Field NAME_FIELD = GCBASKET_TABLE.addField(NAME);

	public static final Table GCBASKET_SECURITY_TABLE = new Table("GCBASKET_SECURITY");
	public static final Field GCBASKET_ID_FIELD = GCBASKET_SECURITY_TABLE.addField("GCBASKET_ID");
	public static final Field SECURITY_ID_FIELD = GCBASKET_SECURITY_TABLE.addField(SECURITY_ID);

	private static final Field[] GCBASKET_SECURITY_FIELDS = { GCBASKET_ID_FIELD, SECURITY_ID_FIELD };

	private static final Join GCBASKET_JOIN = Join.leftOuterEq(GCBASKET_SECURITY_TABLE, ID_FIELD, GCBASKET_ID_FIELD);

	private static final Field[] SELECT_FIELDS = { NAME_FIELD, ID_FIELD, SECURITY_ID_FIELD };

	public static long saveGCBasket(GCBasket gcBasket) {
		long gcBasketId = 0;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveGCBasket = (gcBasket.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, GCBASKET_TABLE, NAME_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, GCBASKET_TABLE, NAME_FIELD);
				PreparedStatement stmtDeleteGCBasketSecurity = TradistaDBUtil.buildDeletePreparedStatement(con,
						GCBASKET_SECURITY_TABLE, GCBASKET_ID_FIELD);
				PreparedStatement stmtSaveGCBasketSecurity = TradistaDBUtil.buildInsertPreparedStatement(con,
						GCBASKET_SECURITY_TABLE, GCBASKET_SECURITY_FIELDS)) {
			if (gcBasket.getId() != 0) {
				stmtSaveGCBasket.setLong(2, gcBasket.getId());
			}
			stmtSaveGCBasket.setString(1, gcBasket.getName());
			stmtSaveGCBasket.executeUpdate();

			if (gcBasket.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveGCBasket.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						gcBasketId = generatedKeys.getLong(1);
					} else {
						throw new SQLException("Creating gc basket failed, no generated key obtained.");
					}
				}
			} else {
				gcBasketId = gcBasket.getId();
			}
			if (gcBasket.getId() != 0) {
				stmtDeleteGCBasketSecurity.setLong(1, gcBasket.getId());
				stmtDeleteGCBasketSecurity.executeUpdate();
			}
			if (gcBasket.getSecurities() != null) {
				for (Security security : gcBasket.getSecurities()) {
					stmtSaveGCBasketSecurity.clearParameters();
					stmtSaveGCBasketSecurity.setLong(1, gcBasketId);
					stmtSaveGCBasketSecurity.setLong(2, security.getId());
					stmtSaveGCBasketSecurity.addBatch();
				}
			}

			stmtSaveGCBasketSecurity.executeBatch();

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		gcBasket.setId(gcBasketId);
		return gcBasketId;
	}

	public static Set<GCBasket> getAllGCBaskets() {
		Set<GCBasket> gcBaskets = null;
		Map<Long, GCBasket> gcBasketsMap = null;
		String sqlQuery = TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, GCBASKET_TABLE, GCBASKET_JOIN);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllGCBaskets = con.prepareStatement(sqlQuery);
				ResultSet results = stmtGetAllGCBaskets.executeQuery()) {
			while (results.next()) {
				if (gcBasketsMap == null) {
					gcBasketsMap = new HashMap<>();
				}
				long basketId = results.getLong(2);

				GCBasket gcBasket;
				if (gcBasketsMap.containsKey(basketId)) {
					gcBasket = gcBasketsMap.get(basketId);
				} else {
					gcBasket = new GCBasket();
					gcBasket.setName(results.getString(1));
					gcBasket.setId(results.getLong(2));
				}
				addSecurityIfPresent(gcBasket, results.getLong(3));
				gcBasketsMap.put(basketId, gcBasket);
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		if (gcBasketsMap != null) {
			gcBaskets = new HashSet<>(gcBasketsMap.values());
		}
		return gcBaskets;
	}

	public static GCBasket getGCBasketById(long id) {
		GCBasket gcBasket = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, GCBASKET_TABLE, GCBASKET_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetGCBasketById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetGCBasketById.setLong(1, id);
			try (ResultSet results = stmtGetGCBasketById.executeQuery()) {
				while (results.next()) {
					if (gcBasket == null) {
						gcBasket = new GCBasket();
						gcBasket.setName(results.getString(1));
						gcBasket.setId(results.getLong(2));
					}
					addSecurityIfPresent(gcBasket, results.getLong(3));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return gcBasket;
	}

	public static GCBasket getGCBasketByName(String name) {
		GCBasket gcBasket = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(SELECT_FIELDS, GCBASKET_TABLE, GCBASKET_JOIN));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, NAME_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetGCBasketByName = con.prepareStatement(sqlQuery.toString())) {
			stmtGetGCBasketByName.setString(1, name);
			try (ResultSet results = stmtGetGCBasketByName.executeQuery()) {
				while (results.next()) {
					if (gcBasket == null) {
						gcBasket = new GCBasket();
						gcBasket.setName(results.getString(1));
						gcBasket.setId(results.getLong(2));
					}
					addSecurityIfPresent(gcBasket, results.getLong(3));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return gcBasket;
	}

	private static void addSecurityIfPresent(GCBasket gcBasket, long securityId) {
		if (securityId != 0) {
			Set<Security> securities = (gcBasket.getSecurities() == null) ? new HashSet<>() : gcBasket.getSecurities();
			Security security = BondSQL.getBondById(securityId);
			if (security == null) {
				security = EquitySQL.getEquityById(securityId);
			}
			securities.add(security);
			gcBasket.setSecurities(securities);
		}
	}

}