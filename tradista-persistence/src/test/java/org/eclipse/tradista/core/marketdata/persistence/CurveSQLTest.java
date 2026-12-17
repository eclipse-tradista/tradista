package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.LocalDate;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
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

class CurveSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql",
			"QUOTE.sql", "CURVE.sql", "CURVE_POINT.sql", "CURVE_QUOTE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM CURVE_QUOTE", "DELETE FROM CURVE_POINT",
				"DELETE FROM CURVE", "DELETE FROM QUOTE");
	}

	private long insertCurve(String name) throws Exception {
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertCurve = CurveSQL.getInsertCurvePreparedStatement(con)) {
			insertCurve.setString(1, name);
			insertCurve.setString(2, "Bootstrap");
			insertCurve.setString(3, "Linear");
			insertCurve.setString(4, "CLOSE");
			insertCurve.setDate(5, Date.valueOf(LocalDate.of(2026, 6, 15)));
			insertCurve.setNull(6, Types.BIGINT);
			insertCurve.setNull(7, Types.BIGINT);
			insertCurve.executeUpdate();
			try (ResultSet rs = insertCurve.getGeneratedKeys()) {
				assertTrue(rs.next());
				return rs.getLong(1);
			}
		}
	}

	@Test
	void testInsertAndUpdateCurvePreparedStatements() throws Exception {
		long curveId = insertCurve("EUR_CURVE");

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement updateCurve = CurveSQL.getUpdateCurvePreparedStatement(con)) {
			updateCurve.setString(1, "EUR_CURVE_V2");
			updateCurve.setString(2, "Bootstrap");
			updateCurve.setString(3, "Cubic");
			updateCurve.setString(4, "BID");
			updateCurve.setNull(5, Types.DATE);
			updateCurve.setNull(6, Types.BIGINT);
			updateCurve.setNull(7, Types.BIGINT);
			updateCurve.setLong(8, curveId);
			assertEquals(1, updateCurve.executeUpdate());
		}
	}

	@Test
	void testCurvePointAndQuotePreparedStatements() throws Exception {
		Quote quote = new Quote("EUR.3M", QuoteType.INTEREST_RATE);
		long quoteId = QuoteSQL.saveQuote(quote);
		long curveId = insertCurve("EUR_CURVE");

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertPoint = CurveSQL.getInsertCurvePointPreparedStatement(con);
				PreparedStatement insertQuote = CurveSQL.getInsertCurveQuotePreparedStatement(con)) {
			insertPoint.setLong(1, curveId);
			insertPoint.setDate(2, Date.valueOf(LocalDate.of(2026, 9, 15)));
			insertPoint.setBigDecimal(3, new BigDecimal("0.025"));
			assertEquals(1, insertPoint.executeUpdate());

			insertQuote.setLong(1, curveId);
			insertQuote.setLong(2, quoteId);
			assertEquals(1, insertQuote.executeUpdate());
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement selectPoints = con.prepareStatement(CurveSQL.getCurvePointSelectQuery());
				ResultSet rs = selectPoints.executeQuery()) {
			assertTrue(rs.next());
			assertEquals(0, new BigDecimal("0.025").compareTo(rs.getBigDecimal("RATE")));
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement delPoints = CurveSQL.getDeleteCurvePointsByCurveIdPreparedStatement(con);
				PreparedStatement delQuotes = CurveSQL.getDeleteCurveQuotesByCurveIdPreparedStatement(con)) {
			delPoints.setLong(1, curveId);
			assertEquals(1, delPoints.executeUpdate());
			delQuotes.setLong(1, curveId);
			assertEquals(1, delQuotes.executeUpdate());
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement selectPoints = con.prepareStatement(CurveSQL.getCurvePointSelectQuery());
				ResultSet rs = selectPoints.executeQuery()) {
			assertFalse(rs.next());
		}
	}

}