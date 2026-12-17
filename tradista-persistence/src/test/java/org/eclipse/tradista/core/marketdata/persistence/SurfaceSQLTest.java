package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.VolatilitySurface;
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

class SurfaceSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql",
			"VOLATILITY_SURFACE.sql", "QUOTE.sql", "VOLATILITY_SURFACE_QUOTE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSurfaceExists() throws Exception {
		LegalEntity po = createPo("PO_SURF1");
		insertSurface("VOL_SURF_1", "FX", po.getId());

		VolatilitySurface<?, ?, ?> surface = mock(VolatilitySurface.class);
		when(surface.getName()).thenReturn("VOL_SURF_1");
		when(surface.getProcessingOrg()).thenReturn(po);
		assertTrue(SurfaceSQL.surfaceExists(surface, "FX"));
		assertFalse(SurfaceSQL.surfaceExists(surface, "IR"));

		VolatilitySurface<?, ?, ?> noPoSurface = mock(VolatilitySurface.class);
		when(noPoSurface.getName()).thenReturn("VOL_SURF_1");
		when(noPoSurface.getProcessingOrg()).thenReturn(null);
		assertFalse(SurfaceSQL.surfaceExists(noPoSurface, "FX"));
	}

	@Test
	void testPreparedStatements() throws Exception {
		LegalEntity po = createPo("PO_SURF2");
		long surfaceId = insertSurface("VOL_SURF_2", "FX", po.getId());

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement updateStmt = SurfaceSQL.getUpdatePreparedStatement(con)) {
			assertNotNull(updateStmt);
			updateStmt.setString(1, "VOL_SURF_2");
			updateStmt.setString(2, "HESTON");
			updateStmt.setString(3, "CUBIC");
			updateStmt.setString(4, "OPEN");
			updateStmt.setNull(5, Types.DATE);
			updateStmt.setString(6, "FX");
			updateStmt.setNull(7, Types.BIGINT);
			updateStmt.setLong(8, po.getId());
			updateStmt.setLong(9, surfaceId);
			assertEquals(1, updateStmt.executeUpdate());
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement quoteInsert = SurfaceSQL.getQuoteInsertPreparedStatement(con);
				PreparedStatement quoteDelete = SurfaceSQL.getQuoteDeletePreparedStatement(con)) {
			assertNotNull(quoteInsert);
			assertNotNull(quoteDelete);
		}
	}

	private LegalEntity createPo(String shortName) {
		LegalEntity po = new LegalEntity(shortName);
		po.setLongName("Processing Org " + shortName);
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));
		return po;
	}

	private long insertSurface(String name, String type, long poId) throws Exception {
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertStmt = SurfaceSQL.getInsertPreparedStatement(con)) {
			insertStmt.setString(1, name);
			insertStmt.setString(2, "SABR");
			insertStmt.setString(3, "LINEAR");
			insertStmt.setString(4, "CLOSE");
			insertStmt.setNull(5, Types.DATE);
			insertStmt.setString(6, type);
			insertStmt.setNull(7, Types.BIGINT);
			insertStmt.setLong(8, poId);
			insertStmt.executeUpdate();
			try (ResultSet keys = insertStmt.getGeneratedKeys()) {
				assertTrue(keys.next());
				return keys.getLong(1);
			}
		}
	}

}