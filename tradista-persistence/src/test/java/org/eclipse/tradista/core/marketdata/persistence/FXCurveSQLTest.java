package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.util.List;
import java.util.Map;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.FXCurve;
import org.eclipse.tradista.core.marketdata.model.InterestRateCurve;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.RatePoint;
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

class FXCurveSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql",
			"HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql", "QUOTE_SET.sql", "QUOTE.sql", "CURVE.sql", "CURVE_POINT.sql",
			"CURVE_QUOTE.sql", "INTEREST_RATE_CURVE.sql", "FX_CURVE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;
	private Currency eur;
	private Currency usd;
	private InterestRateCurve eurIr;
	private InterestRateCurve usdIr;
	private QuoteSet qs;
	private Quote q;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FX_CURVE",
				"DELETE FROM INTEREST_RATE_CURVE", "DELETE FROM CURVE_QUOTE", "DELETE FROM CURVE_POINT",
				"DELETE FROM CURVE", "DELETE FROM QUOTE", "DELETE FROM QUOTE_SET", "DELETE FROM CURRENCY",
				"DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_FXC");
		po.setLongName("PO FX Curve");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		eur = new Currency("EUR");
		eur.setName("Euro");
		CurrencySQL.saveCurrency(eur);

		usd = new Currency("USD");
		usd.setName("US Dollar");
		CurrencySQL.saveCurrency(usd);

		eurIr = new InterestRateCurve("EUR_IR", po);
		eurIr.setPoints(Map.of());
		InterestRateCurveSQL.saveInterestRateCurve(eurIr);

		usdIr = new InterestRateCurve("USD_IR", po);
		usdIr.setPoints(Map.of());
		InterestRateCurveSQL.saveInterestRateCurve(usdIr);

		qs = new QuoteSet("FX_QS", po);
		QuoteSetSQL.saveQuoteSet(qs);

		q = new Quote("EUR/USD", QuoteType.EXCHANGE_RATE);
		QuoteSQL.saveQuote(q);
	}

	private long saveSampleFXCurve(LocalDate ptDate) {
		FXCurve curve = new FXCurve("EURUSD_CURVE", po);
		curve.setAlgorithm("Interpolation");
		curve.setInterpolator("Linear");
		curve.setInstance("CLOSE");
		curve.setQuoteDate(LocalDate.of(2026, 6, 15));
		curve.setQuoteSet(qs);
		curve.setPrimaryCurrency(eur);
		curve.setQuoteCurrency(usd);
		curve.setPrimaryCurrencyIRCurve(eurIr);
		curve.setQuoteCurrencyIRCurve(usdIr);
		curve.setQuotes(List.of(q));
		curve.setPoints(Map.of(ptDate, new BigDecimal("1.1050")));
		return FXCurveSQL.saveFXCurve(curve);
	}

	@Test
	void testSaveAndQueryFXCurve() {
		long curveId = saveSampleFXCurve(LocalDate.of(2026, 7, 15));
		assertTrue(curveId > 0);

		FXCurve byId = FXCurveSQL.getFXCurveById(curveId);
		assertNotNull(byId);
		assertEquals("EURUSD_CURVE", byId.getName());
		assertEquals("EUR", byId.getPrimaryCurrency().getIsoCode());

		assertNotNull(FXCurveSQL.getFXCurveByName("EURUSD_CURVE"));
		assertNotNull(FXCurveSQL.getFXCurveByNameAndPo("EURUSD_CURVE", po.getId()));
		assertEquals(1, FXCurveSQL.getAllFXCurves().size());
		assertEquals(1, FXCurveSQL.getFXCurvesByPoId(po.getId()).size());
	}

	@Test
	void testFXCurvePointsQueriesAndSavePoints() {
		LocalDate ptDate = LocalDate.of(2026, 7, 15);
		long curveId = saveSampleFXCurve(ptDate);

		assertEquals(1, FXCurveSQL.getFXCurvePointsByCurveId(curveId).size());
		assertEquals(1, FXCurveSQL.getAllFXCurvePointsByCurveIdAndDate(curveId, Year.of(2026), Month.JULY).size());
		assertEquals(1, FXCurveSQL.getFXCurvePointsByCurveIdAndDates(curveId, ptDate, ptDate).size());

		assertTrue(FXCurveSQL.saveFXCurvePoints(curveId, List.of(new RatePoint(ptDate, new BigDecimal("1.1200"))),
				Year.of(2026), Month.JULY));
		assertEquals(0,
				new BigDecimal("1.1200").compareTo(FXCurveSQL.getFXCurvePointsByCurveId(curveId).get(0).getRate()));
	}

	@Test
	void testSaveSimpleAndDeleteFXCurve() {
		long curveId = saveSampleFXCurve(LocalDate.of(2026, 7, 15));
		assertTrue(FXCurveSQL.deleteFXCurve(curveId));
		assertNull(FXCurveSQL.getFXCurveById(curveId));

		long simpleId = FXCurveSQL.saveFXCurve("SIMPLE_FX");
		assertTrue(simpleId > 0);
		assertTrue(FXCurveSQL.deleteFXCurve(simpleId));
	}

}