package org.eclipse.tradista.core.position.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.error.model.Error.Status;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.position.model.PositionCalculationError;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.pricing.persistence.PricingParameterSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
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

class PositionCalculationErrorSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("ERROR.sql", "LEGAL_ENTITY.sql", "CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql",
					"INDEX.sql", "BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql",
					"QUOTE_SET.sql", "CURVE.sql", "INTEREST_RATE_CURVE.sql", "FX_CURVE.sql", "PRICING_PARAMETER.sql",
					"PRICING_PARAMETER_VALUE.sql", "PRICING_PARAMETER_INDEX_CURVE.sql",
					"PRICING_PARAMETER_DISCOUNT_CURVE.sql", "PRICING_PARAMETER_FX_CURVE.sql",
					"PRICING_PARAMETER_CUSTOM_PRICER.sql", "POSITION_DEFINITION.sql", "POSITION_CALCULATION_ERROR.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testSaveSolveGetAndDeletePositionCalculationErrors() {
		LegalEntity po = new LegalEntity("PO_PCE");
		po.setLongName("PO PCE");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);
		po.setId(poId);

		Book book = new Book("BOOK_PCE", po);
		long bookId = BookSQL.saveBook(book);
		book.setId(bookId);

		Currency ccy = new Currency("GBP");
		ccy.setName("British Pound");
		long ccyId = CurrencySQL.saveCurrency(ccy);
		ccy.setId(ccyId);

		QuoteSet qs = new QuoteSet("QS_PCE", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);
		qs.setId(qsId);

		PricingParameter pp = new PricingParameter("PP_PCE", po);
		pp.setQuoteSet(qs);
		long ppId = PricingParameterSQL.savePricingParameter(pp);
		pp.setId(ppId);

		PositionDefinition pd = new PositionDefinition("POS_DEF_PCE", po);
		pd.setBook(book);
		pd.setCurrency(ccy);
		pd.setPricingParameter(pp);
		long pdId = PositionDefinitionSQL.savePositionDefinition(pd);
		pd.setId(pdId);

		PositionCalculationError err = new PositionCalculationError();
		err.setPositionDefinition(pd);
		err.setValueDate(LocalDate.of(2026, 6, 15));
		err.setErrorDate(LocalDateTime.now());
		err.setErrorMessage("Missing quote");
		err.setStatus(Status.UNSOLVED);

		assertTrue(PositionCalculationErrorSQL.savePositionCalculationErrors(List.of(err)));
		assertTrue(err.getId() > 0);

		List<PositionCalculationError> fetched = PositionCalculationErrorSQL.getPositionCalculationErrors(pdId,
				Status.UNSOLVED, 0, 0, null, null, null, null, null, null);
		assertNotNull(fetched);
		assertEquals(1, fetched.size());

		PositionCalculationErrorSQL.solvePositionCalculationError(pdId, LocalDate.of(2026, 6, 16));
		List<PositionCalculationError> solved = PositionCalculationErrorSQL.getPositionCalculationErrors(pdId,
				Status.SOLVED, 0, 0, null, null, null, null, null, null);
		assertNotNull(solved);
		assertEquals(1, solved.size());

		PositionCalculationErrorSQL.deleteErrors(Set.of(err.getId()));
		assertNull(PositionCalculationErrorSQL.getPositionCalculationErrors(pdId, null, 0, 0, null, null, null, null,
				null, null));
	}

}