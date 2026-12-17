package org.eclipse.tradista.ir.irswapoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;
import java.util.Map;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.ir.irswapoption.model.PricingParameterVolatilitySurfaceModule;
import org.eclipse.tradista.ir.irswapoption.model.SwaptionVolatilitySurface;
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

class PricingParameterVolatilitySurfaceSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql", "QUOTE.sql", "VOLATILITY_SURFACE.sql",
					"VOLATILITY_SURFACE_QUOTE.sql", "SWAPTION_VOLATILITY_SURFACE_POINT.sql", "INDEX.sql",
					"PRICING_PARAMETER.sql", "PRICING_PARAMETER_SWAPTION_VOLATILITY_SURFACE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM PRICING_PARAMETER_SWAPTION_VOLATILITY_SURFACE", "DELETE FROM PRICING_PARAMETER",
				"DELETE FROM SWAPTION_VOLATILITY_SURFACE_POINT", "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM INDEX", "DELETE FROM QUOTE_SET",
				"DELETE FROM LEGAL_ENTITY");
	}

	private record ModuleFixture(long ppId, Index index, SwaptionVolatilitySurface surface) {
	}

	private ModuleFixture createFixture() throws Exception {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		long poId = LegalEntitySQL.saveLegalEntity(po);

		QuoteSet qs = new QuoteSet("QS_PP", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO PRICING_PARAMETER(NAME, QUOTE_SET_ID, PROCESSING_ORG_ID) VALUES ('PP_TEST', " + qsId + ", "
						+ poId + ")");

		long ppId;
		try (Connection con = DB.getDataSource().getConnection();
				var stmt = con.createStatement();
				var rs = stmt.executeQuery("SELECT ID FROM PRICING_PARAMETER WHERE NAME = 'PP_TEST'")) {
			assertTrue(rs.next());
			ppId = rs.getLong(1);
		}

		Index index = new Index("EURIBOR");
		index.setPrefixed(false);
		IndexSQL.saveIndex(index);

		SwaptionVolatilitySurface surface = new SwaptionVolatilitySurface("PP_VOL_SURFACE", po);
		surface.setQuoteSet(qs);
		SwaptionVolatilitySurfaceSQL.saveSwaptionVolatilitySurface(surface);

		return new ModuleFixture(ppId, index, surface);
	}

	@Test
	void testSaveAndGetPricingParameterModule() throws Exception {
		ModuleFixture fixture = createFixture();
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(fixture.index(), fixture.surface()));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, fixture.ppId());

			PricingParameterVolatilitySurfaceModule loaded = PricingParameterVolatilitySurfaceSQL
					.getPricingParameterModuleByPricingParameterId(con, fixture.ppId());
			assertNotNull(loaded);
			assertEquals(1, loaded.getVolatilitySurfaces().size());
			assertEquals("PP_VOL_SURFACE", loaded.getVolatilitySurfaces().get(fixture.index()).getName());
		}
	}

	@Test
	void testDeletePricingParameterModule() throws Exception {
		ModuleFixture fixture = createFixture();
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(fixture.index(), fixture.surface()));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, fixture.ppId());

			assertTrue(PricingParameterVolatilitySurfaceSQL.deletePricingParameterModule(con, fixture.ppId()));
			assertNull(PricingParameterVolatilitySurfaceSQL.getPricingParameterModuleByPricingParameterId(con,
					fixture.ppId()));
		}
	}

}