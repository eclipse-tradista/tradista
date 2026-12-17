package org.eclipse.tradista.ir.irswapoption.persistence;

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
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.SurfacePoint;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSQL;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.ir.irswapoption.model.SwaptionVolatilitySurface;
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

class SwaptionVolatilitySurfaceSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql", "QUOTE.sql", "VOLATILITY_SURFACE.sql",
					"VOLATILITY_SURFACE_QUOTE.sql", "SWAPTION_VOLATILITY_SURFACE_POINT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testSwaptionVolatilitySurfaceCRUD() {
		assertTrue(SwaptionVolatilitySurfaceSQL.saveSwaptionVolatilitySurface("SIMPLE_SURFACE"));
		SwaptionVolatilitySurface simple = SwaptionVolatilitySurfaceSQL
				.getSwaptionVolatilitySurfaceByName("SIMPLE_SURFACE");
		assertNotNull(simple);
		assertTrue(simple.getId() > 0);
		assertTrue(SwaptionVolatilitySurfaceSQL.deleteSwaptionVolatilitySurface(simple.getId()));
		assertNull(SwaptionVolatilitySurfaceSQL.getSwaptionVolatilitySurfaceById(simple.getId()));

		LegalEntity po = new LegalEntity("PO_VOL");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);

		QuoteSet qs = new QuoteSet("QS_VOL", po);
		QuoteSetSQL.saveQuoteSet(qs);

		Quote quote = new Quote("EUR_SWAPTION_1Y_5Y", QuoteType.VOLATILITY);
		QuoteSQL.saveQuote(quote);

		SwaptionVolatilitySurface surface = new SwaptionVolatilitySurface("EUR_SWAPTION_VOL", po);
		surface.setAlgorithm("Linear");
		surface.setInterpolator("Linear");
		surface.setInstance("CLOSE");
		surface.setQuoteDate(LocalDate.of(2026, 8, 1));
		surface.setQuoteSet(qs);
		surface.setQuotes(List.of(quote));
		surface.setPoints(List.of(new SurfacePoint<>(1, 5, new BigDecimal("0.25"))));

		long id = SwaptionVolatilitySurfaceSQL.saveSwaptionVolatilitySurface(surface);
		assertTrue(id > 0);

		SwaptionVolatilitySurface byId = SwaptionVolatilitySurfaceSQL.getSwaptionVolatilitySurfaceById(id);
		assertNotNull(byId);
		assertEquals("EUR_SWAPTION_VOL", byId.getName());
		assertEquals(1, byId.getPoints().size());
		assertEquals(1, byId.getQuotes().size());

		Set<SwaptionVolatilitySurface> all = SwaptionVolatilitySurfaceSQL.getAllSwaptionVolatilitySurfaces();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<SwaptionVolatilitySurface> byPo = SwaptionVolatilitySurfaceSQL.getSwaptionVolatilitySurfacesByPoId(poId);
		assertNotNull(byPo);
		assertEquals(1, byPo.size());

		BigDecimal vol = SwaptionVolatilitySurfaceSQL
				.getVolatilityBySurfaceNameTimeToMaturityAndTenor("EUR_SWAPTION_VOL", 1, 5);
		assertEquals(0, new BigDecimal("0.25").compareTo(vol));

		assertTrue(SwaptionVolatilitySurfaceSQL.saveSwaptionVolatilitySurfacePoints(id,
				List.of(new SurfacePoint<>(2.0f, 10.0f, 0.30f)), 2.0f, 10.0f));
		List<SurfacePoint<Number, Number, Number>> filteredPoints = SwaptionVolatilitySurfaceSQL
				.getSwaptionVolatilitySurfacePointsBySurfaceIdOptionAndSwapLifetimes(id, 2.0f, 10.0f);
		assertNotNull(filteredPoints);
		assertEquals(1, filteredPoints.size());

		List<SurfacePoint<Integer, Integer, BigDecimal>> allPoints = SwaptionVolatilitySurfaceSQL
				.getSwaptionVolatilitySurfacePointsBySurfaceId(id);
		assertNotNull(allPoints);
		assertEquals(2, allPoints.size());

		byId.setAlgorithm("Spline");
		SwaptionVolatilitySurfaceSQL.saveSwaptionVolatilitySurface(byId);
		assertEquals("Spline", SwaptionVolatilitySurfaceSQL.getSwaptionVolatilitySurfaceById(id).getAlgorithm());

		assertTrue(SwaptionVolatilitySurfaceSQL.deleteSwaptionVolatilitySurface(id));
		assertNull(SwaptionVolatilitySurfaceSQL.getSwaptionVolatilitySurfaceById(id));
	}

}