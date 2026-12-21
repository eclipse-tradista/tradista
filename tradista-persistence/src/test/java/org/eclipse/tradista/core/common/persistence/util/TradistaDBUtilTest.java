package org.eclipse.tradista.core.common.persistence.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

class TradistaDBUtilTest {

	@Test
	void testBuildSelectQuerySingleTableAllFields() {
		Table table = new Table("BOOK");
		table.addField("ID");
		table.addField("NAME");

		String sql = TradistaDBUtil.buildSelectQuery(table);
		assertEquals("SELECT BOOK.ID ,BOOK.NAME  FROM BOOK ", sql);
	}

	@Test
	void testBuildSelectQueryWithAliasAndJoin() {
		Table trade = new Table("TRADE");
		Field tradeId = trade.addField("ID");
		Field bookId = trade.addField("BOOK_ID");

		Table underlying = trade.as("UND_TRADE", "UND_");

		Join join = Join.leftOuterEq(underlying, tradeId, underlying.field(tradeId));
		String sql = TradistaDBUtil.buildSelectQuery(new Expression[] { tradeId, underlying.field(bookId) }, trade,
				join);

		assertEquals(
				"SELECT TRADE.ID ,UND_TRADE.BOOK_ID UND_BOOK_ID FROM TRADE  LEFT OUTER JOIN TRADE UND_TRADE ON TRADE.ID = UND_TRADE.ID",
				sql);
	}

	@Test
	void testAddFiltersAndOrderBy() {
		Table table = new Table("CASH_INVENTORY");
		Field id = table.addField("ID");
		Field name = table.addField("NAME");
		Field date = table.addField("FROM_DATE");
		Field toDate = table.addField("TO_DATE");

		StringBuilder sql = new StringBuilder(TradistaDBUtil.buildSelectQuery(table));
		TradistaDBUtil.addParameterizedFilter(sql, id);
		TradistaDBUtil.addParameterizedLikeFilter(sql, name);
		TradistaDBUtil.addFilter(sql, date, LocalDate.of(2026, 1, 15), true);
		TradistaDBUtil.addOrFilter(sql, toDate.getRepresentation() + " IS NULL", toDate.getRepresentation() + " >= ?");
		TradistaDBUtil.addQueryFilter(sql, date, Operator.EQUALS, "SELECT MAX(FROM_DATE) FROM CASH_INVENTORY");
		TradistaDBUtil.addParameterizedInFilter(sql, id, new Object[] { 1L, 2L });
		TradistaDBUtil.addOrderBy(sql, date, id);

		assertEquals(
				"SELECT CASH_INVENTORY.ID ,CASH_INVENTORY.NAME ,CASH_INVENTORY.FROM_DATE ,CASH_INVENTORY.TO_DATE  FROM CASH_INVENTORY "
						+ " WHERE CASH_INVENTORY.ID  = ?" + " AND CASH_INVENTORY.NAME  LIKE ?"
						+ " AND CASH_INVENTORY.FROM_DATE >= '2026-01-15'"
						+ " AND (CASH_INVENTORY.TO_DATE IS NULL OR CASH_INVENTORY.TO_DATE >= ?)"
						+ " AND CASH_INVENTORY.FROM_DATE = (SELECT MAX(FROM_DATE) FROM CASH_INVENTORY)"
						+ " AND CASH_INVENTORY.ID IN (?,?)" + " ORDER BY CASH_INVENTORY.FROM_DATE,CASH_INVENTORY.ID",
				sql.toString());
	}

	@Test
	void testBuildInsertUpdateDeletePreparedStatements() throws SQLException {
		Table table = new Table("INDEX");
		Field id = table.addField("ID");
		Field name = table.addField("NAME");
		Field active = table.addField("ACTIVE");

		Connection con = mock(Connection.class);
		PreparedStatement ps = mock(PreparedStatement.class);
		when(con.prepareStatement(anyString(), anyInt())).thenReturn(ps);

		TradistaDBUtil.buildInsertPreparedStatement(con, table, name, active);
		TradistaDBUtil.buildUpdatePreparedStatement(con, id, table, name, active);
		TradistaDBUtil.buildUpdatePreparedStatement(con, id, "SELECT INDEX_ID FROM SUB", table, active);
		TradistaDBUtil.buildDeletePreparedStatement(con, table, id);

		ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
		verify(con, org.mockito.Mockito.times(4)).prepareStatement(sqlCaptor.capture(),
				org.mockito.Mockito.eq(Statement.RETURN_GENERATED_KEYS));

		List<String> captured = sqlCaptor.getAllValues();
		assertEquals("INSERT INTO INDEX (NAME,ACTIVE) VALUES (?,?)", captured.get(0));
		assertEquals("UPDATE INDEX SET NAME=?,ACTIVE=? WHERE ID=?", captured.get(1));
		assertEquals("UPDATE INDEX SET ACTIVE=? WHERE ID IN (SELECT INDEX_ID FROM SUB)", captured.get(2));
		assertEquals("DELETE  FROM INDEX WHERE INDEX.ID=?", captured.get(3));
	}

	@Test
	void testValidationExceptions() {
		Table otherTable = new Table("OTHER_TABLE");
		Field otherField = otherTable.addField("OTHER");

		Table table = new Table("BOOK");
		Field id = table.addField("ID");
		Connection con = mock(Connection.class);

		assertThrows(TradistaTechnicalException.class, () -> TradistaDBUtil.buildSelectQuery((Table) null));
		assertThrows(TradistaTechnicalException.class,
				() -> TradistaDBUtil.buildInsertPreparedStatement(con, table, otherField));
		assertThrows(TradistaTechnicalException.class,
				() -> TradistaDBUtil.buildUpdatePreparedStatement(con, id, " ", table, id));
		assertThrows(TradistaTechnicalException.class, () -> TradistaDBUtil.wrapWithQuotes(null));
		assertThrows(IllegalArgumentException.class, () -> table.as(" "));
	}

}