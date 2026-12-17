package org.eclipse.tradista.ir.irswap.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
import org.eclipse.tradista.core.daycountconvention.persistence.DayCountConventionSQL;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.interestpayment.model.InterestPayment;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.ir.irswap.model.SingleCurrencyIRSwapTrade;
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

class IRSwapTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"EXCHANGE.sql", "PRODUCT.sql", "CURRENCY.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"INDEX.sql", "DAY_COUNT_CONVENTION.sql", "TRADE.sql", "IRSWAP_TRADE.sql", "CCYSWAP_TRADE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM CCYSWAP_TRADE",
				"DELETE FROM IRSWAP_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM DAY_COUNT_CONVENTION", "DELETE FROM INDEX", "DELETE FROM CURRENCY");
	}

	private SingleCurrencyIRSwapTrade createAndSaveIRSwapTrade() throws Exception {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		CurrencySQL.saveCurrency(eur);

		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = TradistaTestUtil.createCounterparty();
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);

		Index index = new Index("EURIBOR");
		index.setPrefixed(false);
		IndexSQL.saveIndex(index);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		DayCountConvention dcc = DayCountConventionSQL.getAllDayCountConventions().iterator().next();

		SingleCurrencyIRSwapTrade trade = SingleCurrencyIRSwapTrade.builder().build();
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 5, 1));
		trade.setSettlementDate(LocalDate.of(2026, 5, 3));
		trade.setMaturityDate(LocalDate.of(2031, 5, 3));
		trade.setMaturityTenor(Tenor.TWO_YEARS);
		trade.setAmount(new BigDecimal("10000000"));
		trade.setCurrency(eur);
		trade.setCounterparty(cpty);
		trade.setBook(book);
		trade.setInterestsToPayFixed(true);
		trade.setPaymentFixedInterestRate(new BigDecimal("0.03"));
		trade.setPaymentFrequency(Tenor.ONE_YEAR);
		trade.setReceptionFrequency(Tenor.SIX_MONTHS);
		trade.setReceptionReferenceRateIndex(index);
		trade.setReceptionReferenceRateIndexTenor(Tenor.SIX_MONTHS);
		trade.setPaymentDayCountConvention(dcc);
		trade.setReceptionDayCountConvention(dcc);
		trade.setPaymentInterestPayment(InterestPayment.END_OF_PERIOD);
		trade.setReceptionInterestPayment(InterestPayment.END_OF_PERIOD);
		trade.setReceptionInterestFixing(InterestPayment.BEGINNING_OF_PERIOD);
		IRSwapTradeSQL.saveIRSwapTrade(trade);
		return trade;
	}

	@Test
	void testSaveAndGetById() throws Exception {
		SingleCurrencyIRSwapTrade trade = createAndSaveIRSwapTrade();
		assertTrue(trade.getId() > 0);

		SingleCurrencyIRSwapTrade loaded = IRSwapTradeSQL.getTradeById(trade.getId(), false);
		assertNotNull(loaded);
		assertTrue(loaded.isInterestsToPayFixed());
		assertEquals(0, new BigDecimal("0.03").compareTo(loaded.getPaymentFixedInterestRate()));
		assertEquals(Tenor.TWO_YEARS, loaded.getMaturityTenor());
	}

	@Test
	void testUpdateIRSwapTrade() throws Exception {
		SingleCurrencyIRSwapTrade trade = createAndSaveIRSwapTrade();
		SingleCurrencyIRSwapTrade loaded = IRSwapTradeSQL.getTradeById(trade.getId(), false);
		loaded.setPaymentFixedInterestRate(new BigDecimal("0.035"));
		IRSwapTradeSQL.saveIRSwapTrade(loaded);

		assertEquals(0, new BigDecimal("0.035")
				.compareTo(IRSwapTradeSQL.getTradeById(trade.getId(), false).getPaymentFixedInterestRate()));
	}

}