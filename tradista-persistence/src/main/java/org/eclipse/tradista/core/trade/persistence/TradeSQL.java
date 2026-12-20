package org.eclipse.tradista.core.trade.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.AMOUNT;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.AND;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.BOOK_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CREATION_TIME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CURRENCY_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.FROM;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.LAST_UPDATE_TIME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.SELECT;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.SETTLEMENT_DATE;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.STATUS_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.WHERE;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.common.util.TradistaUtil;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.position.model.PositionDefinition;
import org.eclipse.tradista.core.product.model.Product;
import org.eclipse.tradista.core.product.service.ProductBusinessDelegate;
import org.eclipse.tradista.core.trade.model.Trade;
import org.eclipse.tradista.core.workflow.persistence.StatusSQL;

/********************************************************************************
 * Copyright (c) 2015 Olivier Asuncion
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

public class TradeSQL {

	private static final String BOND = "Bond";
	private static final String FRA = "FRA";
	private static final String FX = "FX";
	private static final String LOAN_DEPOSIT = "LoanDeposit";
	private static final String FUTURE = "Future";
	private static final String FXNDF = "FXNDF";
	private static final String EQUITY_OPTION = "EquityOption";
	private static final String IR_SWAP = "IRSwap";
	private static final String EQUITY = "Equity";
	private static final String CCY_SWAP = "CcySwap";
	private static final String IR_SWAP_OPTION = "IRSwapOption";
	private static final String IR_CAP_FLOOR_COLLAR = "IRCapFloorCollar";
	private static final String FX_SWAP = "FXSwap";
	private static final String FX_OPTION = "FXOption";
	private static final String GC_REPO = "GCRepo";
	private static final String SPECIFIC_REPO = "SpecificRepo";
	private static final String COMMERCIAL = "Commercial";

	public static final Table TRADE_TABLE = new Table("TRADE");
	public static final Field ID_FIELD = TRADE_TABLE.addField(ID, ID);
	private static final Field BUY_SELL_FIELD = TRADE_TABLE.addField("BUY_SELL", "BUY_SELL");
	private static final Field CREATION_TIME_FIELD = TRADE_TABLE.addField(CREATION_TIME, CREATION_TIME);
	private static final Field LAST_UPDATE_TIME_FIELD = TRADE_TABLE.addField(LAST_UPDATE_TIME, LAST_UPDATE_TIME);
	public static final Field TRADE_DATE_FIELD = TRADE_TABLE.addField("TRADE_DATE", "TRADE_DATE");
	private static final Field SETTLEMENT_DATE_FIELD = TRADE_TABLE.addField(SETTLEMENT_DATE, SETTLEMENT_DATE);
	public static final Field PRODUCT_ID_FIELD = TRADE_TABLE.addField("PRODUCT_ID", "PRODUCT_ID");
	private static final Field AMOUNT_FIELD = TRADE_TABLE.addField(AMOUNT, AMOUNT);
	private static final Field COUNTERPARTY_ID_FIELD = TRADE_TABLE.addField("COUNTERPARTY_ID", "COUNTERPARTY_ID");
	private static final Field CURRENCY_ID_FIELD = TRADE_TABLE.addField(CURRENCY_ID, CURRENCY_ID);
	public static final Field BOOK_ID_FIELD = TRADE_TABLE.addField(BOOK_ID, BOOK_ID);
	private static final Field STATUS_ID_FIELD = TRADE_TABLE.addField(STATUS_ID, STATUS_ID);

	private static final Field[] TRADE_FIELDS = { ID_FIELD, BUY_SELL_FIELD, CREATION_TIME_FIELD, LAST_UPDATE_TIME_FIELD,
			TRADE_DATE_FIELD, SETTLEMENT_DATE_FIELD, PRODUCT_ID_FIELD, AMOUNT_FIELD, COUNTERPARTY_ID_FIELD,
			CURRENCY_ID_FIELD, BOOK_ID_FIELD, STATUS_ID_FIELD };

	private static final Field[] FIELDS_FOR_INSERT = { BUY_SELL_FIELD, CREATION_TIME_FIELD, LAST_UPDATE_TIME_FIELD,
			TRADE_DATE_FIELD, SETTLEMENT_DATE_FIELD, PRODUCT_ID_FIELD, AMOUNT_FIELD, COUNTERPARTY_ID_FIELD,
			CURRENCY_ID_FIELD, BOOK_ID_FIELD, STATUS_ID_FIELD };

	private static final Field[] FIELDS_FOR_UPDATE = { BUY_SELL_FIELD, LAST_UPDATE_TIME_FIELD, TRADE_DATE_FIELD,
			SETTLEMENT_DATE_FIELD, PRODUCT_ID_FIELD, AMOUNT_FIELD, COUNTERPARTY_ID_FIELD, CURRENCY_ID_FIELD,
			BOOK_ID_FIELD, STATUS_ID_FIELD };

	private static final String SELECT_QUERY = TradistaDBUtil.buildSelectQuery(TRADE_TABLE);

	public static Field[] getTradeFields() {
		return TRADE_FIELDS.clone();
	}

	public static PreparedStatement getInsertStatement(Connection con) {
		return TradistaDBUtil.buildInsertPreparedStatement(con, TRADE_TABLE, FIELDS_FOR_INSERT);
	}

	public static PreparedStatement getUpdateStatement(Connection con) {
		return TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD, TRADE_TABLE, FIELDS_FOR_UPDATE);
	}

	/**
	 * @deprecated Use {@link #getTradesSetByCreationDate(LocalDate)} instead (will
	 *             be renamed to {@code getTradesByCreationDate} once this method is
	 *             removed).
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	public static List<Trade<? extends Product>> getTradesByCreationDate(LocalDate creationDate) {
		Set<Trade<? extends Product>> trades = getTradesSetByCreationDate(creationDate);
		return trades == null ? null : new ArrayList<>(trades);
	}

	public static Set<Trade<? extends Product>> getTradesSetByCreationDate(LocalDate creationDate) {
		Set<Trade<? extends Product>> trades = null;
		StringBuilder query = new StringBuilder(SELECT_QUERY);
		if (creationDate != null) {
			TradistaDBUtil.addFilter(query, CREATION_TIME_FIELD, creationDate.atStartOfDay(), true);
			TradistaDBUtil.addFilter(query, CREATION_TIME_FIELD, creationDate.atTime(23, 59, 59, 999999999), false);
		}
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetTradesByCreationDate = con.prepareStatement(query.toString())) {
			try (ResultSet results = stmtGetTradesByCreationDate.executeQuery()) {
				while (results.next()) {
					Trade<? extends Product> trade = getTrade(results.getLong(ID_FIELD.getName()), false);
					if (trade == null) {
						// the trade is an underlying: we don't add it.
						continue;
					}
					trade.setId(results.getLong(ID_FIELD.getName()));
					java.sql.Date tradeDate = results.getDate(TRADE_DATE_FIELD.getName());
					if (tradeDate != null) {
						trade.setTradeDate(tradeDate.toLocalDate());
					}
					java.sql.Date settlementDate = results.getDate(SETTLEMENT_DATE_FIELD.getName());
					if (settlementDate != null) {
						trade.setSettlementDate(settlementDate.toLocalDate());
					}
					trade.setAmount(results.getBigDecimal(AMOUNT_FIELD.getName()));
					trade.setCurrency(CurrencySQL.getCurrencyById(results.getLong(CURRENCY_ID_FIELD.getName())));
					Timestamp lastUpdateTimestamp = results.getTimestamp(LAST_UPDATE_TIME_FIELD.getName());
					if (lastUpdateTimestamp != null) {
						trade.setLastUpdateTime(lastUpdateTimestamp.toInstant());
					}
					trade.setBook(BookSQL.getBookById(results.getLong(BOOK_ID_FIELD.getName())));
					long statusId = results.getLong(STATUS_ID_FIELD.getName());
					if (statusId != 0) {
						trade.setStatus(StatusSQL.getStatusById(statusId));
					}
					if (trades == null) {
						trades = new HashSet<>();
					}
					trades.add(trade);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return trades;
	}

	public static Trade<? extends Product> getTradeById(long id, boolean includeUnderlying) {
		Trade<? extends Product> trade = null;
		StringBuilder query = new StringBuilder(SELECT_QUERY);
		TradistaDBUtil.addParameterizedFilter(query, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetTradeById = con.prepareStatement(query.toString())) {
			stmtGetTradeById.clearParameters();
			stmtGetTradeById.setLong(1, id);
			try (ResultSet results = stmtGetTradeById.executeQuery()) {
				while (results.next()) {
					if (trade == null) {
						trade = getTrade(id, includeUnderlying);
						if (trade == null) {
							// The trade was not found (incorrect id or underlying
							// type).
							return null;
						}
					}
					trade.setId(results.getLong(ID_FIELD.getName()));
					java.sql.Date tradeDate = results.getDate(TRADE_DATE_FIELD.getName());
					if (tradeDate != null) {
						trade.setTradeDate(tradeDate.toLocalDate());
					}
					java.sql.Date settlementDate = results.getDate(SETTLEMENT_DATE_FIELD.getName());
					if (settlementDate != null) {
						trade.setSettlementDate(settlementDate.toLocalDate());
					}
					long statusId = results.getLong(STATUS_ID_FIELD.getName());
					if (statusId != 0) {
						trade.setStatus(StatusSQL.getStatusById(statusId));
					}
					trade.setCurrency(CurrencySQL.getCurrencyById(results.getLong(CURRENCY_ID_FIELD.getName())));
					trade.setAmount(results.getBigDecimal(AMOUNT_FIELD.getName()));
					Timestamp lastUpdateTimestamp = results.getTimestamp(LAST_UPDATE_TIME_FIELD.getName());
					if (lastUpdateTimestamp != null) {
						trade.setLastUpdateTime(lastUpdateTimestamp.toInstant());
					}
					trade.setBook(BookSQL.getBookById(results.getLong(BOOK_ID_FIELD.getName())));
					trade.setCounterparty(
							LegalEntitySQL.getLegalEntityById(results.getLong(COUNTERPARTY_ID_FIELD.getName())));
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return trade;
	}

	public static Instant getCreationTime(ResultSet rs) throws SQLException {
		return rs.getTimestamp(CREATION_TIME_FIELD.getName()).toInstant();
	}

	public static void setTradeCommonFields(Trade<? extends Product> trade, ResultSet rs)
			throws TradistaBusinessException {
		if (rs == null) {
			throw new TradistaTechnicalException("the ResultSet cannot be null.");
		}

		if (trade == null) {
			throw new TradistaBusinessException("The trade cannot be null.");
		}

		try {
			// Commmon fields
			trade.setId(rs.getLong(ID_FIELD.getName()));
			trade.setBuySell(rs.getBoolean(BUY_SELL_FIELD.getName()));
			Timestamp lastUpdateTimestamp = rs.getTimestamp(LAST_UPDATE_TIME_FIELD.getName());
			if (lastUpdateTimestamp != null) {
				trade.setLastUpdateTime(lastUpdateTimestamp.toInstant());
			}
			java.sql.Date tradeDate = rs.getDate(TRADE_DATE_FIELD.getName());
			if (tradeDate != null) {
				trade.setTradeDate(tradeDate.toLocalDate());
			}
			java.sql.Date settlementDate = rs.getDate(SETTLEMENT_DATE_FIELD.getName());
			if (settlementDate != null) {
				trade.setSettlementDate(settlementDate.toLocalDate());
			}
			trade.setAmount(rs.getBigDecimal(AMOUNT_FIELD.getName()));
			trade.setCounterparty(LegalEntitySQL.getLegalEntityById(rs.getLong(COUNTERPARTY_ID_FIELD.getName())));
			trade.setCurrency(CurrencySQL.getCurrencyById(rs.getLong(CURRENCY_ID_FIELD.getName())));
			trade.setBook(BookSQL.getBookById(rs.getLong(BOOK_ID_FIELD.getName())));
			long statusId = rs.getLong(STATUS_ID_FIELD.getName());
			if (statusId != 0) {
				trade.setStatus(StatusSQL.getStatusById(statusId));
			}

		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

	public static void setPreparedStatementCommonFields(Trade<? extends Product> trade, PreparedStatement stmt)
			throws TradistaBusinessException {
		if (stmt == null) {
			throw new TradistaTechnicalException("the prepared statement cannot be null.");
		}

		if (trade == null) {
			throw new TradistaBusinessException("The trade cannot be null.");
		}

		try {
			int i = 1;
			stmt.setBoolean(i++, trade.isBuy());
			if (trade.getId() == 0) {
				stmt.setTimestamp(i++, Timestamp.from(trade.getCreationTime()));
				stmt.setTimestamp(i++, Timestamp.from(trade.getLastUpdateTime()));
			} else {
				stmt.setTimestamp(i++, Timestamp.from(Instant.now()));
			}
			if (trade.getTradeDate() != null) {
				stmt.setDate(i++, java.sql.Date.valueOf(trade.getTradeDate()));
			} else {
				stmt.setNull(i++, java.sql.Types.DATE);
			}
			if (trade.getSettlementDate() != null) {
				stmt.setDate(i++, java.sql.Date.valueOf(trade.getSettlementDate()));
			} else {
				stmt.setNull(i++, java.sql.Types.DATE);
			}
			if (trade.getProduct() != null) {
				stmt.setLong(i++, trade.getProductId());
			} else {
				stmt.setNull(i++, java.sql.Types.BIGINT);
			}
			stmt.setBigDecimal(i++, trade.getAmount());
			stmt.setLong(i++, trade.getCounterparty().getId());
			if (trade.getCurrency() != null) {
				stmt.setLong(i++, trade.getCurrency().getId());
			} else {
				stmt.setNull(i++, java.sql.Types.BIGINT);
			}
			stmt.setLong(i++, trade.getBook().getId());
			if (trade.getStatus() != null) {
				stmt.setLong(i++, trade.getStatus().getId());
			} else {
				stmt.setNull(i++, java.sql.Types.BIGINT);
			}
			if (trade.getId() != 0) {
				stmt.setLong(i, trade.getId());
			}
		}

		catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
	}

	private static Trade<? extends Product> getTrade(long id, boolean includeUnderlying) {
		final String TRADE_GETTER_BY_ID = "getTradeById";
		ProductBusinessDelegate productBusinessDelegate = new ProductBusinessDelegate();
		Set<String> products = productBusinessDelegate.getAllProductTypes();
		try {
			Class<Trade<? extends Product>> klass = TradistaUtil.getTradeToken();
			for (String product : products) {
				Class<?> serviceClass = getTradeSQLClass(productBusinessDelegate, product);
				Trade<? extends Product> trade;
				switch (product) {
				case IR_SWAP, EQUITY, FX: {
					trade = TradistaUtil.callMethod(serviceClass.getCanonicalName(), klass, TRADE_GETTER_BY_ID, id,
							includeUnderlying);
					break;
				}
				default: {
					trade = TradistaUtil.callMethod(serviceClass.getCanonicalName(), klass, TRADE_GETTER_BY_ID, id);
				}
				}

				if (trade != null) {
					return trade;
				}
			}
		} catch (Exception e) {
			throw new TradistaTechnicalException(e);
		}

		return null;

	}

	private static Class<?> getTradeSQLClass(ProductBusinessDelegate productBusinessDelegate, String product)
			throws TradistaBusinessException {
		return TradistaUtil.getClass("org.eclipse.tradista." + productBusinessDelegate.getProductFamily(product) + "."
				+ product.toLowerCase() + ".persistence." + product + "TradeSQL");
	}

	/**
	 * @deprecated Use
	 *             {@link #getTradesSetByDates(LocalDate, LocalDate, LocalDate, LocalDate)}
	 *             instead (will be renamed to {@code getTradesByDates} once this
	 *             method is removed).
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	public static List<Trade<? extends Product>> getTradesByDates(LocalDate minCreationDate, LocalDate maxCreationDate,
			LocalDate minTradeDate, LocalDate maxTradeDate) {
		Set<Trade<? extends Product>> trades = getTradesSetByDates(minCreationDate, maxCreationDate, minTradeDate,
				maxTradeDate);
		return trades == null ? null : new ArrayList<>(trades);
	}

	public static Set<Trade<? extends Product>> getTradesSetByDates(LocalDate minCreationDate,
			LocalDate maxCreationDate, LocalDate minTradeDate, LocalDate maxTradeDate) {
		Set<Trade<? extends Product>> trades = new HashSet<>();

		try (Connection con = TradistaDB.getConnection(); Statement stmt = con.createStatement()) {
			StringBuilder query = new StringBuilder(SELECT_QUERY);
			if (minCreationDate != null || maxCreationDate != null || minTradeDate != null || maxTradeDate != null) {
				if (minCreationDate != null) {
					TradistaDBUtil.addFilter(query, CREATION_TIME_FIELD, minCreationDate.atStartOfDay(), true);
				}
				if (maxCreationDate != null) {
					TradistaDBUtil.addFilter(query, CREATION_TIME_FIELD, maxCreationDate.atTime(23, 59, 59, 999999999),
							false);
				}
				if (minTradeDate != null) {
					TradistaDBUtil.addFilter(query, TRADE_DATE_FIELD, minTradeDate, true);
				}
				if (maxTradeDate != null) {
					TradistaDBUtil.addFilter(query, TRADE_DATE_FIELD, maxTradeDate, false);
				}
			}
			try (ResultSet results = stmt.executeQuery(query.toString())) {
				while (results.next()) {
					Trade<? extends Product> trade = getTrade(results.getLong(ID_FIELD.getName()), false);
					if (trade == null) {
						// the trade is an underlying: we don't add it.
						continue;
					}
					trade.setId(results.getLong(ID_FIELD.getName()));
					java.sql.Date tradeDate = results.getDate(TRADE_DATE_FIELD.getName());
					if (tradeDate != null) {
						trade.setTradeDate(tradeDate.toLocalDate());
					}
					java.sql.Date settlementDate = results.getDate(SETTLEMENT_DATE_FIELD.getName());
					if (settlementDate != null) {
						trade.setSettlementDate(settlementDate.toLocalDate());
					}
					trade.setAmount(results.getBigDecimal(AMOUNT_FIELD.getName()));
					Timestamp lastUpdateTimestamp = results.getTimestamp(LAST_UPDATE_TIME_FIELD.getName());
					if (lastUpdateTimestamp != null) {
						trade.setLastUpdateTime(lastUpdateTimestamp.toInstant());
					}
					trade.setCurrency(CurrencySQL.getCurrencyById(results.getLong(CURRENCY_ID_FIELD.getName())));
					trade.setBook(BookSQL.getBookById(results.getLong(BOOK_ID_FIELD.getName())));
					long statusId = results.getLong(STATUS_ID_FIELD.getName());
					if (statusId != 0) {
						trade.setStatus(StatusSQL.getStatusById(statusId));
					}
					trades.add(trade);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return trades;
	}

	public static Set<Trade<? extends Product>> getTrades(PositionDefinition posDef) {
		Set<Trade<? extends Product>> trades = null;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetTradesByPosition = con.prepareStatement(buildSQLTradeQuery(posDef))) {
			try (ResultSet results = stmtGetTradesByPosition.executeQuery()) {
				Class<Trade<? extends Product>> klass = TradistaUtil.getTradeToken();
				while (results.next()) {
					if (trades == null) {
						trades = new HashSet<>();
					}
					Trade<? extends Product> trade = null;
					if (posDef.getProductType() != null) {
						Class<?> serviceClass;
						try {
							serviceClass = getTradeSQLClass(new ProductBusinessDelegate(), posDef.getProductType());
							trade = TradistaUtil.callMethod(serviceClass.getCanonicalName(), klass, "getTrade",
									results);
						} catch (TradistaBusinessException | SecurityException | IllegalArgumentException _) {
							// Not expected here.
						} catch (Exception e) {
							throw new TradistaTechnicalException(e);
						}
					} else {
						ProductBusinessDelegate productBusinessDelegate = new ProductBusinessDelegate();
						Set<String> productTypes = productBusinessDelegate.getAvailableProductTypes();
						try {
							for (String productType : productTypes) {
								Class<?> serviceClass = getTradeSQLClass(productBusinessDelegate, productType);
								trade = TradistaUtil.callMethod(serviceClass.getCanonicalName(), klass, "getTrade",
										results);
								if (trade != null) {
									break;
								}
							}
						} catch (Exception e) {
							throw new TradistaTechnicalException(e);
						}
					}

					if (trade != null) {
						trades.add(trade);
					}
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return trades;
	}

	private static String buildSQLTradeQuery(PositionDefinition posDef) {
		String table = TRADE_TABLE.toString();
		String specificTable = null;
		String join;
		if (posDef.getProductType() == null) {
			join = " LEFT OUTER JOIN VANILLA_OPTION_TRADE ON VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN FXSPOT_TRADE UNDERLYING_FXSPOT ON VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_FXSPOT.FXSPOT_TRADE_ID";
			join += " LEFT OUTER JOIN IRSWAP_TRADE UNDERLYING_IRSWAP ON VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_IRSWAP.IRSWAP_TRADE_ID";
			join += " LEFT OUTER JOIN IRSWAP_OPTION_TRADE ON VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID = IRSWAP_OPTION_TRADE.IRSWAP_OPTION_TRADE_ID";
			join += " LEFT OUTER JOIN EQUITY_TRADE UNDERLYING_EQUITY ON VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_EQUITY.EQUITY_TRADE_ID";
			// TODO Check if outer join on und_trade is needed in the case of options, I
			// think so.
			join += " LEFT OUTER JOIN REPO_TRADE ON REPO_TRADE.REPO_TRADE_ID=TRADE.ID";
			join += " LEFT OUTER JOIN GCREPO_TRADE ON GCREPO_TRADE.GCREPO_TRADE_ID=REPO_TRADE.REPO_TRADE_ID";
			join += " LEFT OUTER JOIN PARTIAL_TERMINATION ON PARTIAL_TERMINATION.TRADE_ID=REPO_TRADE.REPO_TRADE_ID";
			join += " LEFT OUTER JOIN TRADE UND_EQUITY_TRADE ON UNDERLYING_EQUITY.EQUITY_TRADE_ID=UND_EQUITY_TRADE.ID";
			join += " LEFT OUTER JOIN TRADE UND_FXSPOT_TRADE ON UNDERLYING_FXSPOT.FXSPOT_TRADE_ID=UND_FXSPOT_TRADE.ID";
			join += " LEFT OUTER JOIN TRADE UND_IRSWAP_TRADE ON UNDERLYING_IRSWAP.IRSWAP_TRADE_ID=UND_IRSWAP_TRADE.ID";
			join += " LEFT OUTER JOIN FXNDF_TRADE ON FXNDF_TRADE.FXNDF_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN IRSWAP_TRADE ON IRSWAP_TRADE.IRSWAP_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN CCYSWAP_TRADE ON CCYSWAP_TRADE.CCYSWAP_TRADE_ID = IRSWAP_TRADE.IRSWAP_TRADE_ID";
			join += " LEFT OUTER JOIN LOAN_DEPOSIT_TRADE ON LOAN_DEPOSIT_TRADE.LOAN_DEPOSIT_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN COMMERCIAL_TRADE ON COMMERCIAL_TRADE.COMMERCIAL_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN IRFORWARD_TRADE ON IRFORWARD_TRADE.IRFORWARD_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN FRA_TRADE ON FRA_TRADE.FRA_TRADE_ID = IRFORWARD_TRADE.IRFORWARD_TRADE_ID";
			join += " LEFT OUTER JOIN FUTURE_TRADE ON FUTURE_TRADE.FUTURE_TRADE_ID = IRFORWARD_TRADE.IRFORWARD_TRADE_ID";
			join += " LEFT OUTER JOIN FXSWAP_TRADE ON FXSWAP_TRADE.FXSWAP_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN BOND_TRADE ON BOND_TRADE.BOND_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN EQUITY_TRADE ON EQUITY_TRADE.EQUITY_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN IRCAP_FLOOR_COLLAR_TRADE ON IRCAP_FLOOR_COLLAR_TRADE.IRCAP_FLOOR_COLLAR_TRADE_ID = TRADE.ID";
			join += " LEFT OUTER JOIN IRFORWARD_TRADE FWD_TRADE ON FWD_TRADE.IRFORWARD_TRADE_ID = IRCAP_FLOOR_COLLAR_TRADE.IRFORWARD_TRADE_ID";
			join += " LEFT OUTER JOIN TRADE UND_IRFORWARD_TRADE ON UND_IRFORWARD_TRADE.ID = FWD_TRADE.IRFORWARD_TRADE_ID";
			join += " LEFT OUTER JOIN FXSPOT_TRADE ON FXSPOT_TRADE.FXSPOT_TRADE_ID = TRADE.ID" + WHERE;
		} else {
			join = buildJoin(posDef.getProductType());
			specificTable = getTableNameByProductType(posDef.getProductType());
			table += ", " + specificTable;
		}
		String filters = "";
		if (!join.endsWith(WHERE)) {
			filters = AND;
		}
		filters += " " + BOOK_ID_FIELD.getFullName() + " = " + posDef.getBook().getId();
		if (posDef.getCounterparty() != null) {
			filters += AND + COUNTERPARTY_ID_FIELD.getFullName() + " = " + posDef.getCounterparty().getId();
		}
		if (posDef.getProduct() != null) {
			filters += AND + PRODUCT_ID_FIELD.getFullName() + " = " + posDef.getProduct().getId();
		}

		// Control added to be sure to not retrieve options underlying
		filters += AND + TRADE_DATE_FIELD.getFullName() + " IS NOT NULL";

		return SELECT + buildAliases(posDef.getProductType()) + FROM + table + join + filters;
	}

	private static String buildAliases(String productType) {
		StringBuilder aliases = new StringBuilder();
		String tradeTableAliases = String.join(",",
				Arrays.stream(TRADE_FIELDS).map(Field::toString).toArray(String[]::new)) + ",";
		aliases.append(tradeTableAliases);

		if (productType == null) {
			aliases.append("CCYSWAP_TRADE.CCYSWAP_TRADE_ID CCYSWAP_TRADE_ID,");
			aliases.append("CCYSWAP_TRADE.CURRENCY_TWO_ID CURRENCY_TWO_ID,");
			aliases.append("CCYSWAP_TRADE.NOTIONAL_AMOUNT_TWO NOTIONAL_AMOUNT_TWO,");

			aliases.append("VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID VANILLA_OPTION_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.STYLE STYLE,");
			aliases.append("VANILLA_OPTION_TRADE.TYPE TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.STRIKE STRIKE,");
			aliases.append("VANILLA_OPTION_TRADE.MATURITY_DATE OPTION_MATURITY_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.EXERCISE_DATE EXERCISE_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID UNDERLYING_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_TYPE SETTLEMENT_TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_DATE_OFFSET SETTLEMENT_DATE_OFFSET,");
			aliases.append("VANILLA_OPTION_TRADE.QUANTITY OPTION_QUANTITY,");

			aliases.append("FXNDF_TRADE.FXNDF_TRADE_ID FXNDF_TRADE_ID,");
			aliases.append("FXNDF_TRADE.NON_DELIVERABLE_CURRENCY_ID NON_DELIVERABLE_CURRENCY_ID,");
			aliases.append("FXNDF_TRADE.NDF_RATE NDF_RATE,");

			aliases.append("IRSWAP_TRADE.IRSWAP_TRADE_ID IRSWAP_TRADE_ID,");
			aliases.append("IRSWAP_TRADE.MATURITY_DATE IRSWAP_MATURITY_DATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FREQUENCY IRSWAP_PAYMENT_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.RECEPTION_FREQUENCY IRSWAP_RECEPTION_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.PAYMENT_SPREAD PAYMENT_SPREAD,");
			aliases.append("IRSWAP_TRADE.RECEPTION_SPREAD RECEPTION_SPREAD,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FIXED_INTEREST_RATE PAYMENT_FIXED_INTEREST_RATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_ID PAYMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_ID RECEPTION_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_TENOR PAYMENT_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_TENOR RECEPTION_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.PAYMENT_DAY_COUNT_CONVENTION_ID PAYMENT_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_DAY_COUNT_CONVENTION_ID RECEPTION_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_INTEREST_PAYMENT PAYMENT_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.RECEPTION_INTEREST_PAYMENT RECEPTION_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.PAYMENT_INTEREST_FIXING PAYMENT_INTEREST_FIXING,");
			aliases.append("IRSWAP_TRADE.RECEPTION_INTEREST_FIXING RECEPTION_INTEREST_FIXING,");
			aliases.append("IRSWAP_TRADE.MATURITY_TENOR IRSWAP_MATURITY_TENOR,");

			aliases.append("LOAN_DEPOSIT_TRADE.LOAN_DEPOSIT_TRADE_ID LOAN_DEPOSIT_TRADE_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.FIXED_RATE LOAN_DEPOSIT_FIXED_RATE,");
			aliases.append("LOAN_DEPOSIT_TRADE.FLOATING_RATE_INDEX_ID FLOATING_RATE_INDEX_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.FLOATING_RATE_INDEX_TENOR FLOATING_RATE_INDEX_TENOR,");
			aliases.append("LOAN_DEPOSIT_TRADE.DAY_COUNT_CONVENTION_ID LOAN_DEPOSIT_DAY_COUNT_CONVENTION_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.PAYMENT_FREQUENCY PAYMENT_FREQUENCY,");
			aliases.append("LOAN_DEPOSIT_TRADE.END_DATE END_DATE,");
			aliases.append("LOAN_DEPOSIT_TRADE.FIXING_PERIOD FIXING_PERIOD,");
			aliases.append("LOAN_DEPOSIT_TRADE.SPREAD SPREAD,");
			aliases.append("LOAN_DEPOSIT_TRADE.DIRECTION DIRECTION,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_PAYMENT LOAN_DEPOSIT_INTEREST_PAYMENT,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_FIXING LOAN_DEPOSIT_INTEREST_FIXING,");
			aliases.append("LOAN_DEPOSIT_TRADE.MATURITY MATURITY,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_TYPE INTEREST_TYPE,");
			aliases.append("LOAN_DEPOSIT_TRADE.COMPOUND_PERIOD COMPOUND_PERIOD,");

			aliases.append("COMMERCIAL_TRADE.COMMERCIAL_TRADE_ID COMMERCIAL_TRADE_ID,");
			aliases.append("COMMERCIAL_TRADE.DOCUMENT_REFERENCE DOCUMENT_REFERENCE,");

			aliases.append("FRA_TRADE.FRA_TRADE_ID FRA_TRADE_ID,");
			aliases.append("FRA_TRADE.START_DATE START_DATE,");
			aliases.append("FRA_TRADE.FIXED_RATE FRA_FIXED_RATE,");

			aliases.append("FUTURE_TRADE.FUTURE_TRADE_ID FUTURE_TRADE_ID,");
			aliases.append("FUTURE_TRADE.QUANTITY FUTURE_QUANTITY,");

			aliases.append("FXSWAP_TRADE.FXSWAP_TRADE_ID FXSWAP_TRADE_ID,");
			aliases.append("FXSWAP_TRADE.CURRENCY_ONE_ID FXSWAP_CURRENCY_ONE_ID,");
			aliases.append("FXSWAP_TRADE.SETTLEMENT_DATE_FORWARD SETTLEMENT_DATE_FORWARD,");
			aliases.append("FXSWAP_TRADE.AMOUNT_ONE_FORWARD AMOUNT_ONE_FORWARD,");
			aliases.append("FXSWAP_TRADE.AMOUNT_ONE_SPOT AMOUNT_ONE_SPOT,");
			aliases.append("FXSWAP_TRADE.AMOUNT_TWO_FORWARD AMOUNT_TWO_FORWARD,");

			aliases.append("FXSPOT_TRADE.FXSPOT_TRADE_ID FXSPOT_TRADE_ID,");
			aliases.append("FXSPOT_TRADE.CURRENCY_ONE_ID FXSPOT_CURRENCY_ONE_ID,");
			aliases.append("FXSPOT_TRADE.AMOUNT_ONE AMOUNT_ONE,");

			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.IRCAP_FLOOR_COLLAR_TRADE_ID IRCAP_FLOOR_COLLAR_TRADE_ID,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.CAP_STRIKE CAP_STRIKE,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.FLOOR_STRIKE FLOOR_STRIKE,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.IRFORWARD_TRADE_ID IRFORWARD_TRADE_ID,");

			aliases.append("FWD_TRADE.IRFORWARD_TRADE_ID FWD_TRADE_ID,");
			aliases.append("FWD_TRADE.MATURITY_DATE FWD_MATURITY_DATE,");
			aliases.append("FWD_TRADE.FREQUENCY FWD_FREQUENCY,");
			aliases.append("FWD_TRADE.REFERENCE_RATE_INDEX_ID FWD_REFERENCE_RATE_INDEX_ID,");
			aliases.append("FWD_TRADE.REFERENCE_RATE_INDEX_TENOR FWD_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("FWD_TRADE.DAY_COUNT_CONVENTION_ID FWD_DAY_COUNT_CONVENTION_ID,");
			aliases.append("FWD_TRADE.INTEREST_PAYMENT FWD_INTEREST_PAYMENT,");
			aliases.append("FWD_TRADE.INTEREST_FIXING FWD_INTEREST_FIXING,");

			aliases.append("IRFORWARD_TRADE.IRFORWARD_TRADE_ID IRFORWARD_TRADE_ID,");
			aliases.append("IRFORWARD_TRADE.MATURITY_DATE IRFORWARD_MATURITY_DATE,");
			aliases.append("IRFORWARD_TRADE.FREQUENCY IRFORWARD_FREQUENCY,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_ID IRFORWARD_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_TENOR IRFORWARD_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRFORWARD_TRADE.DAY_COUNT_CONVENTION_ID IRFORWARD_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRFORWARD_TRADE.INTEREST_PAYMENT IRFORWARD_INTEREST_PAYMENT,");
			aliases.append("IRFORWARD_TRADE.INTEREST_FIXING IRFORWARD_INTEREST_FIXING,");

			aliases.append("UNDERLYING_EQUITY.EQUITY_TRADE_ID UNDERLYING_EQUITY_TRADE_ID,");
			aliases.append("UNDERLYING_EQUITY.QUANTITY UNDERLYING_EQUITY_QUANTITY,");

			aliases.append("UNDERLYING_IRSWAP.IRSWAP_TRADE_ID UNDERLYING_IRSWAP_TRADE_ID,");
			aliases.append("UNDERLYING_IRSWAP.MATURITY_DATE UNDERLYING_IRSWAP_MATURITY_DATE,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_FREQUENCY UNDERLYING_IRSWAP_PAYMENT_FREQUENCY,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_FREQUENCY UNDERLYING_IRSWAP_RECEPTION_FREQUENCY,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_SPREAD UNDERLYING_IRSWAP_PAYMENT_SPREAD,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_SPREAD UNDERLYING_IRSWAP_RECEPTION_SPREAD,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_FIXED_INTEREST_RATE UNDERLYING_IRSWAP_PAYMENT_FIXED_INTEREST_RATE,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_REFERENCE_RATE_INDEX_ID UNDERLYING_IRSWAP_PAYMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_REFERENCE_RATE_INDEX_ID UNDERLYING_IRSWAP_RECEPTION_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_REFERENCE_RATE_INDEX_TENOR UNDERLYING_IRSWAP_PAYMENT_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_REFERENCE_RATE_INDEX_TENOR UNDERLYING_IRSWAP_RECEPTION_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_DAY_COUNT_CONVENTION_ID UNDERLYING_IRSWAP_PAYMENT_DAY_COUNT_CONVENTION_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_DAY_COUNT_CONVENTION_ID UNDERLYING_IRSWAP_RECEPTION_DAY_COUNT_CONVENTION_ID,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_INTEREST_PAYMENT UNDERLYING_IRSWAP_PAYMENT_INTEREST_PAYMENT,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_INTEREST_PAYMENT UNDERLYING_IRSWAP_RECEPTION_INTEREST_PAYMENT,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_INTEREST_FIXING UNDERLYING_IRSWAP_PAYMENT_INTEREST_FIXING,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_INTEREST_FIXING UNDERLYING_IRSWAP_RECEPTION_INTEREST_FIXING,");

			aliases.append("IRSWAP_OPTION_TRADE.IRSWAP_OPTION_TRADE_ID IRSWAP_OPTION_TRADE_ID,");
			aliases.append("IRSWAP_OPTION_TRADE.CASH_SETTLEMENT_AMOUNT CASH_SETTLEMENT_AMOUNT,");
			aliases.append(
					"IRSWAP_OPTION_TRADE.ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_ID ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"IRSWAP_OPTION_TRADE.ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_TENOR ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_TENOR,");

			aliases.append("UNDERLYING_FXSPOT.FXSPOT_TRADE_ID UNDERLYING_FXSPOT_TRADE_ID,");
			aliases.append("UNDERLYING_FXSPOT.CURRENCY_ONE_ID UNDERLYING_FXSPOT_CURRENCY_ONE_ID,");
			aliases.append("UNDERLYING_FXSPOT.AMOUNT_ONE UNDERLYING_FXSPOT_AMOUNT_ONE,");

			aliases.append("UND_EQUITY_TRADE.ID UND_EQUITY_ID,");
			aliases.append("UND_EQUITY_TRADE.BUY_SELL UND_EQUITY_BUY_SELL,");
			aliases.append("UND_EQUITY_TRADE.CREATION_TIME UND_EQUITY_CREATION_TIME,");
			aliases.append("UND_EQUITY_TRADE.TRADE_DATE UND_EQUITY_TRADE_DATE,");
			aliases.append("UND_EQUITY_TRADE.SETTLEMENT_DATE UND_EQUITY_SETTLEMENT_DATE,");
			aliases.append("UND_EQUITY_TRADE.PRODUCT_ID UND_EQUITY_PRODUCT_ID,");
			aliases.append("UND_EQUITY_TRADE.AMOUNT UND_EQUITY_AMOUNT,");
			aliases.append("UND_EQUITY_TRADE.COUNTERPARTY_ID UND_EQUITY_COUNTERPARTY_ID,");
			aliases.append("UND_EQUITY_TRADE.CURRENCY_ID UND_EQUITY_CURRENCY_ID,");
			aliases.append("UND_EQUITY_TRADE.BOOK_ID UND_EQUITY_BOOK_ID,");

			aliases.append("UND_FXSPOT_TRADE.ID UND_FXSPOT_ID,");
			aliases.append("UND_FXSPOT_TRADE.BUY_SELL UND_FXSPOT_BUY_SELL,");
			aliases.append("UND_FXSPOT_TRADE.CREATION_TIME UND_FXSPOT_CREATION_TIME,");
			aliases.append("UND_FXSPOT_TRADE.TRADE_DATE UND_FXSPOT_TRADE_DATE,");
			aliases.append("UND_FXSPOT_TRADE.SETTLEMENT_DATE UND_FXSPOT_SETTLEMENT_DATE,");
			aliases.append("UND_FXSPOT_TRADE.PRODUCT_ID UND_FXSPOT_PRODUCT_ID,");
			aliases.append("UND_FXSPOT_TRADE.AMOUNT UND_FXSPOT_AMOUNT,");
			aliases.append("UND_FXSPOT_TRADE.COUNTERPARTY_ID UND_FXSPOT_COUNTERPARTY_ID,");
			aliases.append("UND_FXSPOT_TRADE.CURRENCY_ID UND_FXSPOT_CURRENCY_ID,");
			aliases.append("UND_FXSPOT_TRADE.BOOK_ID UND_FXSPOT_BOOK_ID,");

			aliases.append("UND_IRSWAP_TRADE.ID UND_IRSWAP_ID,");
			aliases.append("UND_IRSWAP_TRADE.BUY_SELL UND_IRSWAP_BUY_SELL,");
			aliases.append("UND_IRSWAP_TRADE.CREATION_TIME UND_IRSWAP_CREATION_TIME,");
			aliases.append("UND_IRSWAP_TRADE.TRADE_DATE UND_IRSWAP_TRADE_DATE,");
			aliases.append("UND_IRSWAP_TRADE.SETTLEMENT_DATE UND_IRSWAP_SETTLEMENT_DATE,");
			aliases.append("UND_IRSWAP_TRADE.PRODUCT_ID UND_IRSWAP_PRODUCT_ID,");
			aliases.append("UND_IRSWAP_TRADE.AMOUNT UND_IRSWAP_AMOUNT,");
			aliases.append("UND_IRSWAP_TRADE.COUNTERPARTY_ID UND_IRSWAP_COUNTERPARTY_ID,");
			aliases.append("UND_IRSWAP_TRADE.CURRENCY_ID UND_IRSWAP_CURRENCY_ID,");
			aliases.append("UND_IRSWAP_TRADE.BOOK_ID UND_IRSWAP_BOOK_ID,");

			aliases.append("UND_IRFORWARD_TRADE.ID UND_IRFORWARD_ID,");
			aliases.append("UND_IRFORWARD_TRADE.BUY_SELL UND_IRFORWARD_BUY_SELL,");
			aliases.append("UND_IRFORWARD_TRADE.CREATION_TIME UND_IRFORWARD_CREATION_TIME,");
			aliases.append("UND_IRFORWARD_TRADE.TRADE_DATE UND_IRFORWARD_TRADE_DATE,");
			aliases.append("UND_IRFORWARD_TRADE.SETTLEMENT_DATE UND_IRFORWARD_SETTLEMENT_DATE,");
			aliases.append("UND_IRFORWARD_TRADE.PRODUCT_ID UND_IRFORWARD_PRODUCT_ID,");
			aliases.append("UND_IRFORWARD_TRADE.AMOUNT UND_IRFORWARD_AMOUNT,");
			aliases.append("UND_IRFORWARD_TRADE.COUNTERPARTY_ID UND_IRFORWARD_COUNTERPARTY_ID,");
			aliases.append("UND_IRFORWARD_TRADE.CURRENCY_ID UND_IRFORWARD_CURRENCY_ID,");
			aliases.append("UND_IRFORWARD_TRADE.BOOK_ID UND_IRFORWARD_BOOK_ID,");

			aliases.append("BOND_TRADE.BOND_TRADE_ID BOND_TRADE_ID,");
			aliases.append("BOND_TRADE.QUANTITY BOND_QUANTITY,");

			aliases.append("EQUITY_TRADE.EQUITY_TRADE_ID EQUITY_TRADE_ID,");
			aliases.append("EQUITY_TRADE.QUANTITY EQUITY_QUANTITY,");

			aliases.append("REPO_TRADE.REPO_TRADE_ID REPO_TRADE_ID,");
			aliases.append("REPO_TRADE.REPO_RATE REPO_RATE,");
			aliases.append("REPO_TRADE.MARGIN_RATE MARGIN_RATE,");
			aliases.append("REPO_TRADE.INDEX_ID INDEX_ID,");
			aliases.append("REPO_TRADE.INDEX_TENOR INDEX_TENOR,");
			aliases.append("REPO_TRADE.INDEX_OFFSET INDEX_OFFSET,");
			aliases.append("REPO_TRADE.RIGHT_OF_SUBSTITUTION RIGHT_OF_SUBSTITUTION,");
			aliases.append("REPO_TRADE.RIGHT_OF_REUSE RIGHT_OF_REUSE,");
			aliases.append("REPO_TRADE.CROSS_CURRENCY_COLLATERAL CROSS_CURRENCY_COLLATERAL,");
			aliases.append("REPO_TRADE.TERMINABLE_ON_DEMAND TERMINABLE_ON_DEMAND,");
			aliases.append("REPO_TRADE.NOTICE_PERIOD NOTICE_PERIOD,");
			aliases.append("REPO_TRADE.END_DATE REPO_END_DATE,");

			aliases.append("GCREPO_TRADE.GCREPO_TRADE_ID GCREPO_TRADE_ID,");
			aliases.append("GCREPO_TRADE.GCBASKET_ID GCBASKET_ID,");

			aliases.append("PARTIAL_TERMINATION.TRADE_ID TRADE_ID,");
			aliases.append("PARTIAL_TERMINATION.DATE DATE,");
			aliases.append("PARTIAL_TERMINATION.REDUCTION REDUCTION");

			return aliases.toString();
		}

		switch (productType) {
		case CCY_SWAP: {
			aliases.append("IRSWAP_TRADE.IRSWAP_TRADE_ID IRSWAP_TRADE_ID,");
			aliases.append("IRSWAP_TRADE.MATURITY_DATE IRSWAP_MATURITY_DATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FREQUENCY IRSWAP_PAYMENT_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.RECEPTION_FREQUENCY IRSWAP_RECEPTION_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.PAYMENT_SPREAD PAYMENT_SPREAD,");
			aliases.append("IRSWAP_TRADE.RECEPTION_SPREAD RECEPTION_SPREAD,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FIXED_INTEREST_RATE PAYMENT_FIXED_INTEREST_RATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_ID PAYMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_TENOR PAYMENT_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_ID RECEPTION_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_TENOR RECEPTION_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.PAYMENT_DAY_COUNT_CONVENTION_ID PAYMENT_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_DAY_COUNT_CONVENTION_ID RECEPTION_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_INTEREST_PAYMENT PAYMENT_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.RECEPTION_INTEREST_PAYMENT RECEPTION_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.MATURITY_TENOR IRSWAP_MATURITY_TENOR,");

			aliases.append("CCYSWAP_TRADE.CCYSWAP_TRADE_ID CCYSWAP_TRADE_ID,");
			aliases.append("CCYSWAP_TRADE.CURRENCY_TWO_ID CURRENCY_TWO_ID,");
			aliases.append("CCYSWAP_TRADE.NOTIONAL_AMOUNT_TWO NOTIONAL_AMOUNT_TWO");
			break;
		}
		case EQUITY_OPTION: {
			aliases.append("VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID VANILLA_OPTION_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.STYLE STYLE,");
			aliases.append("VANILLA_OPTION_TRADE.TYPE TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.STRIKE STRIKE,");
			aliases.append("VANILLA_OPTION_TRADE.MATURITY_DATE OPTION_MATURITY_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.EXERCISE_DATE EXERCISE_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID UNDERLYING_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_TYPE SETTLEMENT_TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_DATE_OFFSET SETTLEMENT_DATE_OFFSET,");
			aliases.append("VANILLA_OPTION_TRADE.QUANTITY OPTION_QUANTITY,");

			aliases.append("UNDERLYING_EQUITY.EQUITY_TRADE_ID UNDERLYING_EQUITY_TRADE_ID,");
			aliases.append("UNDERLYING_EQUITY.QUANTITY UNDERLYING_EQUITY_QUANTITY,");

			aliases.append("UND_EQUITY_TRADE.ID UND_EQUITY_ID,");
			aliases.append("UND_EQUITY_TRADE.BUY_SELL UND_EQUITY_BUY_SELL,");
			aliases.append("UND_EQUITY_TRADE.CREATION_TIME UND_EQUITY_CREATION_TIME,");
			aliases.append("UND_EQUITY_TRADE.TRADE_DATE UND_EQUITY_TRADE_DATE,");
			aliases.append("UND_EQUITY_TRADE.SETTLEMENT_DATE UND_EQUITY_SETTLEMENT_DATE,");
			aliases.append("UND_EQUITY_TRADE.PRODUCT_ID UND_EQUITY_PRODUCT_ID,");
			aliases.append("UND_EQUITY_TRADE.AMOUNT UND_EQUITY_AMOUNT,");
			aliases.append("UND_EQUITY_TRADE.COUNTERPARTY_ID UND_EQUITY_COUNTERPARTY_ID,");
			aliases.append("UND_EQUITY_TRADE.CURRENCY_ID UND_EQUITY_CURRENCY_ID,");
			aliases.append("UND_EQUITY_TRADE.BOOK_ID UND_EQUITY_BOOK_ID ");
			break;
		}
		case FXNDF: {
			aliases.append("FXNDF_TRADE.FXNDF_TRADE_ID FXNDF_TRADE_ID,");
			aliases.append("FXNDF_TRADE.NON_DELIVERABLE_CURRENCY_ID NON_DELIVERABLE_CURRENCY_ID,");
			aliases.append("FXNDF_TRADE.NDF_RATE NDF_RATE");
			break;
		}
		case IR_SWAP: {
			aliases.append("IRSWAP_TRADE.IRSWAP_TRADE_ID IRSWAP_TRADE_ID,");
			aliases.append("IRSWAP_TRADE.MATURITY_DATE IRSWAP_MATURITY_DATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FREQUENCY IRSWAP_PAYMENT_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.RECEPTION_FREQUENCY IRSWAP_RECEPTION_FREQUENCY,");
			aliases.append("IRSWAP_TRADE.PAYMENT_SPREAD PAYMENT_SPREAD,");
			aliases.append("IRSWAP_TRADE.RECEPTION_SPREAD RECEPTION_SPREAD,");
			aliases.append("IRSWAP_TRADE.PAYMENT_FIXED_INTEREST_RATE PAYMENT_FIXED_INTEREST_RATE,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_ID PAYMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_ID RECEPTION_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_REFERENCE_RATE_INDEX_TENOR PAYMENT_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.RECEPTION_REFERENCE_RATE_INDEX_TENOR RECEPTION_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRSWAP_TRADE.PAYMENT_DAY_COUNT_CONVENTION_ID PAYMENT_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.RECEPTION_DAY_COUNT_CONVENTION_ID RECEPTION_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRSWAP_TRADE.PAYMENT_INTEREST_PAYMENT PAYMENT_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.RECEPTION_INTEREST_PAYMENT RECEPTION_INTEREST_PAYMENT,");
			aliases.append("IRSWAP_TRADE.PAYMENT_INTEREST_FIXING PAYMENT_INTEREST_FIXING,");
			aliases.append("IRSWAP_TRADE.RECEPTION_INTEREST_FIXING RECEPTION_INTEREST_FIXING,");
			aliases.append("IRSWAP_TRADE.MATURITY_TENOR IRSWAP_MATURITY_TENOR");
			break;
		}
		case LOAN_DEPOSIT: {
			aliases.append("LOAN_DEPOSIT_TRADE.LOAN_DEPOSIT_TRADE_ID LOAN_DEPOSIT_TRADE_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.FIXED_RATE LOAN_DEPOSIT_FIXED_RATE,");
			aliases.append("LOAN_DEPOSIT_TRADE.FLOATING_RATE_INDEX_ID FLOATING_RATE_INDEX_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.FLOATING_RATE_INDEX_TENOR FLOATING_RATE_INDEX_TENOR,");
			aliases.append("LOAN_DEPOSIT_TRADE.DAY_COUNT_CONVENTION_ID LOAN_DEPOSIT_DAY_COUNT_CONVENTION_ID,");
			aliases.append("LOAN_DEPOSIT_TRADE.PAYMENT_FREQUENCY PAYMENT_FREQUENCY,");
			aliases.append("LOAN_DEPOSIT_TRADE.END_DATE END_DATE,");
			aliases.append("LOAN_DEPOSIT_TRADE.FIXING_PERIOD FIXING_PERIOD,");
			aliases.append("LOAN_DEPOSIT_TRADE.SPREAD SPREAD,");
			aliases.append("LOAN_DEPOSIT_TRADE.DIRECTION DIRECTION,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_PAYMENT INTEREST_PAYMENT,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_FIXING INTEREST_FIXING,");
			aliases.append("LOAN_DEPOSIT_TRADE.MATURITY MATURITY,");
			aliases.append("LOAN_DEPOSIT_TRADE.COMPOUND_PERIOD COMPOUND_PERIOD,");
			aliases.append("LOAN_DEPOSIT_TRADE.INTEREST_TYPE INTEREST_TYPE");
			break;
		}
		case COMMERCIAL: {
			aliases.append("COMMERCIAL_TRADE.COMMERCIAL_TRADE_ID COMMERCIAL_TRADE_ID,");
			aliases.append("COMMERCIAL_TRADE.DOCUMENT_REFERENCE DOCUMENT_REFERENCE");
			break;
		}
		case FRA: {
			aliases.append("IRFORWARD_TRADE.IRFORWARD_TRADE_ID IRFORWARD_TRADE_ID,");
			aliases.append("IRFORWARD_TRADE.MATURITY_DATE IRFORWARD_MATURITY_DATE,");
			aliases.append("IRFORWARD_TRADE.FREQUENCY IRFORWARD_FREQUENCY,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_ID IRFORWARD_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_TENOR IRFORWARD_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRFORWARD_TRADE.DAY_COUNT_CONVENTION_ID IRFORWARD_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRFORWARD_TRADE.INTEREST_PAYMENT IRFORWARD_INTEREST_PAYMENT,");
			aliases.append("IRFORWARD_TRADE.INTEREST_FIXING IRFORWARD_INTEREST_FIXING,");

			aliases.append("FRA_TRADE.FRA_TRADE_ID FRA_TRADE_ID,");
			aliases.append("FRA_TRADE.START_DATE START_DATE,");
			aliases.append("FRA_TRADE.FIXED_RATE FRA_FIXED_RATE");
			break;
		}
		case FUTURE: {
			aliases.append("IRFORWARD_TRADE.IRFORWARD_TRADE_ID IRFORWARD_TRADE_ID,");
			aliases.append("IRFORWARD_TRADE.MATURITY_DATE IRFORWARD_MATURITY_DATE,");
			aliases.append("IRFORWARD_TRADE.FREQUENCY IRFORWARD_FREQUENCY,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_ID IRFORWARD_REFERENCE_RATE_INDEX_ID,");
			aliases.append("IRFORWARD_TRADE.REFERENCE_RATE_INDEX_TENOR IRFORWARD_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("IRFORWARD_TRADE.DAY_COUNT_CONVENTION_ID IRFORWARD_DAY_COUNT_CONVENTION_ID,");
			aliases.append("IRFORWARD_TRADE.INTEREST_PAYMENT IRFORWARD_INTEREST_PAYMENT,");
			aliases.append("IRFORWARD_TRADE.INTEREST_FIXING IRFORWARD_INTEREST_FIXING,");

			aliases.append("FUTURE_TRADE.FUTURE_TRADE_ID FUTURE_TRADE_ID,");
			aliases.append("FUTURE_TRADE.QUANTITY FUTURE_QUANTITY");
			break;
		}
		case BOND: {
			aliases.append("BOND_TRADE.BOND_TRADE_ID BOND_TRADE_ID,");
			aliases.append("BOND_TRADE.QUANTITY BOND_QUANTITY");
			break;
		}
		case EQUITY: {
			aliases.append("EQUITY_TRADE.EQUITY_TRADE_ID EQUITY_TRADE_ID,");
			aliases.append("EQUITY_TRADE.QUANTITY EQUITY_QUANTITY");
			break;
		}
		case GC_REPO: {
			aliases.append("REPO_TRADE.REPO_TRADE_ID REPO_TRADE_ID,");
			aliases.append("REPO_TRADE.REPO_RATE REPO_RATE,");
			aliases.append("REPO_TRADE.MARGIN_RATE MARGIN_RATE,");
			aliases.append("REPO_TRADE.INDEX_ID INDEX_ID,");
			aliases.append("REPO_TRADE.INDEX_TENOR INDEX_TENOR,");
			aliases.append("REPO_TRADE.INDEX_OFFSET INDEX_OFFSET,");
			aliases.append("REPO_TRADE.RIGHT_OF_SUBSTITUTION RIGHT_OF_SUBSTITUTION,");
			aliases.append("REPO_TRADE.RIGHT_OF_REUSE RIGHT_OF_REUSE,");
			aliases.append("REPO_TRADE.CROSS_CURRENCY_COLLATERAL CROSS_CURRENCY_COLLATERAL,");
			aliases.append("REPO_TRADE.TERMINABLE_ON_DEMAND TERMINABLE_ON_DEMAND,");
			aliases.append("REPO_TRADE.NOTICE_PERIOD NOTICE_PERIOD,");
			aliases.append("REPO_TRADE.END_DATE REPO_END_DATE,");

			aliases.append("GCREPO_TRADE.GCREPO_TRADE_ID GCREPO_TRADE_ID,");
			aliases.append("GCREPO_TRADE.GCBASKET_ID GCBASKET_ID,");

			aliases.append("PARTIAL_TERMINATION.TRADE_ID TRADE_ID,");
			aliases.append("PARTIAL_TERMINATION.DATE DATE,");
			aliases.append("PARTIAL_TERMINATION.REDUCTION REDUCTION");
			break;
		}
		case SPECIFIC_REPO: {
			aliases.append("REPO_TRADE.REPO_TRADE_ID REPO_TRADE_ID,");
			aliases.append("REPO_TRADE.REPO_RATE REPO_RATE,");
			aliases.append("REPO_TRADE.MARGIN_RATE MARGIN_RATE,");
			aliases.append("REPO_TRADE.INDEX_ID INDEX_ID,");
			aliases.append("REPO_TRADE.INDEX_TENOR INDEX_TENOR,");
			aliases.append("REPO_TRADE.INDEX_OFFSET INDEX_OFFSET,");
			aliases.append("REPO_TRADE.RIGHT_OF_SUBSTITUTION RIGHT_OF_SUBSTITUTION,");
			aliases.append("REPO_TRADE.RIGHT_OF_REUSE RIGHT_OF_REUSE,");
			aliases.append("REPO_TRADE.CROSS_CURRENCY_COLLATERAL CROSS_CURRENCY_COLLATERAL,");
			aliases.append("REPO_TRADE.TERMINABLE_ON_DEMAND TERMINABLE_ON_DEMAND,");
			aliases.append("REPO_TRADE.NOTICE_PERIOD NOTICE_PERIOD,");
			aliases.append("REPO_TRADE.END_DATE REPO_END_DATE,");

			aliases.append("PARTIAL_TERMINATION.TRADE_ID TRADE_ID,");
			aliases.append("PARTIAL_TERMINATION.DATE DATE,");
			aliases.append("PARTIAL_TERMINATION.REDUCTION REDUCTION");
			break;
		}
		case FX_OPTION: {
			aliases.append("VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID VANILLA_OPTION_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.STYLE STYLE,");
			aliases.append("VANILLA_OPTION_TRADE.TYPE TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.STRIKE STRIKE,");
			aliases.append("VANILLA_OPTION_TRADE.MATURITY_DATE OPTION_MATURITY_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.EXERCISE_DATE EXERCISE_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID UNDERLYING_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_TYPE SETTLEMENT_TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_DATE_OFFSET SETTLEMENT_DATE_OFFSET,");

			aliases.append("UNDERLYING_FXSPOT.FXSPOT_TRADE_ID UNDERLYING_FXSPOT_TRADE_ID,");
			aliases.append("UNDERLYING_FXSPOT.CURRENCY_ONE_ID UNDERLYING_FXSPOT_CURRENCY_ONE_ID,");
			aliases.append("UNDERLYING_FXSPOT.AMOUNT_ONE UNDERLYING_FXSPOT_AMOUNT_ONE, ");

			aliases.append("UND_FXSPOT_TRADE.ID UND_FXSPOT_ID,");
			aliases.append("UND_FXSPOT_TRADE.BUY_SELL UND_FXSPOT_BUY_SELL,");
			aliases.append("UND_FXSPOT_TRADE.CREATION_TIME UND_FXSPOT_CREATION_TIME,");
			aliases.append("UND_FXSPOT_TRADE.TRADE_DATE UND_FXSPOT_TRADE_DATE,");
			aliases.append("UND_FXSPOT_TRADE.SETTLEMENT_DATE UND_FXSPOT_SETTLEMENT_DATE,");
			aliases.append("UND_FXSPOT_TRADE.PRODUCT_ID UND_FXSPOT_PRODUCT_ID,");
			aliases.append("UND_FXSPOT_TRADE.AMOUNT UND_FXSPOT_AMOUNT,");
			aliases.append("UND_FXSPOT_TRADE.COUNTERPARTY_ID UND_FXSPOT_COUNTERPARTY_ID,");
			aliases.append("UND_FXSPOT_TRADE.CURRENCY_ID UND_FXSPOT_CURRENCY_ID,");
			aliases.append("UND_FXSPOT_TRADE.BOOK_ID UND_FXSPOT_BOOK_ID");
			break;
		}
		case FX_SWAP: {
			aliases.append("FXSWAP_TRADE.FXSWAP_TRADE_ID FXSWAP_TRADE_ID,");
			aliases.append("FXSWAP_TRADE.CURRENCY_ONE_ID FXSWAP_CURRENCY_ONE_ID,");
			aliases.append("FXSWAP_TRADE.SETTLEMENT_DATE_FORWARD SETTLEMENT_DATE_FORWARD,");
			aliases.append("FXSWAP_TRADE.AMOUNT_ONE_FORWARD AMOUNT_ONE_FORWARD,");
			aliases.append("FXSWAP_TRADE.AMOUNT_ONE_SPOT AMOUNT_ONE_SPOT,");
			aliases.append("FXSWAP_TRADE.AMOUNT_TWO_FORWARD AMOUNT_TWO_FORWARD ");
			break;
		}
		case FX: {
			aliases.append("FXSPOT_TRADE.FXSPOT_TRADE_ID FXSPOT_TRADE_ID,");
			aliases.append("FXSPOT_TRADE.CURRENCY_ONE_ID FXSPOT_CURRENCY_ONE_ID,");
			aliases.append("FXSPOT_TRADE.AMOUNT_ONE AMOUNT_ONE ");
			break;
		}
		case IR_CAP_FLOOR_COLLAR: {
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.IRCAP_FLOOR_COLLAR_TRADE_ID IRCAP_FLOOR_COLLAR_TRADE_ID,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.CAP_STRIKE CAP_STRIKE,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.FLOOR_STRIKE FLOOR_STRIKE,");
			aliases.append("IRCAP_FLOOR_COLLAR_TRADE.IRFORWARD_TRADE_ID IRFORWARD_TRADE_ID,");

			aliases.append("FWD_TRADE.IRFORWARD_TRADE_ID FWD_TRADE_ID,");
			aliases.append("FWD_TRADE.MATURITY_DATE FWD_MATURITY_DATE,");
			aliases.append("FWD_TRADE.FREQUENCY FWD_FREQUENCY,");
			aliases.append("FWD_TRADE.REFERENCE_RATE_INDEX_ID FWD_REFERENCE_RATE_INDEX_ID,");
			aliases.append("FWD_TRADE.REFERENCE_RATE_INDEX_TENOR FWD_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append("FWD_TRADE.DAY_COUNT_CONVENTION_ID FWD_DAY_COUNT_CONVENTION_ID,");
			aliases.append("FWD_TRADE.INTEREST_PAYMENT FWD_INTEREST_PAYMENT,");
			aliases.append("FWD_TRADE.INTEREST_FIXING FWD_INTEREST_FIXING,");

			aliases.append("UND_IRFORWARD_TRADE.ID UND_IRFORWARD_ID,");
			aliases.append("UND_IRFORWARD_TRADE.BUY_SELL UND_IRFORWARD_BUY_SELL,");
			aliases.append("UND_IRFORWARD_TRADE.CREATION_TIME UND_IRFORWARD_CREATION_TIME,");
			aliases.append("UND_IRFORWARD_TRADE.TRADE_DATE UND_IRFORWARD_TRADE_DATE,");
			aliases.append("UND_IRFORWARD_TRADE.SETTLEMENT_DATE UND_IRFORWARD_SETTLEMENT_DATE,");
			aliases.append("UND_IRFORWARD_TRADE.PRODUCT_ID UND_IRFORWARD_PRODUCT_ID,");
			aliases.append("UND_IRFORWARD_TRADE.AMOUNT UND_IRFORWARD_AMOUNT,");
			aliases.append("UND_IRFORWARD_TRADE.COUNTERPARTY_ID UND_IRFORWARD_COUNTERPARTY_ID,");
			aliases.append("UND_IRFORWARD_TRADE.CURRENCY_ID UND_IRFORWARD_CURRENCY_ID,");
			aliases.append("UND_IRFORWARD_TRADE.BOOK_ID UND_IRFORWARD_BOOK_ID ");
			break;
		}
		case IR_SWAP_OPTION: {
			aliases.append("VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID VANILLA_OPTION_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.STYLE STYLE,");
			aliases.append("VANILLA_OPTION_TRADE.TYPE TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.STRIKE STRIKE,");
			aliases.append("VANILLA_OPTION_TRADE.MATURITY_DATE OPTION_MATURITY_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.EXERCISE_DATE EXERCISE_DATE,");
			aliases.append("VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID UNDERLYING_TRADE_ID,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_TYPE SETTLEMENT_TYPE,");
			aliases.append("VANILLA_OPTION_TRADE.SETTLEMENT_DATE_OFFSET SETTLEMENT_DATE_OFFSET,");

			aliases.append("UNDERLYING_IRSWAP.IRSWAP_TRADE_ID UNDERLYING_IRSWAP_TRADE_ID,");
			aliases.append("UNDERLYING_IRSWAP.MATURITY_DATE UNDERLYING_IRSWAP_MATURITY_DATE,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_FREQUENCY UNDERLYING_IRSWAP_PAYMENT_FREQUENCY,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_FREQUENCY UNDERLYING_IRSWAP_RECEPTION_FREQUENCY,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_SPREAD UNDERLYING_IRSWAP_PAYMENT_SPREAD,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_SPREAD UNDERLYING_IRSWAP_RECEPTION_SPREAD,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_FIXED_INTEREST_RATE UNDERLYING_IRSWAP_PAYMENT_FIXED_INTEREST_RATE,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_REFERENCE_RATE_INDEX_ID UNDERLYING_IRSWAP_PAYMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_REFERENCE_RATE_INDEX_ID UNDERLYING_IRSWAP_RECEPTION_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_REFERENCE_RATE_INDEX_TENOR UNDERLYING_IRSWAP_PAYMENT_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_REFERENCE_RATE_INDEX_TENOR UNDERLYING_IRSWAP_RECEPTION_REFERENCE_RATE_INDEX_TENOR,");
			aliases.append(
					"UNDERLYING_IRSWAP.PAYMENT_DAY_COUNT_CONVENTION_ID UNDERLYING_IRSWAP_PAYMENT_DAY_COUNT_CONVENTION_ID,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_DAY_COUNT_CONVENTION_ID UNDERLYING_IRSWAP_RECEPTION_DAY_COUNT_CONVENTION_ID,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_INTEREST_PAYMENT UNDERLYING_IRSWAP_PAYMENT_INTEREST_PAYMENT,");
			aliases.append(
					"UNDERLYING_IRSWAP.RECEPTION_INTEREST_PAYMENT UNDERLYING_IRSWAP_RECEPTION_INTEREST_PAYMENT,");
			aliases.append("UNDERLYING_IRSWAP.PAYMENT_INTEREST_FIXING UNDERLYING_IRSWAP_PAYMENT_INTEREST_FIXING,");
			aliases.append("UNDERLYING_IRSWAP.RECEPTION_INTEREST_FIXING UNDERLYING_IRSWAP_RECEPTION_INTEREST_FIXING,");

			aliases.append("UND_IRSWAP_TRADE.ID UND_IRSWAP_ID,");
			aliases.append("UND_IRSWAP_TRADE.BUY_SELL UND_IRSWAP_BUY_SELL,");
			aliases.append("UND_IRSWAP_TRADE.CREATION_TIME UND_IRSWAP_CREATION_TIME,");
			aliases.append("UND_IRSWAP_TRADE.TRADE_DATE UND_IRSWAP_TRADE_DATE,");
			aliases.append("UND_IRSWAP_TRADE.SETTLEMENT_DATE UND_IRSWAP_SETTLEMENT_DATE,");
			aliases.append("UND_IRSWAP_TRADE.PRODUCT_ID UND_IRSWAP_PRODUCT_ID,");
			aliases.append("UND_IRSWAP_TRADE.AMOUNT UND_IRSWAP_AMOUNT,");
			aliases.append("UND_IRSWAP_TRADE.COUNTERPARTY_ID UND_IRSWAP_COUNTERPARTY_ID,");
			aliases.append("UND_IRSWAP_TRADE.CURRENCY_ID UND_IRSWAP_CURRENCY_ID,");
			aliases.append("UND_IRSWAP_TRADE.BOOK_ID UND_IRSWAP_BOOK_ID,");

			aliases.append("IRSWAP_OPTION_TRADE.IRSWAP_OPTION_TRADE_ID IRSWAP_OPTION_TRADE_ID,");
			aliases.append("IRSWAP_OPTION_TRADE.CASH_SETTLEMENT_AMOUNT CASH_SETTLEMENT_AMOUNT,");
			aliases.append(
					"IRSWAP_OPTION_TRADE.ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_ID ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_ID,");
			aliases.append(
					"IRSWAP_OPTION_TRADE.ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_TENOR ALTERNATIVE_CASH_SETTLEMENT_REFERENCE_RATE_INDEX_TENOR");
			break;
		}
		}
		return aliases.toString();
	}

	private static String buildJoin(String productType) {
		String where = WHERE;
		switch (productType) {
		case GC_REPO: {
			where = " LEFT OUTER JOIN PARTIAL_TERMINATION ON REPO_TRADE.REPO_TRADE_ID = PARTIAL_TERMINATION.TRADE_ID"
					+ where;
			where += ID_FIELD.getFullName()
					+ " = REPO_TRADE.REPO_TRADE_ID AND REPO_TRADE.REPO_TRADE_ID = GCREPO_TRADE.GCREPO_TRADE_ID";
			break;
		}
		case SPECIFIC_REPO: {
			where = " LEFT OUTER JOIN PARTIAL_TERMINATION ON REPO_TRADE.REPO_TRADE_ID = PARTIAL_TERMINATION.TRADE_ID"
					+ where;
			where += ID_FIELD.getFullName() + " = REPO_TRADE.REPO_TRADE_ID";
			break;
		}
		case CCY_SWAP: {
			where += ID_FIELD.getFullName()
					+ " = IRSWAP_TRADE.IRSWAP_TRADE_ID AND IRSWAP_TRADE.IRSWAP_TRADE_ID=CCYSWAP_TRADE.CCYSWAP_TRADE_ID";
			break;
		}
		case EQUITY_OPTION: {
			where += ID_FIELD.getFullName()
					+ " = VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID AND VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_EQUITY.EQUITY_TRADE_ID AND UNDERLYING_EQUITY.EQUITY_TRADE_ID=UND_EQUITY_TRADE.ID";
			break;
		}
		case FXNDF: {
			where += ID_FIELD.getFullName() + " = FXNDF_TRADE.FXNDF_TRADE_ID";
			break;
		}
		case IR_SWAP: {
			where += ID_FIELD.getFullName() + " = IRSWAP_TRADE.IRSWAP_TRADE_ID";
			break;
		}
		case LOAN_DEPOSIT: {
			where += ID_FIELD.getFullName() + " = LOAN_DEPOSIT_TRADE.LOAN_DEPOSIT_TRADE_ID";
			break;
		}
		case COMMERCIAL: {
			where += ID_FIELD.getFullName() + " = COMMERCIAL_TRADE.COMMERCIAL_TRADE_ID";
			break;
		}
		case FRA: {
			where += ID_FIELD.getFullName()
					+ " = IRFORWARD_TRADE.IRFORWARD_TRADE_ID AND IRFORWARD_TRADE.IRFORWARD_TRADE_ID = FRA_TRADE.FRA_TRADE_ID";
			break;
		}
		case FUTURE: {
			where += ID_FIELD.getFullName()
					+ " = IRFORWARD_TRADE.IRFORWARD_TRADE_ID AND IRFORWARD_TRADE.IRFORWARD_TRADE_ID = FUTURE_TRADE.FUTURE_TRADE_ID";
			break;
		}
		case FX_OPTION: {
			where += ID_FIELD.getFullName()
					+ " = VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID AND VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_FXSPOT.FXSPOT_TRADE_ID AND UNDERLYING_FXSPOT.FXSPOT_TRADE_ID=UND_FXSPOT_TRADE.ID";
			break;
		}
		case FX_SWAP: {
			where += ID_FIELD.getFullName() + " = FXSWAP_TRADE.FXSWAP_TRADE_ID";
			break;
		}
		case BOND: {
			where += ID_FIELD.getFullName() + "= BOND_TRADE.BOND_TRADE_ID";
			break;
		}
		case EQUITY: {
			where += ID_FIELD.getFullName() + " = EQUITY_TRADE.EQUITY_TRADE_ID";
			break;
		}
		case FX: {
			where += ID_FIELD.getFullName() + " = FXSPOT_TRADE.FXSPOT_TRADE_ID";
			break;
		}
		case IR_CAP_FLOOR_COLLAR: {
			where += ID_FIELD.getFullName()
					+ " = IRCAP_FLOOR_COLLAR_TRADE.IRCAP_FLOOR_COLLAR_TRADE_ID AND IRCAP_FLOOR_COLLAR_TRADE.IRFORWARD_TRADE_ID = FWD_TRADE.IRFORWARD_TRADE_ID AND FWD_TRADE.IRFORWARD_TRADE_ID = UND_IRFORWARD_TRADE.ID ";
			break;
		}
		case IR_SWAP_OPTION: {
			where += ID_FIELD.getFullName()
					+ " = VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID AND VANILLA_OPTION_TRADE.UNDERLYING_TRADE_ID = UNDERLYING_IRSWAP.IRSWAP_TRADE_ID AND UNDERLYING_IRSWAP.IRSWAP_TRADE_ID = UND_IRSWAP_TRADE.ID AND VANILLA_OPTION_TRADE.VANILLA_OPTION_TRADE_ID = IRSWAP_OPTION_TRADE.IRSWAP_OPTION_TRADE_ID";
			break;
		}
		}
		return where;
	}

	private static String getTableNameByProductType(String productType) {
		if (productType == null) {
			return null;
		}
		switch (productType) {
		case CCY_SWAP:
			return "CCYSWAP_TRADE, IRSWAP_TRADE";
		case EQUITY_OPTION:
			return "VANILLA_OPTION_TRADE, EQUITY_TRADE UNDERLYING_EQUITY, TRADE UND_EQUITY_TRADE";
		case GC_REPO:
			return "GCREPO_TRADE, REPO_TRADE";
		case SPECIFIC_REPO:
			return "REPO_TRADE";
		case FXNDF:
			return "FXNDF_TRADE";
		case IR_SWAP:
			return "IRSWAP_TRADE";
		case LOAN_DEPOSIT:
			return "LOAN_DEPOSIT_TRADE";
		case COMMERCIAL:
			return "COMMERCIAL_TRADE";
		case FRA:
			return "FRA_TRADE, IRFORWARD_TRADE";
		case FUTURE:
			return "FUTURE_TRADE, IRFORWARD_TRADE";
		case BOND:
			return "BOND_TRADE";
		case EQUITY:
			return "EQUITY_TRADE";
		case FX_OPTION:
			return "VANILLA_OPTION_TRADE, FXSPOT_TRADE UNDERLYING_FXSPOT, TRADE UND_FXSPOT_TRADE";
		case FX_SWAP:
			return "FXSWAP_TRADE";
		case FX:
			return "FXSPOT_TRADE";
		case IR_CAP_FLOOR_COLLAR:
			return "IRCAP_FLOOR_COLLAR_TRADE, IRFORWARD_TRADE FWD_TRADE, TRADE UND_IRFORWARD_TRADE";
		case IR_SWAP_OPTION:
			return "VANILLA_OPTION_TRADE, IRSWAP_TRADE UNDERLYING_IRSWAP, TRADE UND_IRSWAP_TRADE, IRSWAP_OPTION_TRADE";
		}

		return null;
	}

	/**
	 * @deprecated Use {@link #getAllTradesSet()} instead (will be renamed to
	 *             {@code getAllTrades} once this method is removed).
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	public static List<Trade<? extends Product>> getAllTrades() {
		return getTradesByDates(null, null, null, null);
	}

	public static Set<Trade<? extends Product>> getAllTradesSet() {
		return getTradesSetByDates(null, null, null, null);
	}

}