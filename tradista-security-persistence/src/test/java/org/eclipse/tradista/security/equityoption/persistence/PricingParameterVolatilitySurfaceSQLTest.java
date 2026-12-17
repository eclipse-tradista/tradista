package org.eclipse.tradista.security.equityoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Map;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.pricing.persistence.PricingParameterSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.eclipse.tradista.security.equity.model.Equity;
import org.eclipse.tradista.security.equity.persistence.EquitySQL;
import org.eclipse.tradista.security.equityoption.model.EquityOptionVolatilitySurface;
import org.eclipse.tradista.security.equityoption.model.PricingParameterVolatilitySurfaceModule;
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
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "EQUITY.sql",
			"QUOTE_SET.sql", "QUOTE.sql", "VOLATILITY_SURFACE.sql", "VOLATILITY_SURFACE_QUOTE.sql",
			"EQUITY_OPTION_VOLATILITY_SURFACE_POINT.sql", "EQUITY_OPTION_VOLATILITY_SURFACE_STRIKE.sql", "INDEX.sql",
			"CURVE.sql", "CURVE_POINT.sql", "CURVE_QUOTE.sql", "INTEREST_RATE_CURVE.sql", "FX_CURVE.sql",
			"PRICING_PARAMETER.sql", "PRICING_PARAMETER_VALUE.sql", "PRICING_PARAMETER_DISCOUNT_CURVE.sql",
			"PRICING_PARAMETER_INDEX_CURVE.sql", "PRICING_PARAMETER_FX_CURVE.sql",
			"PRICING_PARAMETER_CUSTOM_PRICER.sql", "BOOK.sql", "PRICING_PARAMETER_UNREALIZED_PNL_CALCULATION.sql",
			"PRICING_PARAMETER_EQUITY_OPTION_VOLATILITY_SURFACE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Equity equity;
	private EquityOptionVolatilitySurface surface;
	private long ppId;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM PRICING_PARAMETER_EQUITY_OPTION_VOLATILITY_SURFACE",
				"DELETE FROM PRICING_PARAMETER_UNREALIZED_PNL_CALCULATION", "DELETE FROM BOOK",
				"DELETE FROM PRICING_PARAMETER_CUSTOM_PRICER", "DELETE FROM PRICING_PARAMETER_FX_CURVE",
				"DELETE FROM PRICING_PARAMETER_INDEX_CURVE", "DELETE FROM PRICING_PARAMETER_DISCOUNT_CURVE",
				"DELETE FROM PRICING_PARAMETER_VALUE", "DELETE FROM PRICING_PARAMETER", "DELETE FROM FX_CURVE",
				"DELETE FROM INDEX", "DELETE FROM INTEREST_RATE_CURVE", "DELETE FROM CURVE_QUOTE",
				"DELETE FROM CURVE_POINT", "DELETE FROM CURVE", "DELETE FROM EQUITY_OPTION_VOLATILITY_SURFACE_STRIKE",
				"DELETE FROM EQUITY_OPTION_VOLATILITY_SURFACE_POINT", "DELETE FROM VOLATILITY_SURFACE_QUOTE",
				"DELETE FROM VOLATILITY_SURFACE", "DELETE FROM QUOTE", "DELETE FROM QUOTE_SET", "DELETE FROM EQUITY",
				"DELETE FROM SECURITY", "DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE",
				"DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("PP_VS_CAL");
		cal.setName("PP VS Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity po = new LegalEntity("PO_PPVS");
		po.setLongName("PO PPVS");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity issuer = new LegalEntity("ISS_PPVS");
		issuer.setLongName("Issuer PPVS");
		issuer.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(issuer);

		equity = Equity.builder(exchange, "FR0000120271").build();
		equity.setIssuer(issuer);
		equity.setCurrency(eur);
		equity.setIssueDate(LocalDate.of(2020, 1, 1));
		equity.setIssuePrice(new BigDecimal("50.00"));
		equity.setTradingSize(1L);
		equity.setTotalIssued(1000000L);
		equity.setPayDividend(false);
		equity.setActiveFrom(LocalDate.of(2020, 1, 1));
		equity.setActiveTo(LocalDate.of(2040, 1, 1));
		EquitySQL.saveEquity(equity);

		QuoteSet qs = new QuoteSet("QS_PPVS", po);
		QuoteSetSQL.saveQuoteSet(qs);

		surface = new EquityOptionVolatilitySurface("PP_EO_VS", po);
		surface.setQuoteSet(qs);
		EquityOptionVolatilitySurfaceSQL.saveEquityOptionVolatilitySurface(surface);

		PricingParameter pp = new PricingParameter("PP_VS", po);
		pp.setQuoteSet(qs);
		ppId = PricingParameterSQL.savePricingParameter(pp);
	}

	@Test
	void testSaveAndGetModule() throws Exception {
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(equity, surface));

		try (Connection con = TradistaDB.getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, ppId);
			PricingParameterVolatilitySurfaceModule loaded = PricingParameterVolatilitySurfaceSQL
					.getPricingParameterModuleByPricingParameterId(con, ppId);
			assertNotNull(loaded);
			assertEquals(1, loaded.getVolatilitySurfaces().size());
		}
	}

	@Test
	void testDeleteModule() throws Exception {
		PricingParameterVolatilitySurfaceModule module = new PricingParameterVolatilitySurfaceModule();
		module.setVolatilitySurfaces(Map.of(equity, surface));

		try (Connection con = TradistaDB.getConnection()) {
			PricingParameterVolatilitySurfaceSQL.savePricingParameterModule(con, module, ppId);
			assertTrue(PricingParameterVolatilitySurfaceSQL.deletePricingParameterModule(con, ppId));
			assertNull(PricingParameterVolatilitySurfaceSQL.getPricingParameterModuleByPricingParameterId(con, ppId));
		}
	}

}