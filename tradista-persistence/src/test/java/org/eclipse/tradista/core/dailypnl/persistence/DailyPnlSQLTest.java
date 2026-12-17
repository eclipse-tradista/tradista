package org.eclipse.tradista.core.dailypnl.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.dailypnl.model.DailyPnl;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.position.persistence.PositionDefinitionSQL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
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

class DailyPnlSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql",
			"HOLIDAY.sql", "WEEK_END.sql", "BOOK.sql", "CURRENCY.sql", "EXCHANGE.sql", "PRODUCT.sql", "QUOTE_SET.sql",
			"PRICING_PARAMETER.sql", "POSITION_DEFINITION.sql", "DAILY_PNL.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConstruction(
						ConfigurationBusinessDelegate.class, (mock, context) -> {
							when(mock.getScale()).thenReturn((short) 2);
							when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
						});
				return () -> {
					mockedConfig.close();
					mocked.close();
				};
			});

	private Calendar cal;
	private PositionDefinition posDef;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM DAILY_PNL",
				"DELETE FROM POSITION_DEFINITION", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY",
				"DELETE FROM CALENDAR", "DELETE FROM LEGAL_ENTITY");
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		long poId = LegalEntitySQL.saveLegalEntity(po);

		cal = new Calendar("PNLCAL");
		cal.setName("PNL Calendar");
		CalendarSQL.saveCalendar(cal);

		long posDefId;
		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement(
						"INSERT INTO POSITION_DEFINITION (NAME, PROCESSING_ORG_ID) VALUES (?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setString(1, "POS_DEF_1");
			stmt.setLong(2, poId);
			stmt.executeUpdate();
			try (ResultSet rs = stmt.getGeneratedKeys()) {
				rs.next();
				posDefId = rs.getLong(1);
			}
		}

		posDef = TradistaTestUtil.createPositionDefinition("POS_DEF_1", po);
		posDef.setId(posDefId);
	}

	@Test
	void testSaveAndGetDailyPnlByPositionDefinitionCalendarAndValueDate() {
		try (MockedStatic<PositionDefinitionSQL> mockedPosDefSql = mockStatic(PositionDefinitionSQL.class)) {
			mockedPosDefSql.when(() -> PositionDefinitionSQL.getPositionDefinitionById(posDef.getId()))
					.thenReturn(posDef);

			LocalDate valueDate = LocalDate.of(2026, 6, 15);
			DailyPnl dailyPnl = new DailyPnl(posDef, cal, valueDate);
			dailyPnl.setPnl(new BigDecimal("1234.567"));
			dailyPnl.setRealizedPnl(new BigDecimal("1000.00"));
			dailyPnl.setUnrealizedPnl(new BigDecimal("234.567"));

			long id = DailyPnlSQL.saveDailyPnl(dailyPnl);
			assertTrue(id > 0);

			DailyPnl loaded = DailyPnlSQL.getDailyPnlByPositionDefinitionCalendarAndValueDate(posDef, cal, valueDate);
			assertNotNull(loaded);
			assertEquals(0, new BigDecimal("1234.57").compareTo(loaded.getPnl()));
		}
	}

	@Test
	void testUpdateAndQueryDailyPnlsByDateRange() {
		try (MockedStatic<PositionDefinitionSQL> mockedPosDefSql = mockStatic(PositionDefinitionSQL.class)) {
			mockedPosDefSql.when(() -> PositionDefinitionSQL.getPositionDefinitionById(posDef.getId()))
					.thenReturn(posDef);

			LocalDate valueDate = LocalDate.of(2026, 6, 15);
			DailyPnl dailyPnl = new DailyPnl(posDef, cal, valueDate);
			dailyPnl.setPnl(new BigDecimal("1234.57"));
			dailyPnl.setRealizedPnl(new BigDecimal("1000.00"));
			dailyPnl.setUnrealizedPnl(new BigDecimal("234.57"));
			DailyPnlSQL.saveDailyPnl(dailyPnl);

			dailyPnl.setPnl(new BigDecimal("2000.00"));
			DailyPnlSQL.saveDailyPnl(dailyPnl);

			Set<DailyPnl> pnls = DailyPnlSQL.getDailyPnlsByPositionDefinitionCalendarAndValueDate(posDef.getId(),
					"PNLCAL", valueDate.minusDays(1), valueDate.plusDays(1));
			assertNotNull(pnls);
			assertEquals(1, pnls.size());
			assertEquals(0, new BigDecimal("2000.00").compareTo(pnls.iterator().next().getPnl()));
		}
	}

}