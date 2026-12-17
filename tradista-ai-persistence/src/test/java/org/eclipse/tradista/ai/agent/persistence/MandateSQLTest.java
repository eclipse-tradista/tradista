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
import java.util.Map;

import org.eclipse.tradista.ai.agent.model.Mandate;
import org.eclipse.tradista.ai.agent.model.Mandate.Allocation;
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

class MandateSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.create()
			.addScripts("CALENDAR.sql", "LEGAL_ENTITY.sql", "CURRENCY.sql", "BOOK.sql")
			.withSqlDir(Path.of("..", "tradista-ai-db-setup", "sql"))
			.addScripts("MANDATE.sql", "MANDATE_CURRENCY_ALLOCATION.sql", "MANDATE_PRODUCT_TYPE_ALLOCATION.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private static Currency eur;
	private static Book book;

	@BeforeAll
	static void setUpData() {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		eur = TradistaTestUtil.createCurrency("Euro");
		CurrencySQL.saveCurrency(eur);

		book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);
	}

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM MANDATE_PRODUCT_TYPE_ALLOCATION",
				"DELETE FROM MANDATE_CURRENCY_ALLOCATION", "DELETE FROM MANDATE");
	}

	private static Mandate buildSampleMandate(String name) {
		Instant now = Instant.now();
		Mandate mandate = Mandate.builder(name).acceptedRiskLevel(RiskLevel.AVERAGE).creationTime(now)
				.lastUpdateTime(now).startDate(LocalDate.of(2026, 1, 1)).endDate(LocalDate.of(2026, 12, 31))
				.initialCashAmount(new BigDecimal("1000000.00")).initialCashCurrency(eur).book(book).build();

		Allocation productAlloc = mandate.new Allocation();
		productAlloc.setMinAllocation((short) 10);
		productAlloc.setMaxAllocation((short) 60);
		mandate.setProductTypeAllocations(Map.of("FX", productAlloc));

		Allocation currencyAlloc = mandate.new Allocation();
		currencyAlloc.setMinAllocation((short) 20);
		currencyAlloc.setMaxAllocation((short) 80);
		mandate.setCurrencyAllocations(Map.of("EUR", currencyAlloc));
		return mandate;
	}

	@Test
	void testSaveAndGetMandateById() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book))) {

			Mandate mandate = buildSampleMandate("MandateOne");
			long id = MandateSQL.saveMandate(mandate);
			assertTrue(id > 0);

			Mandate byId = MandateSQL.getMandateById(id);
			assertNotNull(byId);
			assertEquals("MandateOne", byId.getName());
			assertEquals(RiskLevel.AVERAGE, byId.getAcceptedRiskLevel());
			assertEquals(1, byId.getProductTypeAllocations().size());
			assertEquals(1, byId.getCurrencyAllocations().size());
			assertNull(MandateSQL.getMandateById(999999L));
		}
	}

	@Test
	void testGetMandateByName() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book))) {

			Mandate mandate = buildSampleMandate("MandateByName");
			long id = MandateSQL.saveMandate(mandate);

			Mandate byName = MandateSQL.getMandateByName("MandateByName");
			assertNotNull(byName);
			assertEquals(id, byName.getId());
			assertNull(MandateSQL.getMandateByName("NonExistent"));
		}
	}

	@Test
	void testUpdateMandate() {
		try (MockedConstruction<CurrencyBusinessDelegate> mockedCurrencyBd = mockConstruction(
				CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyByIsoCode(anyString())).thenReturn(eur));
				MockedConstruction<BookBusinessDelegate> mockedBookBd = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(anyLong())).thenReturn(book))) {

			Mandate mandate = buildSampleMandate("MandateUpdate");
			long id = MandateSQL.saveMandate(mandate);

			Mandate byId = MandateSQL.getMandateById(id);
			Allocation updatedAlloc = byId.new Allocation();
			updatedAlloc.setMinAllocation((short) 10);
			updatedAlloc.setMaxAllocation((short) 70);
			byId = byId.toBuilder().acceptedRiskLevel(RiskLevel.HIGH).build();
			byId.setProductTypeAllocations(Map.of("FX", updatedAlloc));
			MandateSQL.saveMandate(byId);

			Mandate updated = MandateSQL.getMandateById(id);
			assertEquals(RiskLevel.HIGH, updated.getAcceptedRiskLevel());
			assertEquals((short) 70, updated.getProductTypeAllocations().get("FX").getMaxAllocation());
		}
	}

}