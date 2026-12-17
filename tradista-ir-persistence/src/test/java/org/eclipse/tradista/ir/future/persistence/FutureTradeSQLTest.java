package org.eclipse.tradista.ir.future.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daterule.model.DateRule;
import org.eclipse.tradista.core.daterule.service.DateRuleSQL;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
import org.eclipse.tradista.core.daycountconvention.persistence.DayCountConventionSQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.ir.future.model.Future;
import org.eclipse.tradista.ir.future.model.FutureContractSpecification;
import org.eclipse.tradista.ir.future.model.FutureTrade;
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

class FutureTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"EXCHANGE.sql", "CURRENCY.sql", "INDEX.sql", "DAY_COUNT_CONVENTION.sql", "DATE_RULE.sql",
			"DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql", "MONTH.sql", "FUTURE_CONTRACT_SPECIFICATION.sql",
			"PRODUCT.sql", "FUTURE.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql",
			"IRFORWARD_TRADE.sql", "FUTURE_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FUTURE_TRADE",
				"DELETE FROM IRFORWARD_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM FUTURE", "DELETE FROM PRODUCT", "DELETE FROM FUTURE_CONTRACT_SPECIFICATION",
				"DELETE FROM DATE_RULE", "DELETE FROM DAY_COUNT_CONVENTION", "DELETE FROM INDEX",
				"DELETE FROM EXCHANGE", "DELETE FROM CURRENCY");
	}

	private FutureTrade createAndSaveFutureTrade() throws Exception {
		Currency eur = TradistaTestUtil.createCurrency("Euro");
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("EUREX");
		exchange.setName("Eurex");
		exchange.setOtc(false);
		ExchangeSQL.saveExchange(exchange);

		Index index = new Index("EURIBOR");
		index.setPrefixed(false);
		IndexSQL.saveIndex(index);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		DayCountConvention dcc = DayCountConventionSQL.getAllDayCountConventions().iterator().next();

		DateRule dateRule = new DateRule("IMM");
		dateRule.setPosition("3rd");
		DateRuleSQL.saveDateRule(dateRule);

		FutureContractSpecification spec = new FutureContractSpecification("EURIBOR3M");
		spec.setCurrency(eur);
		spec.setExchange(exchange);
		spec.setReferenceRateIndex(index);
		spec.setReferenceRateIndexTenor(Tenor.THREE_MONTHS);
		spec.setDayCountConvention(dcc);
		spec.setNotional(new BigDecimal("1000000"));
		spec.setMaturityDatesDateRule(dateRule);
		FutureContractSpecificationSQL.saveFutureContractSpecification(spec);

		Future future = Future.builder("FEZ26", spec).maturityDate(LocalDate.of(2026, 12, 16)).build();
		FutureSQL.saveFuture(future);

		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = TradistaTestUtil.createCounterparty();
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);

		FutureTrade trade = FutureTrade.builder().build();
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 3, 1));
		trade.setSettlementDate(LocalDate.of(2026, 3, 1));
		trade.setMaturityDate(LocalDate.of(2026, 12, 16));
		trade.setAmount(new BigDecimal("98.50"));
		trade.setQuantity(new BigDecimal("10"));
		trade.setProduct(future);
		trade.setCurrency(eur);
		trade.setCounterparty(cpty);
		trade.setBook(book);
		FutureTradeSQL.saveFutureTrade(trade);
		return trade;
	}

	@Test
	void testSaveAndGetById() throws Exception {
		FutureTrade trade = createAndSaveFutureTrade();
		assertTrue(trade.getId() > 0);

		FutureTrade loaded = FutureTradeSQL.getTradeById(trade.getId());
		assertNotNull(loaded);
		assertEquals(0, new BigDecimal("10").compareTo(loaded.getQuantity()));
		assertEquals("FEZ26", loaded.getProduct().getSymbol());
	}

	@Test
	void testGetFutureTradesBeforeTradeDateByFutureAndBookIds() throws Exception {
		FutureTrade trade = createAndSaveFutureTrade();

		List<FutureTrade> beforeDate = FutureTradeSQL.getFutureTradesBeforeTradeDateByFutureAndBookIds(
				LocalDate.of(2026, 3, 15), trade.getProduct().getId(), trade.getBook().getId());
		assertNotNull(beforeDate);
		assertEquals(1, beforeDate.size());
	}

	@Test
	void testUpdateFutureTrade() throws Exception {
		FutureTrade trade = createAndSaveFutureTrade();
		FutureTrade loaded = FutureTradeSQL.getTradeById(trade.getId());
		loaded.setQuantity(new BigDecimal("25"));
		FutureTradeSQL.saveFutureTrade(loaded);

		assertEquals(0, new BigDecimal("25").compareTo(FutureTradeSQL.getTradeById(trade.getId()).getQuantity()));
	}

}