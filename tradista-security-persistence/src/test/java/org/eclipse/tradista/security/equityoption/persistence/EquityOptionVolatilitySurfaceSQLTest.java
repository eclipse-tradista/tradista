package org.eclipse.tradista.security.equityoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.model.SurfacePoint;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.security.equityoption.model.EquityOptionVolatilitySurface;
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

class EquityOptionVolatilitySurfaceSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql",
			"QUOTE.sql", "VOLATILITY_SURFACE.sql", "VOLATILITY_SURFACE_QUOTE.sql",
			"EQUITY_OPTION_VOLATILITY_SURFACE_POINT.sql", "EQUITY_OPTION_VOLATILITY_SURFACE_STRIKE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;
	private QuoteSet qs;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM EQUITY_OPTION_VOLATILITY_SURFACE_STRIKE",
				"DELETE FROM EQUITY_OPTION_VOLATILITY_SURFACE_POINT", "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM QUOTE", "DELETE FROM QUOTE_SET",
				"DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_VS");
		po.setLongName("Processing Org VS");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		qs = new QuoteSet("QS_VS", po);
		QuoteSetSQL.saveQuoteSet(qs);
	}

	private EquityOptionVolatilitySurface createSampleSurface(String name) {
		EquityOptionVolatilitySurface surface = new EquityOptionVolatilitySurface(name, po);
		surface.setAlgorithm("Linear");
		surface.setInterpolator("Linear");
		surface.setInstance("CLOSE");
		surface.setQuoteDate(LocalDate.of(2026, 1, 15));
		surface.setQuoteSet(qs);
		surface.setStrikes(List.of(new BigDecimal("50.00"), new BigDecimal("60.00")));
		surface.setPoints(List.of(new SurfacePoint<>(30, new BigDecimal("50.00"), new BigDecimal("0.22"))));
		return surface;
	}

	@Test
	void testSaveAndGetByIdAndName() {
		long id = EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurface(createSampleSurface("EO_VS_1"));
		assertTrue(id > 0);

		EquityOptionVolatilitySurface loaded = EquityOptionVolatilitySurfaceSQL
				.getEquityOptionVolatilitySurfaceById(id);
		assertNotNull(loaded);
		assertEquals("EO_VS_1", loaded.getName());
		assertEquals(2, loaded.getStrikes().size());
		assertEquals(1, loaded.getPoints().size());

		assertNotNull(EquityOptionVolatilitySurfaceSQL.getEquityOptionVolatilitySurfaceByName("EO_VS_1"));
	}

	@Test
	void testGetAll() {
		EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurface(createSampleSurface("EO_VS_ALL"));

		Set<EquityOptionVolatilitySurface> all = EquityOptionVolatilitySurfaceSQL
				.getAllEquityOptionVolatilitySurfaces();
		assertNotNull(all);
		assertEquals(1, all.size());
	}

	@Test
	void testSavePointsAndGetVolatility() {
		long id = EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurface(createSampleSurface("EO_VS_PTS"));

		assertTrue(EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurfacePoints(id,
				List.of(new SurfacePoint<>(60L, new BigDecimal("60.00"), new BigDecimal("0.25"))), 60L,
				new BigDecimal("60.00")));

		BigDecimal vol = EquityOptionVolatilitySurfaceSQL.getVolatilityBySurfaceNameOptionExpiryAndStrike("EO_VS_PTS",
				60L, 60.00);
		assertNotNull(vol);
		assertEquals(0, new BigDecimal("0.25").compareTo(vol));
	}

	@Test
	void testDelete() {
		long id = EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurface(createSampleSurface("EO_VS_DEL"));

		assertTrue(EquityOptionVolatilitySurfaceSQL.deleteEquityOptionVolatilitySurface(id));
		assertNull(EquityOptionVolatilitySurfaceSQL.getEquityOptionVolatilitySurfaceById(id));
	}

}