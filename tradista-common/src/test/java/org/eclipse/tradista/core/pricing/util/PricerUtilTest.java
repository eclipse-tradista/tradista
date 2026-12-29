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

package org.eclipse.tradista.core.pricing.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import org.eclipse.tradista.core.marketdata.model.Curve;
import org.eclipse.tradista.core.marketdata.model.InterestRateCurve;
import org.eclipse.tradista.core.marketdata.model.RatePoint;
import org.eclipse.tradista.core.marketdata.service.CurveBusinessDelegate;
import org.eclipse.tradista.core.pricing.exception.PricerException;
import org.junit.jupiter.api.Test;

class PricerUtilTest {

	@Test
	void testGetValueAsOfDateFromCurveWhenPointsNull() {
		long curveId = 1L;
		LocalDate valueDate = LocalDate.of(2026, 6, 15);
		LocalDate min = valueDate.minusYears(1);
		LocalDate max = valueDate.plusYears(1);
		Curve<LocalDate, BigDecimal> curve = new InterestRateCurve("EURIBOR-3M", null);

		try (var _ = mockConstruction(CurveBusinessDelegate.class, (mock, _) -> {
			when(mock.getCurveById(curveId)).thenReturn(curve);
			when(mock.getCurvePointsByCurveAndDates(curve, min, max)).thenReturn(null);
		})) {
			assertThrows(PricerException.class, () -> PricerUtil.getValueAsOfDateFromCurve(curveId, valueDate));
		}
	}

	@Test
	void testGetValueAsOfDateFromCurveWhenPointsEmpty() {
		long curveId = 1L;
		LocalDate valueDate = LocalDate.of(2026, 6, 15);
		LocalDate min = valueDate.minusYears(1);
		LocalDate max = valueDate.plusYears(1);
		Curve<LocalDate, BigDecimal> curve = new InterestRateCurve("EURIBOR-3M", null);

		try (var _ = mockConstruction(CurveBusinessDelegate.class, (mock, _) -> {
			when(mock.getCurveById(curveId)).thenReturn(curve);
			when(mock.getCurvePointsByCurveAndDates(curve, min, max)).thenReturn(Collections.emptyList());
		})) {
			assertThrows(PricerException.class, () -> PricerUtil.getValueAsOfDateFromCurve(curveId, valueDate));
		}
	}

	@Test
	void testGetValueAsOfDateFromCurveWithExactPoint() throws PricerException {
		long curveId = 1L;
		LocalDate valueDate = LocalDate.of(2026, 6, 15);
		LocalDate min = valueDate.minusYears(1);
		LocalDate max = valueDate.plusYears(1);
		BigDecimal expectedRate = new BigDecimal("2.50");
		Curve<LocalDate, BigDecimal> curve = new InterestRateCurve("EURIBOR-3M", null);

		try (var _ = mockConstruction(CurveBusinessDelegate.class, (mock, _) -> {
			when(mock.getCurveById(curveId)).thenReturn(curve);
			when(mock.getCurvePointsByCurveAndDates(curve, min, max))
					.thenReturn(List.of(new RatePoint(valueDate, expectedRate)));
		})) {
			BigDecimal actualRate = PricerUtil.getValueAsOfDateFromCurve(curveId, valueDate);
			assertEquals(expectedRate, actualRate);
		}
	}
}