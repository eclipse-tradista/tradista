package org.eclipse.tradista.ir.future.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.util.Set;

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
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.ir.future.model.FutureContractSpecification;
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

class FutureContractSpecificationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"EXCHANGE.sql", "CURRENCY.sql", "INDEX.sql", "DAY_COUNT_CONVENTION.sql", "DATE_RULE.sql",
			"DATE_RULE_CALENDAR.sql", "DATE_RULE_SUB_DATE_RULE.sql", "MONTH.sql", "FUTURE_CONTRACT_SPECIFICATION.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FUTURE_CONTRACT_SPECIFICATION",
				"DELETE FROM DATE_RULE", "DELETE FROM DAY_COUNT_CONVENTION", "DELETE FROM INDEX",
				"DELETE FROM EXCHANGE", "DELETE FROM CURRENCY");
	}

	private FutureContractSpecification createAndSaveSpec(String name) throws Exception {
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

		FutureContractSpecification spec = new FutureContractSpecification(name);
		spec.setCurrency(eur);
		spec.setExchange(exchange);
		spec.setReferenceRateIndex(index);
		spec.setReferenceRateIndexTenor(Tenor.THREE_MONTHS);
		spec.setDayCountConvention(dcc);
		spec.setNotional(new BigDecimal("1000000"));
		spec.setMaturityDatesDateRule(dateRule);
		FutureContractSpecificationSQL.saveFutureContractSpecification(spec);
		return spec;
	}

	@Test
	void testSaveAndGetById() throws Exception {
		FutureContractSpecification spec = createAndSaveSpec("EURIBOR3M");
		assertTrue(spec.getId() > 0);

		FutureContractSpecification byId = FutureContractSpecificationSQL
				.getFutureContractSpecificationById(spec.getId());
		assertNotNull(byId);
		assertEquals("EURIBOR3M", byId.getName());
		assertEquals(0, new BigDecimal("1000000").compareTo(byId.getNotional()));
		assertEquals(Tenor.THREE_MONTHS, byId.getReferenceRateIndexTenor());
	}

	@Test
	void testGetByName() throws Exception {
		FutureContractSpecification spec = createAndSaveSpec("EURIBOR3M");

		FutureContractSpecification byName = FutureContractSpecificationSQL
				.getFutureContractSpecificationByName("EURIBOR3M");
		assertNotNull(byName);
		assertEquals(spec.getId(), byName.getId());
	}

	@Test
	void testGetAllFutureContractSpecifications() throws Exception {
		createAndSaveSpec("EURIBOR3M");

		Set<FutureContractSpecification> all = FutureContractSpecificationSQL.getAllFutureContractSpecifications();
		assertEquals(1, all.size());
	}

	@Test
	void testUpdateFutureContractSpecification() throws Exception {
		FutureContractSpecification spec = createAndSaveSpec("EURIBOR3M");
		FutureContractSpecification loaded = FutureContractSpecificationSQL
				.getFutureContractSpecificationById(spec.getId());
		loaded.setNotional(new BigDecimal("2000000"));
		FutureContractSpecificationSQL.saveFutureContractSpecification(loaded);

		FutureContractSpecification updated = FutureContractSpecificationSQL
				.getFutureContractSpecificationById(spec.getId());
		assertEquals(0, new BigDecimal("2000000").compareTo(updated.getNotional()));
	}

}