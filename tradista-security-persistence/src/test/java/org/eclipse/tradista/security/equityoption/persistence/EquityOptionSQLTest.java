package org.eclipse.tradista.security.equityoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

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
import org.eclipse.tradista.security.equity.persistence.EquitySQL;
import org.eclipse.tradista.security.equityoption.model.EquityOption;
import org.eclipse.tradista.security.equityoption.model.EquityOptionContractSpecification;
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

class EquityOptionSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "EQUITY.sql",
			"DATE_RULE.sql", "DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql", "MONTH.sql",
			"EQUITY_OPTION_CONTRACT_SPECIFICATION.sql", "EQUITY_OPTION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Equity equity;
	private EquityOptionContractSpecification spec;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM EQUITY_OPTION",
				"DELETE FROM EQUITY_OPTION_CONTRACT_SPECIFICATION", "DELETE FROM MONTH",
				"DELETE FROM DATE_RULE_SUB_DATE_RULE", "DELETE FROM DATE_RULE_CALENDAR", "DELETE FROM DATE_RULE",
				"DELETE FROM EQUITY", "DELETE FROM SECURITY", "DELETE FROM PRODUCT", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM EXCHANGE", "DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY",
				"DELETE FROM CALENDAR");
		Calendar cal = new Calendar("EO_CAL");
		cal.setName("EO Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		Exchange exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		LegalEntity issuer = new LegalEntity("EO_ISSUER");
		issuer.setLongName("EO Issuer");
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

		DateRule dr = new DateRule("EO_DR");
		dr.setSequence(false);
		dr.setPosition("3rd");
		DateRuleSQL.saveDateRule(dr);

		spec = new EquityOptionContractSpecification("PAR_SPEC");
		spec.setStyle(VanillaOptionTrade.Style.EUROPEAN);
		spec.setQuantity(new BigDecimal("100"));
		spec.setSettlementType(OptionTrade.SettlementType.CASH);
		spec.setSettlementDateOffset((short) 2);
		spec.setMaturityDatesDateRule(dr);
		spec.setMultiplier(new BigDecimal("100"));
		spec.setPremiumCurrency(eur);
		spec.setExchange(exchange);
		EquityOptionContractSpecificationSQL.saveEquityOptionContractSpecification(spec);
	}

	private EquityOption createSampleOption(String code, LocalDate maturity) {
		return EquityOption.builder(code, OptionTrade.Type.CALL, new BigDecimal("60.00"), maturity, spec)
				.underlying(equity).build();
	}

	@Test
	void testSaveAndGetById() {
		long id = EquityOptionSQL.saveEquityOption(createSampleOption("EO_CALL_60", LocalDate.of(2027, 6, 18)));
		assertTrue(id > 0);

		EquityOption loaded = EquityOptionSQL.getEquityOptionById(id);
		assertNotNull(loaded);
		assertEquals("EO_CALL_60", loaded.getCode());
		assertEquals(OptionTrade.Type.CALL, loaded.getType());
	}

	@Test
	void testGetAllAndByCode() {
		EquityOptionSQL.saveEquityOption(createSampleOption("EO_CALL_61", LocalDate.of(2027, 6, 18)));

		Set<EquityOption> all = EquityOptionSQL.getAllEquityOptions();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<EquityOption> byCode = EquityOptionSQL.getEquityOptionsByCode("EO_CALL_61");
		assertNotNull(byCode);
		assertEquals(1, byCode.size());
	}

	@Test
	void testGetByCodeTypeStrikeMaturityAndSpec() {
		LocalDate maturity = LocalDate.of(2027, 6, 18);
		EquityOptionSQL.saveEquityOption(createSampleOption("EO_CALL_62", maturity));

		EquityOption found = EquityOptionSQL.getEquityOptionByCodeTypeStrikeMaturityDateAndContractSpecificationName(
				"EO_CALL_62", OptionTrade.Type.CALL, new BigDecimal("60.00"), maturity, "PAR_SPEC");
		assertNotNull(found);
		assertEquals("EO_CALL_62", found.getCode());
	}

}