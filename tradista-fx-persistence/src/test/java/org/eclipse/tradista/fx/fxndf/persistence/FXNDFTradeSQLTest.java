package org.eclipse.tradista.fx.fxndf.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.fx.fxndf.model.FXNDFTrade;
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

class FXNDFTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("CALENDAR.sql", "WEEK_END.sql", "HOLIDAY.sql", "CURRENCY.sql", "EXCHANGE.sql", "PRODUCT.sql",
					"LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "FXNDF_TRADE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FXNDF_TRADE", "DELETE FROM TRADE",
				"DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY", "DELETE FROM CURRENCY");
	}

	private FXNDFTrade createSampleTrade() {
		Currency usd = new Currency("USD");
		usd.setName("US Dollar");
		usd.setId(CurrencySQL.saveCurrency(usd));

		Currency brl = new Currency("BRL");
		brl.setName("Brazilian Real");
		brl.setNonDeliverable(true);
		brl.setId(CurrencySQL.saveCurrency(brl));

		LegalEntity po = new LegalEntity("PO_NDF");
		po.setLongName("NDF PO");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		LegalEntity cpty = new LegalEntity("CPTY_NDF");
		cpty.setLongName("NDF Cpty");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		cpty.setId(LegalEntitySQL.saveLegalEntity(cpty));

		Book book = new Book("BOOK_NDF", po);
		book.setId(BookSQL.saveBook(book));

		return FXNDFTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 8, 1)).currency(usd).amount(new BigDecimal("500000"))
				.nonDeliverableCurrency(brl).ndfRate(new BigDecimal("5.25")).counterparty(cpty).book(book).build();
	}

	@Test
	void testSaveAndGetFXNDFTradeById() {
		long id = FXNDFTradeSQL.saveFXNDFTrade(createSampleTrade());
		assertTrue(id > 0);

		FXNDFTrade loaded = FXNDFTradeSQL.getTradeById(id);
		assertNotNull(loaded);
		assertEquals("BRL", loaded.getNonDeliverableCurrency().getIsoCode());
		assertEquals(0, new BigDecimal("5.25").compareTo(loaded.getNdfRate()));
	}

	@Test
	void testUpdateFXNDFTrade() {
		long id = FXNDFTradeSQL.saveFXNDFTrade(createSampleTrade());
		FXNDFTrade loaded = FXNDFTradeSQL.getTradeById(id);
		loaded.setNdfRate(new BigDecimal("5.35"));
		FXNDFTradeSQL.saveFXNDFTrade(loaded);

		assertEquals(0, new BigDecimal("5.35").compareTo(FXNDFTradeSQL.getTradeById(id).getNdfRate()));
	}

	@Test
	void testGetFXNDFTradeByIdNotFound() {
		assertNull(FXNDFTradeSQL.getTradeById(-1L));
	}

}