package org.eclipse.tradista.core.transfer.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.book.service.BookBusinessDelegate;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.currency.service.CurrencyBusinessDelegate;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.service.ProductBusinessDelegate;
import org.eclipse.tradista.core.trade.service.TradeBusinessDelegate;
import org.eclipse.tradista.core.transfer.model.CashTransfer;
import org.eclipse.tradista.core.transfer.model.Transfer;
import org.eclipse.tradista.core.transfer.model.TransferPurpose;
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

class TransferSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql", "CURRENCY.sql", "BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql",
					"WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "TRANSFER.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mockedDb = mockStatic(TradistaDB.class);
				mockedDb.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mockedDb.when(TradistaDB::getDataSource).thenReturn(ds);
				MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConstruction(
						ConfigurationBusinessDelegate.class, (mock, ctx) -> {
							when(mock.getScale()).thenReturn((short) 2);
							when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
						});
				return () -> {
					mockedConfig.close();
					mockedDb.close();
				};
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM TRANSFER", "DELETE FROM BOOK",
				"DELETE FROM CURRENCY", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testInsertAndGetAllTransfers() throws Exception {
		LegalEntity po = new LegalEntity("PO_TRF");
		po.setLongName("PO Transfer");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		Book book = new Book("BOOK_TRF", po);
		long bookId = BookSQL.saveBook(book);
		book.setId(bookId);

		Currency ccy = new Currency("EUR");
		ccy.setName("Euro");
		long ccyId = CurrencySQL.saveCurrency(ccy);
		ccy.setId(ccyId);

		Instant now = Instant.now();
		long transferId;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertStmt = TransferSQL.getInsertStatement(con)) {
			insertStmt.setString(1, Transfer.Type.CASH.name());
			insertStmt.setString(2, Transfer.Status.KNOWN.name());
			insertStmt.setString(3, Transfer.Direction.RECEIVE.name());
			insertStmt.setBigDecimal(4, new BigDecimal("250.50"));
			insertStmt.setString(5, TransferPurpose.CASH_SETTLEMENT.name());
			insertStmt.setNull(6, Types.BIGINT);
			insertStmt.setLong(7, bookId);
			insertStmt.setTimestamp(8, Timestamp.from(now));
			insertStmt.setTimestamp(9, Timestamp.from(now));
			insertStmt.setNull(10, Types.TIMESTAMP);
			insertStmt.setDate(11, Date.valueOf(LocalDate.of(2026, 7, 1)));
			insertStmt.setLong(12, ccyId);
			insertStmt.setNull(13, Types.BIGINT);
			insertStmt.executeUpdate();
			try (ResultSet keys = insertStmt.getGeneratedKeys()) {
				assertTrue(keys.next());
				transferId = keys.getLong(1);
			}
		}

		try (MockedConstruction<CurrencyBusinessDelegate> mockedCcy = mockConstruction(CurrencyBusinessDelegate.class,
				(mock, ctx) -> when(mock.getCurrencyById(ccyId)).thenReturn(ccy));
				MockedConstruction<ProductBusinessDelegate> mockedProd = mockConstruction(
						ProductBusinessDelegate.class);
				MockedConstruction<TradeBusinessDelegate> mockedTrade = mockConstruction(TradeBusinessDelegate.class);
				MockedConstruction<BookBusinessDelegate> mockedBook = mockConstruction(BookBusinessDelegate.class,
						(mock, ctx) -> when(mock.getBookById(bookId)).thenReturn(book))) {
			Set<Transfer> all = TransferSQL.getAllTransfers();
			assertNotNull(all);
			assertEquals(1, all.size());
			Transfer loaded = all.iterator().next();
			assertEquals(transferId, loaded.getId());
			assertTrue(loaded instanceof CashTransfer);
			assertEquals(0, new BigDecimal("250.50").compareTo(((CashTransfer) loaded).getAmount()));
		}
	}

	@Test
	void testGetUpdateStatement() throws Exception {
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement updateStmt = TransferSQL.getUpdateStatement(con)) {
			assertNotNull(updateStmt);
		}
	}

}