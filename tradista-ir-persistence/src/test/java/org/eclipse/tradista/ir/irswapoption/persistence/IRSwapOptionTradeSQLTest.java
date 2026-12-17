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
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM IRSWAP_OPTION_TRADE",
				"DELETE FROM VANILLA_OPTION_TRADE", "DELETE FROM CCYSWAP_TRADE", "DELETE FROM IRSWAP_TRADE",
				"DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY", "DELETE FROM DAY_COUNT_CONVENTION",
				"DELETE FROM INDEX", "DELETE FROM CURRENCY");
	}

	private IRSwapOptionTrade createAndSaveIRSwapOptionTrade() throws Exception {
		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		CurrencySQL.saveCurrency(eur);

		LegalEntity po = new LegalEntity("PO");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = new LegalEntity("CPTY");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = new Book("SWAPTION_BOOK", po);
		BookSQL.saveBook(book);

		Index index = new Index("EURIBOR");
		index.setPrefixed(false);
		IndexSQL.saveIndex(index);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		DayCountConvention dcc = DayCountConventionSQL.getAllDayCountConventions().iterator().next();

		SingleCurrencyIRSwapTrade underlying = SingleCurrencyIRSwapTrade.builder().build();
		underlying.setBuySell(true);
		underlying.setAmount(new BigDecimal("10000000"));
		underlying.setCurrency(eur);
		underlying.setCounterparty(cpty);
		underlying.setBook(book);
		underlying.setInterestsToPayFixed(true);
		underlying.setPaymentFixedInterestRate(new BigDecimal("0.025"));
		underlying.setPaymentFrequency(Tenor.ONE_YEAR);
		underlying.setReceptionFrequency(Tenor.SIX_MONTHS);
		underlying.setReceptionReferenceRateIndex(index);
		underlying.setReceptionReferenceRateIndexTenor(Tenor.SIX_MONTHS);
		underlying.setPaymentDayCountConvention(dcc);
		underlying.setReceptionDayCountConvention(dcc);
		underlying.setPaymentInterestPayment(InterestPayment.END_OF_PERIOD);
		underlying.setReceptionInterestPayment(InterestPayment.END_OF_PERIOD);
		underlying.setReceptionInterestFixing(InterestPayment.BEGINNING_OF_PERIOD);
		underlying.setMaturityTenor(Tenor.TWO_YEARS);

		IRSwapOptionTrade option = IRSwapOptionTrade.builder().build();
		option.setBuySell(true);
		option.setTradeDate(LocalDate.of(2026, 7, 1));
		option.setSettlementDate(LocalDate.of(2026, 7, 3));
		option.setMaturityDate(LocalDate.of(2027, 7, 3));
		option.setAmount(new BigDecimal("25000"));
		option.setCurrency(eur);
		option.setCounterparty(cpty);
		option.setBook(book);
		option.setStyle(VanillaOptionTrade.Style.EUROPEAN);
		option.setType(OptionTrade.Type.CALL);
		option.setStrike(new BigDecimal("0.025"));
		option.setSettlementType(OptionTrade.SettlementType.CASH);
		option.setSettlementDateOffset(2);
		option.setCashSettlementAmount(new BigDecimal("15000"));
		option.setAlternativeCashSettlementReferenceRateIndex(index);
		option.setAlternativeCashSettlementReferenceRateIndexTenor(Tenor.SIX_MONTHS);
		option.setUnderlying(underlying);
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