package org.eclipse.tradista.security.equityoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.util.Set;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daterule.model.DateRule;
import org.eclipse.tradista.core.daterule.service.DateRuleSQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.trade.model.OptionTrade;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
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

class EquityOptionContractSpecificationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "DATE_RULE.sql", "DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql",
			"MONTH.sql", "EQUITY_OPTION_CONTRACT_SPECIFICATION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Currency eur;
	private Exchange exchange;
	private DateRule dr;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM EQUITY_OPTION_CONTRACT_SPECIFICATION",
				"DELETE FROM MONTH", "DELETE FROM DATE_RULE_SUB_DATE_RULE", "DELETE FROM DATE_RULE_CALENDAR",
				"DELETE FROM DATE_RULE", "DELETE FROM EXCHANGE", "DELETE FROM CURRENCY", "DELETE FROM WEEK_END",
				"DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("EOCS_CAL");
		cal.setName("EOCS Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = TradistaTestUtil.createCurrency("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		dr = new DateRule("EOCS_DR");
		dr.setSequence(false);
		dr.setPosition("3rd");
		DateRuleSQL.saveDateRule(dr);
	}

	private EquityOptionContractSpecification createSampleSpec(String name) {
		EquityOptionContractSpecification spec = new EquityOptionContractSpecification(name);
		spec.setStyle(VanillaOptionTrade.Style.AMERICAN);
		spec.setQuantity(new BigDecimal("100"));
		spec.setSettlementType(OptionTrade.SettlementType.PHYSICAL);
		spec.setSettlementDateOffset((short) 2);
		spec.setMaturityDatesDateRule(dr);
		spec.setMultiplier(new BigDecimal("100"));
		spec.setPremiumCurrency(eur);
		spec.setExchange(exchange);
		return spec;
	}

	@Test
	void testSaveAndGetById() {
		long id = EquityOptionContractSpecificationSQL
				.saveEquityOptionContractSpecification(createSampleSpec("PAR_EQ_OPT"));
		assertTrue(id > 0);

		EquityOptionContractSpecification loaded = EquityOptionContractSpecificationSQL
				.getEquityOptionContractSpecificationById(id);
		assertNotNull(loaded);
		assertEquals("PAR_EQ_OPT", loaded.getName());
		assertEquals(VanillaOptionTrade.Style.AMERICAN, loaded.getStyle());
	}

	@Test
	void testUpdateAndGetByName() {
		long id = EquityOptionContractSpecificationSQL
				.saveEquityOptionContractSpecification(createSampleSpec("PAR_EQ_OPT_UPD"));

		EquityOptionContractSpecification loaded = EquityOptionContractSpecificationSQL
				.getEquityOptionContractSpecificationById(id);
		loaded.setMultiplier(new BigDecimal("200"));
		EquityOptionContractSpecificationSQL.saveEquityOptionContractSpecification(loaded);

		EquityOptionContractSpecification byName = EquityOptionContractSpecificationSQL
				.getEquityOptionContractSpecificationByName("PAR_EQ_OPT_UPD");
		assertNotNull(byName);
		assertEquals(0, new BigDecimal("200").compareTo(byName.getMultiplier()));
	}

	@Test
	void testGetAll() {
		EquityOptionContractSpecificationSQL.saveEquityOptionContractSpecification(createSampleSpec("PAR_EQ_OPT_ALL"));

		Set<EquityOptionContractSpecification> all = EquityOptionContractSpecificationSQL
				.getAllEquityOptionContractSpecifications();
		assertNotNull(all);
		assertEquals(1, all.size());
	}

}