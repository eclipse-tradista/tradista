package org.eclipse.tradista.security.equityoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daterule.model.DateRule;
import org.eclipse.tradista.core.daterule.service.DateRuleSQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.trade.model.OptionTrade;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
import org.eclipse.tradista.security.equity.model.Equity;
import org.eclipse.tradista.security.equity.model.EquityTrade;
import org.eclipse.tradista.security.equity.persistence.EquitySQL;
import org.eclipse.tradista.security.equityoption.model.EquityOption;
import org.eclipse.tradista.security.equityoption.model.EquityOptionContractSpecification;
import org.eclipse.tradista.security.equityoption.model.EquityOptionTrade;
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

class EquityOptionTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "EQUITY.sql",
			"DATE_RULE.sql", "DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql", "MONTH.sql",
			"EQUITY_OPTION_CONTRACT_SPECIFICATION.sql", "EQUITY_OPTION.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"TRADE.sql", "EQUITY_TRADE.sql", "VANILLA_OPTION_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Currency eur;
	private LegalEntity cpty;
	private Book book;
	private Equity equity;
	private EquityOption option;
	private LocalDate maturity;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM VANILLA_OPTION_TRADE",
				"DELETE FROM EQUITY_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM EQUITY_OPTION",
				"DELETE FROM EQUITY_OPTION_CONTRACT_SPECIFICATION", "DELETE FROM MONTH",
				"DELETE FROM DATE_RULE_SUB_DATE_RULE", "DELETE FROM DATE_RULE_CALENDAR", "DELETE FROM DATE_RULE",
				"DELETE FROM EQUITY", "DELETE FROM SECURITY", "DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM EXCHANGE", "DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY",
				"DELETE FROM CALENDAR");
		Calendar cal = new Calendar("EOT_CAL");
		cal.setName("EOT Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity po = new LegalEntity("PO_EOT");
		po.setLongName("Processing Org EOT");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		cpty = new LegalEntity("CPTY_EOT");
		cpty.setLongName("Counterparty EOT");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		book = new Book("BOOK_EOT", po);
		BookSQL.saveBook(book);

		equity = Equity.builder(exchange, "FR0000120271").build();
		equity.setIssuer(cpty);
		equity.setCurrency(eur);
		equity.setIssueDate(LocalDate.of(2020, 1, 1));
		equity.setIssuePrice(new BigDecimal("50.00"));
		equity.setTradingSize(1L);
		equity.setTotalIssued(1000000L);
		equity.setPayDividend(false);
		equity.setActiveFrom(LocalDate.of(2020, 1, 1));
		equity.setActiveTo(LocalDate.of(2040, 1, 1));
		EquitySQL.saveEquity(equity);

		DateRule dr = new DateRule("EOT_DR");
		dr.setSequence(false);
		dr.setPosition("3rd");
		DateRuleSQL.saveDateRule(dr);

		EquityOptionContractSpecification spec = new EquityOptionContractSpecification("PAR_EOT_SPEC");
		spec.setStyle(VanillaOptionTrade.Style.EUROPEAN);
		spec.setQuantity(new BigDecimal("100"));
		spec.setSettlementType(OptionTrade.SettlementType.PHYSICAL);
		spec.setSettlementDateOffset((short) 2);
		spec.setMaturityDatesDateRule(dr);
		spec.setMultiplier(new BigDecimal("100"));
		spec.setPremiumCurrency(eur);
		spec.setExchange(exchange);
		EquityOptionContractSpecificationSQL.saveEquityOptionContractSpecification(spec);

		maturity = LocalDate.of(2027, 6, 18);
		option = EquityOption.builder("EOT_CALL", OptionTrade.Type.CALL, new BigDecimal("60.00"), maturity, spec)
				.underlying(equity).build();
		EquityOptionSQL.saveEquityOption(option);
	}

	private EquityOptionTrade createSampleTrade(BigDecimal quantity) {
		EquityTrade underlying = EquityTrade.of(equity);
		underlying.setBuySell(true);
		underlying.setAmount(new BigDecimal("60.00"));
		underlying.setQuantity(new BigDecimal("100"));
		underlying.setCounterparty(cpty);
		underlying.setBook(book);

		EquityOptionTrade trade = EquityOptionTrade.of(option);
		trade.setBuySell(true);
		trade.setTradeDate(LocalDate.of(2026, 4, 1));
		trade.setSettlementDate(LocalDate.of(2026, 4, 3));
		trade.setAmount(new BigDecimal("5.25"));
		trade.setCurrency(eur);
		trade.setCounterparty(cpty);
		trade.setBook(book);
		trade.setStyle(VanillaOptionTrade.Style.EUROPEAN);
		trade.setType(OptionTrade.Type.CALL);
		trade.setStrike(new BigDecimal("60.00"));
		trade.setMaturityDate(maturity);
		trade.setSettlementType(OptionTrade.SettlementType.PHYSICAL);
		trade.setSettlementDateOffset(2);
		trade.setQuantity(quantity);
		trade.setUnderlying(underlying);
		return trade;
	}

	@Test
	void testSaveAndGetById() {
		long tradeId = EquityOptionTradeSQL.saveEquityOptionTrade(createSampleTrade(new BigDecimal("10")));
		assertTrue(tradeId > 0);

		EquityOptionTrade loaded = EquityOptionTradeSQL.getTradeById(tradeId);
		assertNotNull(loaded);
		assertEquals(0, new BigDecimal("10").compareTo(loaded.getQuantity()));
		assertNotNull(loaded.getUnderlying());
	}

	@Test
	void testUpdate() {
		long tradeId = EquityOptionTradeSQL.saveEquityOptionTrade(createSampleTrade(new BigDecimal("10")));

		EquityOptionTrade loaded = EquityOptionTradeSQL.getTradeById(tradeId);
		loaded.setQuantity(new BigDecimal("20"));
		EquityOptionTradeSQL.saveEquityOptionTrade(loaded);

		EquityOptionTrade updated = EquityOptionTradeSQL.getTradeById(tradeId);
		assertNotNull(updated);
		assertEquals(0, new BigDecimal("20").compareTo(updated.getQuantity()));
	}

	@Test
	void testGetBeforeTradeDate() {
		EquityOptionTradeSQL.saveEquityOptionTrade(createSampleTrade(new BigDecimal("10")));

		List<EquityOptionTrade> before = EquityOptionTradeSQL
				.getEquityOptionTradesBeforeTradeDateByEquityOptionAndBookIds(LocalDate.of(2026, 4, 10), option.getId(),
						book.getId());
		assertNotNull(before);
		assertEquals(1, before.size());
	}

}