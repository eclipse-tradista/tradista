package org.eclipse.tradista.fx.fxoption.persistence;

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
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.model.CurrencyPair;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.fx.fxoption.model.FXVolatilitySurface;
import org.eclipse.tradista.fx.fxoption.model.PricingParameterVolatilitySurfaceModule;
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
			.withScripts("CALENDAR.sql", "WEEK_END.sql", "HOLIDAY.sql", "CURRENCY.sql", "LEGAL_ENTITY.sql",
					"QUOTE_SET.sql", "QUOTE.sql", "PRICING_PARAMETER.sql", "VOLATILITY_SURFACE.sql",
					"VOLATILITY_SURFACE_QUOTE.sql", "FX_VOLATILITY_SURFACE_DELTA.sql",
					"FX_VOLATILITY_SURFACE_POINT.sql", "PRICING_PARAMETER_FX_VOLATILITY_SURFACE.sql")
			.withStatements("INSERT INTO QUOTE_SET (NAME) VALUES ('QS_VS')",
					"INSERT INTO PRICING_PARAMETER (NAME, QUOTE_SET_ID) VALUES ('PP_VS', 1)")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private CurrencyPair pair;
	private FXVolatilitySurface surface;

	@BeforeEach
	void setUpData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM PRICING_PARAMETER_FX_VOLATILITY_SURFACE", "DELETE FROM FX_VOLATILITY_SURFACE_POINT",
				"DELETE FROM FX_VOLATILITY_SURFACE_DELTA", "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM CURRENCY");

		Currency eur = TradistaTestUtil.createCurrency("Euro");
		eur.setId(CurrencySQL.saveCurrency(eur));

		Currency usd = new Currency("USD");
		usd.setName("US Dollar");
		usd.setId(CurrencySQL.saveCurrency(usd));

		pair = new CurrencyPair(eur, usd);

		surface = new FXVolatilitySurface("PP_EURUSD_VOL", null);
		surface.setId(FXVolatilitySurfaceSQL.saveFXVolatilitySurface(surface));
	}

	@Test
	void testSaveAndGetPricingParameterModule() throws Exception {
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(pair, surface));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, 1L);

			PricingParameterVolatilitySurfaceModule loaded = PricingParameterVolatilitySurfaceSQL
					.getPricingParameterModuleByPricingParameterId(con, 1L);
			assertNotNull(loaded);
			FXVolatilitySurface loadedSurface = loaded.getFXVolatilitySurface(pair);
			assertNotNull(loadedSurface);
			assertEquals("PP_EURUSD_VOL", loadedSurface.getName());
		}
	}

	@Test
	void testDeletePricingParameterModule() throws Exception {
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(pair, surface));

		try (Connection con = DB.getDataSource().getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, 1L);
			assertTrue(PricingParameterVolatilitySurfaceSQL.deletePricingParameterModule(con, 1L));
			assertNull(PricingParameterVolatilitySurfaceSQL.getPricingParameterModuleByPricingParameterId(con, 1L));
		}
	}

}