package org.eclipse.tradista.core.trade.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.service.ProductBusinessDelegate;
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

class TradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql",
			"CURRENCY.sql", "BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM TRADE", "DELETE FROM BOOK",
				"DELETE FROM CURRENCY", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testGetTradeFieldsAndStatements() throws Exception {
		assertEquals(12, TradeSQL.getTradeFields().length);
		long tradeId = insertDummyTrade();

		try (Connection con = TradistaDB.getConnection();
				Statement stmt = con.createStatement();
				ResultSet rs = stmt.executeQuery("SELECT * FROM TRADE WHERE ID = " + tradeId)) {
			assertTrue(rs.next());
			assertNotNull(TradeSQL.getCreationTime(rs));
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement updateStmt = TradeSQL.getUpdateStatement(con)) {
			assertNotNull(updateStmt);
		}
	}

	@Test
	void testGetTradeByIdAndByCreationDate() throws Exception {
		long tradeId = insertDummyTrade();

		try (MockedConstruction<ProductBusinessDelegate> mockedDelegate = mockConstruction(
				ProductBusinessDelegate.class, (mock, ctx) -> {
					when(mock.getAvailableProductTypes()).thenReturn(Set.of());
				})) {
			assertNull(TradeSQL.getTradeById(tradeId, false));
			assertNull(TradeSQL.getTradesSetByCreationDate(LocalDate.now()));
		}
	}

	private long insertDummyTrade() throws Exception {
		LegalEntity po = new LegalEntity("PO_TR");
		po.setLongName("PO Trade");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		LegalEntity cpty = new LegalEntity("CPTY_TR");
		cpty.setLongName("Counterparty Trade");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		long cptyId = LegalEntitySQL.saveLegalEntity(cpty);

		Book book = new Book("BOOK_TR", po);
		long bookId = BookSQL.saveBook(book);

		Currency ccy = new Currency("EUR");
		ccy.setName("Euro");
		long ccyId = CurrencySQL.saveCurrency(ccy);

		Instant now = Instant.now();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertStmt = TradeSQL.getInsertStatement(con)) {
			insertStmt.setBoolean(1, true);
			insertStmt.setTimestamp(2, Timestamp.from(now));
			insertStmt.setTimestamp(3, Timestamp.from(now));
			insertStmt.setDate(4, Date.valueOf(LocalDate.of(2026, 5, 1)));
			insertStmt.setDate(5, Date.valueOf(LocalDate.of(2026, 5, 3)));
			insertStmt.setNull(6, Types.BIGINT);
			insertStmt.setBigDecimal(7, new BigDecimal("1000.00"));
			insertStmt.setLong(8, cptyId);
			insertStmt.setLong(9, ccyId);
			insertStmt.setLong(10, bookId);
			insertStmt.setNull(11, Types.BIGINT);
			insertStmt.executeUpdate();
			try (ResultSet keys = insertStmt.getGeneratedKeys()) {
				assertTrue(keys.next());
				return keys.getLong(1);
			}
		}
	}

}