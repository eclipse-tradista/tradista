package org.eclipse.tradista.ir.irswapoption.persistence;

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
import org.eclipse.tradista.core.trade.model.OptionTrade;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
import org.eclipse.tradista.ir.irswap.model.SingleCurrencyIRSwapTrade;
import org.eclipse.tradista.ir.irswapoption.model.IRSwapOptionTrade;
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

class IRSwapOptionTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"EXCHANGE.sql", "PRODUCT.sql", "CURRENCY.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"INDEX.sql", "DAY_COUNT_CONVENTION.sql", "TRADE.sql", "IRSWAP_TRADE.sql", "CCYSWAP_TRADE.sql",
			"VANILLA_OPTION_TRADE.sql", "IRSWAP_OPTION_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			}).cleanBeforeEach();

	private IRSwapOptionTrade createAndSaveIRSwapOptionTrade() throws Exception {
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

		SingleCurrencyIRSwapTrade underlying = SingleCurrencyIRSwapTrade.builder().buySell(true)
				.amount(new BigDecimal("10000000")).currency(eur).counterparty(cpty).book(book)
				.interestsToPayFixed(true).paymentFixedInterestRate(new BigDecimal("0.025"))
				.paymentFrequency(Tenor.ONE_YEAR).receptionFrequency(Tenor.SIX_MONTHS)
				.receptionReferenceRateIndex(index).receptionReferenceRateIndexTenor(Tenor.SIX_MONTHS)
				.paymentDayCountConvention(dcc).receptionDayCountConvention(dcc)
				.paymentInterestPayment(InterestPayment.END_OF_PERIOD)
				.receptionInterestPayment(InterestPayment.END_OF_PERIOD)
				.receptionInterestFixing(InterestPayment.BEGINNING_OF_PERIOD).maturityTenor(Tenor.TWO_YEARS).build();

		IRSwapOptionTrade option = IRSwapOptionTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 7, 1))
				.settlementDate(LocalDate.of(2026, 7, 3)).maturityDate(LocalDate.of(2027, 7, 3))
				.amount(new BigDecimal("25000")).currency(eur).counterparty(cpty).book(book)
				.style(VanillaOptionTrade.Style.EUROPEAN).type(OptionTrade.Type.CALL).strike(new BigDecimal("0.025"))
				.settlementType(OptionTrade.SettlementType.CASH).settlementDateOffset(2)
				.cashSettlementAmount(new BigDecimal("15000")).alternativeCashSettlementReferenceRateIndex(index)
				.alternativeCashSettlementReferenceRateIndexTenor(Tenor.SIX_MONTHS).underlying(underlying).build();
		IRSwapOptionTradeSQL.saveIRSwapOptionTrade(option);
		return option;
	}

	@Test
	void testSaveAndGetById() throws Exception {
		IRSwapOptionTrade option = createAndSaveIRSwapOptionTrade();
		assertTrue(option.getId() > 0);

		IRSwapOptionTrade loaded = IRSwapOptionTradeSQL.getTradeById(option.getId());
		assertNotNull(loaded);
		assertEquals(VanillaOptionTrade.Style.EUROPEAN, loaded.getStyle());
		assertEquals(OptionTrade.Type.CALL, loaded.getType());
		assertEquals(0, new BigDecimal("15000").compareTo(loaded.getCashSettlementAmount()));
		assertNotNull(loaded.getUnderlying());
		assertEquals(Tenor.TWO_YEARS, loaded.getUnderlying().getMaturityTenor());
	}

	@Test
	void testUpdateIRSwapOptionTrade() throws Exception {
		IRSwapOptionTrade option = createAndSaveIRSwapOptionTrade();
		IRSwapOptionTrade loaded = IRSwapOptionTradeSQL.getTradeById(option.getId());
		loaded.setCashSettlementAmount(new BigDecimal("18000"));
		IRSwapOptionTradeSQL.saveIRSwapOptionTrade(loaded);

		assertEquals(0, new BigDecimal("18000")
				.compareTo(IRSwapOptionTradeSQL.getTradeById(option.getId()).getCashSettlementAmount()));
	}

}