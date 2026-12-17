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
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.InterestRateCurve;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.RatePoint;
import org.eclipse.tradista.core.marketdata.model.ZeroCouponCurve;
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

class InterestRateCurveSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql",
			"QUOTE.sql", "CURVE.sql", "CURVE_POINT.sql", "CURVE_QUOTE.sql", "INTEREST_RATE_CURVE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;
	private QuoteSet qs;
	private Quote q;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM INTEREST_RATE_CURVE",
				"DELETE FROM CURVE_QUOTE", "DELETE FROM CURVE_POINT", "DELETE FROM CURVE", "DELETE FROM QUOTE",
				"DELETE FROM QUOTE_SET", "DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_IRC");
		po.setLongName("PO IR Curve");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		qs = new QuoteSet("IR_QS", po);
		QuoteSetSQL.saveQuoteSet(qs);

		q = new Quote("EURIBOR.3M", QuoteType.INTEREST_RATE);
		QuoteSQL.saveQuote(q);
	}

	private long saveSampleZeroCouponCurve(LocalDate ptDate) {
		ZeroCouponCurve zc = new ZeroCouponCurve("EUR_ZC", po);
		zc.setAlgorithm("Bootstrap");
		zc.setInterpolator("Linear");
		zc.setInstance("CLOSE");
		zc.setQuoteDate(LocalDate.of(2026, 6, 15));
		zc.setQuoteSet(qs);
		zc.setQuotes(List.of(q));
		zc.setPoints(Map.of(ptDate, new BigDecimal("0.0325")));
		return InterestRateCurveSQL.saveInterestRateCurve(zc);
	}

	@Test
	void testSaveAndQueryInterestRateAndZeroCouponCurves() {
		long zcId = saveSampleZeroCouponCurve(LocalDate.of(2026, 8, 15));
		assertTrue(zcId > 0);

		InterestRateCurve byId = InterestRateCurveSQL.getInterestRateCurveById(zcId);
		assertNotNull(byId);
		assertTrue(byId instanceof ZeroCouponCurve);
		assertNotNull(InterestRateCurveSQL.getInterestRateCurveByName("EUR_ZC"));
		assertNotNull(InterestRateCurveSQL.getInterestRateCurveByNameAndPo("EUR_ZC", po.getId()));

		Set<InterestRateCurve> all = InterestRateCurveSQL.getAllInterestRateCurves();
		assertEquals(1, all.size());
		assertEquals(1, InterestRateCurveSQL.getInterestRateCurvesByPoId(po.getId()).size());
		assertEquals(1, InterestRateCurveSQL.getAllZeroCouponCurves().size());
		assertEquals(1, InterestRateCurveSQL.getZeroCouponCurvesByPoId(po.getId()).size());
	}

	@Test
	void testInterestRateCurvePointsQueriesAndSavePoints() {
		LocalDate ptDate = LocalDate.of(2026, 8, 15);
		long zcId = saveSampleZeroCouponCurve(ptDate);

		assertEquals(1, InterestRateCurveSQL.getInterestRateCurvePointsByCurveId(zcId).size());
		assertEquals(1, InterestRateCurveSQL
				.getAllInterestRateCurvePointsByCurveIdAndDate(zcId, Year.of(2026), Month.AUGUST).size());
		assertEquals(1, InterestRateCurveSQL.getInterestRateCurvePointsByCurveIdAndDates(zcId, ptDate, ptDate).size());

		assertTrue(InterestRateCurveSQL.saveInterestRateCurvePoints(zcId,
				List.of(new RatePoint(ptDate, new BigDecimal("0.0350"))), Year.of(2026), Month.AUGUST));
		assertEquals(0, new BigDecimal("0.0350")
				.compareTo(InterestRateCurveSQL.getInterestRateCurvePointsByCurveId(zcId).get(0).getRate()));
	}

	@Test
	void testSaveSimpleAndDeleteInterestRateCurve() {
		long zcId = saveSampleZeroCouponCurve(LocalDate.of(2026, 8, 15));
		assertTrue(InterestRateCurveSQL.deleteInterestRateCurve(zcId));
		assertNull(InterestRateCurveSQL.getInterestRateCurveById(zcId));

		long simpleId = InterestRateCurveSQL.saveInterestRateCurve("SIMPLE_IR", InterestRateCurve.INTEREST_RATE_CURVE);
		assertTrue(simpleId > 0);
		assertTrue(InterestRateCurveSQL.deleteInterestRateCurve(simpleId));
	}

}