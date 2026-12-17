package org.eclipse.tradista.core.trade.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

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

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.model.Product;
import org.eclipse.tradista.core.trade.model.OptionTrade;
import org.eclipse.tradista.core.trade.model.Trade;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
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

class VanillaOptionTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql", "CURRENCY.sql", "BOOK.sql", "EXCHANGE.sql", "PRODUCT.sql",
					"WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "VANILLA_OPTION_TRADE.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM VANILLA_OPTION_TRADE",
				"DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM CURRENCY", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testInsertAndMapVanillaOptionTradeFields() throws Exception {
		long[] ids = createUnderlyingAndOptionTrades();
		long underlyingTradeId = ids[0];
		long optionTradeId = ids[1];

		VanillaOptionTrade<Trade<Product>> option = createOptionTrade(VanillaOptionTrade.Style.EUROPEAN);
		insertOptionTrade(option, underlyingTradeId, optionTradeId);

		VanillaOptionTrade<Trade<Product>> loaded = createOptionTrade(VanillaOptionTrade.Style.AMERICAN);
		try (Connection con = TradistaDB.getConnection();
				Statement stmt = con.createStatement();
				ResultSet rs = stmt.executeQuery(
						"SELECT * FROM VANILLA_OPTION_TRADE WHERE VANILLA_OPTION_TRADE_ID = " + optionTradeId)) {
			assertTrue(rs.next());
			VanillaOptionTradeSQL.setVanillaOptionTradeCommonFields(loaded, rs);
		}

		assertEquals(VanillaOptionTrade.Style.EUROPEAN, loaded.getStyle());
		assertEquals(OptionTrade.Type.CALL, loaded.getType());
		assertEquals(0, new BigDecimal("1.15").compareTo(loaded.getStrike()));
		assertEquals(LocalDate.of(2027, 6, 30), loaded.getMaturityDate());
		assertEquals(OptionTrade.SettlementType.CASH, loaded.getSettlementType());
		assertEquals(2, loaded.getSettlementDateOffset());
	}

	@Test
	void testUpdateVanillaOptionTrade() throws Exception {
		long[] ids = createUnderlyingAndOptionTrades();
		long underlyingTradeId = ids[0];
		long optionTradeId = ids[1];

		VanillaOptionTrade<Trade<Product>> option = createOptionTrade(VanillaOptionTrade.Style.EUROPEAN);
		insertOptionTrade(option, underlyingTradeId, optionTradeId);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement updateStmt = VanillaOptionTradeSQL.getUpdateStatement(con)) {
			assertNotNull(updateStmt);
			option.setStyle(VanillaOptionTrade.Style.AMERICAN);
			VanillaOptionTradeSQL.setPreparedStatementVanillaOptionFields(option, updateStmt, underlyingTradeId,
					optionTradeId);
			assertEquals(1, updateStmt.executeUpdate());
		}
	}

	private long[] createUnderlyingAndOptionTrades() throws Exception {
		LegalEntity po = new LegalEntity("PO_OPT");
		po.setLongName("PO Option");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		LegalEntity cpty = new LegalEntity("CPTY_OPT");
		cpty.setLongName("Counterparty Option");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		long cptyId = LegalEntitySQL.saveLegalEntity(cpty);

		Book book = new Book("BOOK_OPT", po);
		long bookId = BookSQL.saveBook(book);

		Currency ccy = new Currency("USD");
		ccy.setName("US Dollar");
		long ccyId = CurrencySQL.saveCurrency(ccy);

		return new long[] { insertDummyTrade(cptyId, ccyId, bookId), insertDummyTrade(cptyId, ccyId, bookId) };
	}

	private VanillaOptionTrade<Trade<Product>> createOptionTrade(VanillaOptionTrade.Style style) {
		VanillaOptionTrade<Trade<Product>> option = new VanillaOptionTrade<>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getProductType() {
				return "TestOption";
			}
		};
		option.setStyle(style);
		option.setType(OptionTrade.Type.CALL);
		option.setStrike(new BigDecimal("1.15"));
		option.setMaturityDate(LocalDate.of(2027, 6, 30));
		option.setSettlementType(OptionTrade.SettlementType.CASH);
		option.setSettlementDateOffset(2);
		return option;
	}

	private void insertOptionTrade(VanillaOptionTrade<Trade<Product>> option, long underlyingTradeId,
			long optionTradeId) throws Exception {
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertStmt = VanillaOptionTradeSQL.getInsertStatement(con)) {
			VanillaOptionTradeSQL.setPreparedStatementVanillaOptionFields(option, insertStmt, underlyingTradeId,
					optionTradeId, new BigDecimal("100"));
			assertEquals(1, insertStmt.executeUpdate());
		}
	}

	private long insertDummyTrade(long cptyId, long ccyId, long bookId) throws Exception {
		Instant now = Instant.now();
		try (Connection con = TradistaDB.getConnection(); PreparedStatement stmt = TradeSQL.getInsertStatement(con)) {
			stmt.setBoolean(1, true);
			stmt.setTimestamp(2, Timestamp.from(now));
			stmt.setTimestamp(3, Timestamp.from(now));
			stmt.setDate(4, Date.valueOf(LocalDate.of(2026, 6, 1)));
			stmt.setDate(5, Date.valueOf(LocalDate.of(2026, 6, 3)));
			stmt.setNull(6, Types.BIGINT);
			stmt.setBigDecimal(7, new BigDecimal("500.00"));
			stmt.setLong(8, cptyId);
			stmt.setLong(9, ccyId);
			stmt.setLong(10, bookId);
			stmt.setNull(11, Types.BIGINT);
			stmt.executeUpdate();
			try (ResultSet keys = stmt.getGeneratedKeys()) {
				assertTrue(keys.next());
				return keys.getLong(1);
			}
		}
	}

}