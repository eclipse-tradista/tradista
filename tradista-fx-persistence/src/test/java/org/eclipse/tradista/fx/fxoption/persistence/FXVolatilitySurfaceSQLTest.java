package org.eclipse.tradista.fx.fxoption.persistence;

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
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.SurfacePoint;
import org.eclipse.tradista.fx.fxoption.model.FXVolatilitySurface;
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

class FXVolatilitySurfaceSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql",
			"QUOTE.sql", "VOLATILITY_SURFACE.sql", "VOLATILITY_SURFACE_QUOTE.sql", "FX_VOLATILITY_SURFACE_DELTA.sql",
			"FX_VOLATILITY_SURFACE_POINT.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FX_VOLATILITY_SURFACE_POINT",
				"DELETE FROM FX_VOLATILITY_SURFACE_DELTA", "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM LEGAL_ENTITY");
	}

	private FXVolatilitySurface createSampleSurface() {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		FXVolatilitySurface surface = new FXVolatilitySurface("EURUSD_VOL", po);
		surface.setAlgorithm("CubicSpline");
		surface.setInterpolator("Linear");
		surface.setInstance("CLOSE");
		surface.setQuoteDate(LocalDate.of(2026, 5, 1));
		surface.setDeltas(List.of(new BigDecimal("0.25"), new BigDecimal("0.50")));
		surface.setPoints(List.of(new SurfacePoint<>(30, new BigDecimal("1.10"), new BigDecimal("0.12"))));
		return surface;
	}

	@Test
	void testSaveAndGetFXVolatilitySurfaceByIdAndName() {
		long id = FXVolatilitySurfaceSQL.saveFXVolatilitySurface(createSampleSurface());
		assertTrue(id > 0);

		FXVolatilitySurface byId = FXVolatilitySurfaceSQL.getFXVolatilitySurfaceById(id);
		assertNotNull(byId);
		assertEquals("EURUSD_VOL", byId.getName());
		assertEquals(2, byId.getDeltas().size());
		assertEquals(1, byId.getPoints().size());

		FXVolatilitySurface byName = FXVolatilitySurfaceSQL.getFXVolatilitySurfaceByName("EURUSD_VOL");
		assertNotNull(byName);
		assertEquals(id, byName.getId());
	}

	@Test
	void testGetAllFXVolatilitySurfaces() {
		long id = FXVolatilitySurfaceSQL.saveFXVolatilitySurface(createSampleSurface());
		Set<FXVolatilitySurface> all = FXVolatilitySurfaceSQL.getAllFXVolatilitySurfaces();
		assertNotNull(all);
		assertTrue(all.stream().anyMatch(s -> s.getId() == id));
	}

	@Test
	void testSaveAndGetVolatilityPoints() {
		long id = FXVolatilitySurfaceSQL.saveFXVolatilitySurface(createSampleSurface());

		assertEquals(0, new BigDecimal("0.12").compareTo(
				FXVolatilitySurfaceSQL.getVolatilityBySurfaceNameOptionExpiryAndStrike("EURUSD_VOL", 30L, 1.10)));
		assertEquals(0, new BigDecimal("0.12")
				.compareTo(FXVolatilitySurfaceSQL.getVolatilityBySurfaceNameOptionExpiry("EURUSD_VOL", 30)));

		assertTrue(FXVolatilitySurfaceSQL.saveFXVolatilitySurfacePoints(id,
				List.of(new SurfacePoint<>(30L, new BigDecimal("1.10"), new BigDecimal("0.15"))), 30L,
				new BigDecimal("1.10")));
		assertEquals(0, new BigDecimal("0.15").compareTo(
				FXVolatilitySurfaceSQL.getVolatilityBySurfaceNameOptionExpiryAndStrike("EURUSD_VOL", 30L, 1.10)));
	}

	@Test
	void testDeleteFXVolatilitySurface() {
		long id = FXVolatilitySurfaceSQL.saveFXVolatilitySurface(createSampleSurface());
		assertTrue(FXVolatilitySurfaceSQL.deleteFXVolatilitySurface(id));
		assertNull(FXVolatilitySurfaceSQL.getFXVolatilitySurfaceById(id));
	}

}