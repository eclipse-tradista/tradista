package org.eclipse.tradista.ai.agent.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.ai.agent.model.AssetManagerAgent;
import org.eclipse.tradista.ai.agent.model.Mandate;
import org.eclipse.tradista.ai.agent.model.Mandate.RiskLevel;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.book.service.BookBusinessDelegate;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.currency.service.CurrencyBusinessDelegate;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.eclipse.tradista.core.pricing.service.PricerBusinessDelegate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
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

class AssetManagerAgentSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.addScripts("CALENDAR.sql", "LEGAL_ENTITY.sql", "CURRENCY.sql", "BOOK.sql", "QUOTE_SET.sql",
					"PRICING_PARAMETER.sql")
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql")).addScripts("AGENT.sql", "MANDATE.sql",
					"MANDATE_CURRENCY_ALLOCATION.sql", "MANDATE_PRODUCT_TYPE_ALLOCATION.sql", "ASSET_MANAGER_AGENT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private static Currency eur;
	private static Book book;
	private static PricingParameter pricingParameter;

	@BeforeAll
	static void setUpData() throws Exception {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		eur = TradistaTestUtil.createCurrency("Euro");
		CurrencySQL.saveCurrency(eur);

		book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO QUOTE_SET(NAME, PROCESSING_ORG_ID) VALUES ('QS1', " + po.getId() + ")",
				"INSERT INTO PRICING_PARAMETER(NAME, QUOTE_SET_ID, PROCESSING_ORG_ID) VALUES ('PP1', 1, " + po.getId()
						+ ")");
		pricingParameter = TradistaTestUtil.createPricingParameter(po);
		pricingParameter.setId(1L);
	}

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM ASSET_MANAGER_AGENT",
				"DELETE FROM AGENT", "DELETE FROM MANDATE_PRODUCT_TYPE_ALLOCATION",
				"DELETE FROM MANDATE_CURRENCY_ALLOCATION", "DELETE FROM MANDATE");
	}

	private static Mandate createAndSaveMandate(String name) {
		Instant now = Instant.now();
		Mandate mandate = Mandate.builder(name).acceptedRiskLevel(RiskLevel.LOW).creationTime(now).lastUpdateTime(now)
				.startDate(LocalDate.of(2026, 1, 1)).endDate(LocalDate.of(2026, 12, 31))
				.initialCashAmount(new BigDecimal("500000.00")).initialCashCurrency(eur).book(book).build();
		MandateSQL.saveMandate(mandate);
		return mandate;
	}

	@Test
	void testSaveAndGetAssetManagerAgentByName() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book));
				MockedConstruction<PricerBusinessDelegate> mockedPricerBd = mockConstruction(
						PricerBusinessDelegate.class,
						(mock, ctx) -> when(mock.getPricingParameterById(anyLong())).thenReturn(pricingParameter))) {

			Mandate mandate = createAndSaveMandate("MandateAMA");

			AssetManagerAgent agent = new AssetManagerAgent("AMA_One");
			agent.setOnlyInformative(false);
			agent.setStarted(true);
			agent.setMandate(mandate);
			agent.setPricingParameter(pricingParameter);

			long id = AssetManagerAgentSQL.saveAssetManagerAgent(agent);
			assertTrue(id > 0);

			AssetManagerAgent loaded = AssetManagerAgentSQL.getAssetManagerAgentByName("AMA_One");
			assertNotNull(loaded);
			assertEquals(id, loaded.getId());
			assertEquals("MandateAMA", loaded.getMandate().getName());
			assertEquals(1L, loaded.getPricingParameter().getId());
			assertNull(AssetManagerAgentSQL.getAssetManagerAgentByName("NonExistent"));
		}
	}

	@Test
	void testGetAllStartedAssetManagerAgents() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book));
				MockedConstruction<PricerBusinessDelegate> mockedPricerBd = mockConstruction(
						PricerBusinessDelegate.class,
						(mock, ctx) -> when(mock.getPricingParameterById(anyLong())).thenReturn(pricingParameter))) {

			assertNull(AssetManagerAgentSQL.getAllStartedAssetManagerAgents());

			Mandate mandate1 = createAndSaveMandate("MandateStarted");
			AssetManagerAgent startedAgent = new AssetManagerAgent("AMA_Started");
			startedAgent.setStarted(true);
			startedAgent.setMandate(mandate1);
			startedAgent.setPricingParameter(pricingParameter);
			AssetManagerAgentSQL.saveAssetManagerAgent(startedAgent);

			Mandate mandate2 = createAndSaveMandate("MandateStopped");
			AssetManagerAgent stoppedAgent = new AssetManagerAgent("AMA_Stopped");
			stoppedAgent.setStarted(false);
			stoppedAgent.setMandate(mandate2);
			stoppedAgent.setPricingParameter(pricingParameter);
			AssetManagerAgentSQL.saveAssetManagerAgent(stoppedAgent);

			Set<AssetManagerAgent> started = AssetManagerAgentSQL.getAllStartedAssetManagerAgents();
			assertNotNull(started);
			assertEquals(1, started.size());
			assertEquals("AMA_Started", started.iterator().next().getName());
		}
	}

	@Test
	void testUpdateAssetManagerAgent() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book));
				MockedConstruction<PricerBusinessDelegate> mockedPricerBd = mockConstruction(
						PricerBusinessDelegate.class,
						(mock, ctx) -> when(mock.getPricingParameterById(anyLong())).thenReturn(pricingParameter))) {

			Mandate mandate = createAndSaveMandate("MandateUpdate");

			AssetManagerAgent agent = new AssetManagerAgent("AMA_Update");
			agent.setStarted(true);
			agent.setMandate(mandate);
			agent.setPricingParameter(pricingParameter);
			AssetManagerAgentSQL.saveAssetManagerAgent(agent);

			AssetManagerAgent loaded = AssetManagerAgentSQL.getAssetManagerAgentByName("AMA_Update");
			loaded.setStarted(false);
			AssetManagerAgentSQL.saveAssetManagerAgent(loaded);

			assertNull(AssetManagerAgentSQL.getAllStartedAssetManagerAgents());
		}
	}

}