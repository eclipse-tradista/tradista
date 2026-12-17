package org.eclipse.tradista.commercial.commercial.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.tradista.commercial.commercial.model.CommercialTrade;
import org.eclipse.tradista.commercial.commercial.model.CommercialTrade.CommercialCashFlow;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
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

class CommercialTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "WEEK_END.sql", "HOLIDAY.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "PRODUCT.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"TRADE.sql", "COMMERCIAL_TRADE.sql", "COMMERCIAL_CASHFLOW.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM COMMERCIAL_CASHFLOW",
				"DELETE FROM COMMERCIAL_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM CURRENCY");
	}

	private CommercialTrade createSampleTrade() {
		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setId(CurrencySQL.saveCurrency(eur));

		LegalEntity po = new LegalEntity("PO_COMM");
		po.setLongName("Processing Org");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		LegalEntity cpty = new LegalEntity("CPTY_COMM");
		cpty.setLongName("Counterparty");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		cpty.setId(LegalEntitySQL.saveLegalEntity(cpty));

		Book book = new Book("BOOK_COMM", po);
		book.setId(BookSQL.saveBook(book));

		CommercialCashFlow cf1 = new CommercialCashFlow();
		cf1.setSettlementDate(LocalDate.of(2026, 6, 15));
		cf1.setAmount(new BigDecimal("1000.00"));

		return CommercialTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 6, 15)).amount(new BigDecimal("1000.00")).currency(eur)
				.counterparty(cpty).book(book).documentReference("INV-2026-001").items(List.of(cf1)).build();
	}

	@Test
	void testSaveAndGetCommercialTradeById() throws Exception {
		long id = CommercialTradeSQL.saveTrade(createSampleTrade());
		assertTrue(id > 0);

		CommercialTrade loaded = CommercialTradeSQL.getTradeById(id);
		assertNotNull(loaded);
		assertEquals("INV-2026-001", loaded.getDocumentReference());
		assertEquals(1, loaded.getItems().size());
		assertEquals(0, new BigDecimal("1000.00").compareTo(loaded.getItems().get(0).getAmount()));
	}

	@Test
	void testUpdateCommercialTrade() throws Exception {
		long id = CommercialTradeSQL.saveTrade(createSampleTrade());
		CommercialTrade loaded = CommercialTradeSQL.getTradeById(id);

		CommercialCashFlow cf2 = new CommercialCashFlow();
		cf2.setSettlementDate(LocalDate.of(2026, 7, 15));
		cf2.setAmount(new BigDecimal("500.00"));
		loaded.setDocumentReference("INV-2026-002");
		loaded.setItems(List.of(loaded.getItems().get(0), cf2));
		CommercialTradeSQL.saveTrade(loaded);

		CommercialTrade updated = CommercialTradeSQL.getTradeById(id);
		assertEquals("INV-2026-002", updated.getDocumentReference());
		assertEquals(2, updated.getItems().size());
	}

	@Test
	void testGetCommercialTradeByIdNotFound() {
		assertNull(CommercialTradeSQL.getTradeById(-1L));
	}

}