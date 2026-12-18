package org.eclipse.tradista.core.inventory.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.AMOUNT;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.BOOK_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CURRENCY_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.FROM_DATE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.TO_DATE;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Operator;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.common.persistence.util.UnaryFunctionExpression;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.inventory.model.CashInventory;

/********************************************************************************
 * Copyright (c) 2018 Olivier Asuncion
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

public class CashInventorySQL {

	public static final Field ID_FIELD = new Field(ID);

	public static final Field CURRENCY_ID_FIELD = new Field(CURRENCY_ID);

	public static final Field BOOK_ID_FIELD = new Field(BOOK_ID);

	public static final Field FROM_DATE_FIELD = new Field(FROM_DATE);

	public static final Field TO_DATE_FIELD = new Field(TO_DATE);

	public static final Field AMOUNT_FIELD = new Field(AMOUNT);

	private static final Field[] FIELDS = { ID_FIELD, CURRENCY_ID_FIELD, BOOK_ID_FIELD, FROM_DATE_FIELD, TO_DATE_FIELD,
			AMOUNT_FIELD };

	public static final Table CASH_INVENTORY_TABLE = new Table("CASH_INVENTORY", FIELDS);

	public static CashInventory getLastCashInventoryBeforeDateByCurrencyAndBookIds(long currencyId, long bookId,
			LocalDate date) {
		CashInventory cashInventory = null;
		StringBuilder maxDateSubQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(UnaryFunctionExpression.max(FROM_DATE_FIELD), CASH_INVENTORY_TABLE));
		TradistaDBUtil.addParameterizedFilter(maxDateSubQuery, CURRENCY_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(maxDateSubQuery, BOOK_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(maxDateSubQuery, FROM_DATE_FIELD, false);

		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, CURRENCY_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(sqlQuery, BOOK_ID_FIELD);
		TradistaDBUtil.addQueryFilter(sqlQuery, FROM_DATE_FIELD, Operator.EQUALS, maxDateSubQuery.toString());
		TradistaDBUtil.addOrFilter(sqlQuery, TO_DATE_FIELD.getRepresentation() + " IS NULL",
				TO_DATE_FIELD.getRepresentation() + " >= ?");

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setLong(1, currencyId);
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setLong(2, bookId);
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setLong(3, currencyId);
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setLong(4, bookId);
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setDate(5, Date.valueOf(date));
			stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.setDate(6, Date.valueOf(date));
			try (ResultSet results = stmtGetLastCashInventoryBeforeDateByCurrencyAndBookIds.executeQuery()) {
				while (results.next()) {
					cashInventory = buildCashInventory(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return cashInventory;
	}

	public static CashInventory getFirstCashInventoryAfterDateByCurrencyAndBookIds(long currencyId, long bookId,
			LocalDate date) {
		CashInventory cashInventory = null;
		StringBuilder minDateSubQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(UnaryFunctionExpression.min(FROM_DATE_FIELD), CASH_INVENTORY_TABLE));
		TradistaDBUtil.addParameterizedFilter(minDateSubQuery, CURRENCY_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(minDateSubQuery, BOOK_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(minDateSubQuery, FROM_DATE_FIELD, true);

		StringBuilder sqlQuery = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, CURRENCY_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(sqlQuery, BOOK_ID_FIELD);
		TradistaDBUtil.addQueryFilter(sqlQuery, FROM_DATE_FIELD, Operator.EQUALS, minDateSubQuery.toString());

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.setLong(1, currencyId);
			stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.setLong(2, bookId);
			stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.setLong(3, currencyId);
			stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.setLong(4, bookId);
			stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.setDate(5, Date.valueOf(date));
			try (ResultSet results = stmtGetFirstCashInventoryAfterDateByCurrencyAndBookIds.executeQuery()) {
				while (results.next()) {
					cashInventory = buildCashInventory(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return cashInventory;
	}

	public static void save(Set<CashInventory> cashInventories) {
		if (cashInventories == null || cashInventories.isEmpty()) {
			return;
		}

		ConfigurationBusinessDelegate cbs = new ConfigurationBusinessDelegate();

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveCashInventory = TradistaDBUtil.buildInsertPreparedStatement(con,
						CASH_INVENTORY_TABLE, CURRENCY_ID_FIELD, BOOK_ID_FIELD, FROM_DATE_FIELD, TO_DATE_FIELD,
						AMOUNT_FIELD);
				PreparedStatement stmtUpdateCashInventory = TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
						CASH_INVENTORY_TABLE, CURRENCY_ID_FIELD, BOOK_ID_FIELD, FROM_DATE_FIELD, TO_DATE_FIELD,
						AMOUNT_FIELD)) {

			for (CashInventory cashInventory : cashInventories) {
				if (cashInventory.getId() == 0) {
					bindCashInventoryParameters(stmtSaveCashInventory, cashInventory, cbs);
					stmtSaveCashInventory.addBatch();
				} else {
					bindCashInventoryParameters(stmtUpdateCashInventory, cashInventory, cbs);
					stmtUpdateCashInventory.setLong(6, cashInventory.getId());
					stmtUpdateCashInventory.addBatch();
				}
			}

			stmtSaveCashInventory.executeBatch();
			stmtUpdateCashInventory.executeBatch();

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

	public static Set<CashInventory> getCashInventoriesBeforeDateByCurrencyAndBookIds(long currencyId, long bookId,
			LocalDate date) {
		Set<CashInventory> cashInventories = null;
		StringBuilder query = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addFilter(query, FROM_DATE_FIELD, date, false);
		TradistaDBUtil.addFilter(query, CURRENCY_ID_FIELD, currencyId);
		TradistaDBUtil.addFilter(query, BOOK_ID_FIELD, bookId);

		try (Connection con = TradistaDB.getConnection();
				Statement stmtGetCashInventoriesByCurrencyBookIdsAndDate = con.createStatement();
				ResultSet results = stmtGetCashInventoriesByCurrencyBookIdsAndDate.executeQuery(query.toString())) {
			while (results.next()) {
				if (cashInventories == null) {
					cashInventories = new TreeSet<>();
				}
				cashInventories.add(buildCashInventory(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return cashInventories;
	}

	public static Set<CashInventory> getOpenPositionsFromCashInventoryByCurrencyAndBookIds(long currencyId,
			long bookId) {
		Set<CashInventory> cashInventories = null;
		StringBuilder query = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addIsNullFilter(query, TO_DATE_FIELD);
		TradistaDBUtil.addFilter(query, CURRENCY_ID_FIELD, currencyId);
		TradistaDBUtil.addFilter(query, BOOK_ID_FIELD, bookId);

		try (Connection con = TradistaDB.getConnection();
				Statement stmtGetOpenPositionFromCashInventoryByCurrencyAndBookIds = con.createStatement();
				ResultSet results = stmtGetOpenPositionFromCashInventoryByCurrencyAndBookIds
						.executeQuery(query.toString())) {
			while (results.next()) {
				if (cashInventories == null) {
					cashInventories = new TreeSet<>();
				}
				cashInventories.add(buildCashInventory(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return cashInventories;
	}

	public static BigDecimal getAmountByDateCurrencyAndBookIds(long currencyId, long bookId, LocalDate date) {
		BigDecimal amount = BigDecimal.ZERO;
		StringBuilder maxDateSubQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(UnaryFunctionExpression.max(FROM_DATE_FIELD), CASH_INVENTORY_TABLE));
		TradistaDBUtil.addFilter(maxDateSubQuery, FROM_DATE_FIELD, date, false);
		TradistaDBUtil.addFilter(maxDateSubQuery, CURRENCY_ID_FIELD, currencyId);
		TradistaDBUtil.addFilter(maxDateSubQuery, BOOK_ID_FIELD, bookId);

		StringBuilder query = new StringBuilder(TradistaDBUtil.buildSelectQuery(AMOUNT_FIELD, CASH_INVENTORY_TABLE));
		TradistaDBUtil.addFilter(query, CURRENCY_ID_FIELD, currencyId);
		TradistaDBUtil.addFilter(query, BOOK_ID_FIELD, bookId);
		TradistaDBUtil.addOrFilter(query, TO_DATE_FIELD.getRepresentation() + " IS NULL",
				TO_DATE_FIELD.getRepresentation() + " >= ?");
		TradistaDBUtil.addQueryFilter(query, FROM_DATE_FIELD, Operator.EQUALS, maxDateSubQuery.toString());

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAmountByDateCurrencyAndBookIds = con.prepareStatement(query.toString())) {
			stmtGetAmountByDateCurrencyAndBookIds.setDate(1, Date.valueOf(date));
			try (ResultSet results = stmtGetAmountByDateCurrencyAndBookIds.executeQuery()) {
				while (results.next()) {
					amount = results.getBigDecimal(AMOUNT_FIELD.getName());
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return amount;
	}

	public static void remove(Set<Long> cashInventoryIds) {
		if (cashInventoryIds == null || cashInventoryIds.isEmpty()) {
			return;
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtDeleteCashInventory = TradistaDBUtil.buildDeletePreparedStatement(con,
						CASH_INVENTORY_TABLE, ID_FIELD)) {

			for (long id : cashInventoryIds) {
				stmtDeleteCashInventory.setLong(1, id);
				stmtDeleteCashInventory.addBatch();
			}

			stmtDeleteCashInventory.executeBatch();

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

	public static Set<CashInventory> getCashInventoriesByCurrencyAndBookIds(long currencyId, long bookId) {
		Set<CashInventory> cashInventories = null;
		StringBuilder query = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addParameterizedFilter(query, CURRENCY_ID_FIELD);
		TradistaDBUtil.addParameterizedFilter(query, BOOK_ID_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetCashInventoriesByCurrencyAndBookIds = con.prepareStatement(query.toString())) {
			stmtGetCashInventoriesByCurrencyAndBookIds.setLong(1, currencyId);
			stmtGetCashInventoriesByCurrencyAndBookIds.setLong(2, bookId);
			try (ResultSet results = stmtGetCashInventoriesByCurrencyAndBookIds.executeQuery()) {
				while (results.next()) {
					if (cashInventories == null) {
						cashInventories = new HashSet<>();
					}
					cashInventories.add(buildCashInventory(results));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return cashInventories;
	}

	public static Set<CashInventory> getCashInventories(LocalDate from, LocalDate to, long currencyId, long bookId,
			boolean onlyOpenPositions) {
		Set<CashInventory> cashInventories = null;
		StringBuilder query = new StringBuilder(TradistaDBUtil.buildSelectQuery(CASH_INVENTORY_TABLE));
		TradistaDBUtil.addFilter(query, CURRENCY_ID_FIELD, currencyId);
		TradistaDBUtil.addFilter(query, BOOK_ID_FIELD, bookId);
		if (from != null) {
			TradistaDBUtil.addOrFilter(query, TO_DATE_FIELD.getRepresentation() + " >= ?",
					TO_DATE_FIELD.getRepresentation() + " IS NULL");
		}
		if (onlyOpenPositions) {
			TradistaDBUtil.addIsNullFilter(query, TO_DATE_FIELD);
		} else if (to != null) {
			TradistaDBUtil.addFilter(query, FROM_DATE_FIELD, to, false);
		}

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetCashInventories = con.prepareStatement(query.toString())) {
			if (from != null) {
				stmtGetCashInventories.setDate(1, Date.valueOf(from));
			}
			try (ResultSet results = stmtGetCashInventories.executeQuery()) {
				while (results.next()) {
					if (cashInventories == null) {
						cashInventories = new TreeSet<>();
					}
					cashInventories.add(buildCashInventory(results));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}

		return cashInventories;
	}

	private static void bindCashInventoryParameters(PreparedStatement stmt, CashInventory cashInventory,
			ConfigurationBusinessDelegate cbs) throws SQLException {
		stmt.setLong(1, cashInventory.getCurrency().getId());
		stmt.setLong(2, cashInventory.getBook().getId());
		stmt.setDate(3, Date.valueOf(cashInventory.getFrom()));
		if (cashInventory.getTo() != null) {
			stmt.setDate(4, Date.valueOf(cashInventory.getTo()));
		} else {
			stmt.setNull(4, Types.DATE);
		}
		// Derby does not support decimal with a precision greater than 31.
		stmt.setBigDecimal(5, cashInventory.getAmount().setScale(cbs.getScale(), cbs.getRoundingMode()));
	}

	private static CashInventory buildCashInventory(ResultSet results) throws SQLException {
		CashInventory cashInventory = new CashInventory(
				CurrencySQL.getCurrencyById(results.getLong(CURRENCY_ID_FIELD.getName())),
				results.getDate(FROM_DATE_FIELD.getName()).toLocalDate(),
				BookSQL.getBookById(results.getLong(BOOK_ID_FIELD.getName())));
		cashInventory.setId(results.getLong(ID_FIELD.getName()));
		cashInventory.setAmount(results.getBigDecimal(AMOUNT_FIELD.getName()));
		Date to = results.getDate(TO_DATE_FIELD.getName());
		if (to != null) {
			cashInventory.setTo(to.toLocalDate());
		}
		return cashInventory;
	}

}