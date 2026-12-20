package org.eclipse.tradista.security.equityoption.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.EXCHANGE_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.MULTIPLIER;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.QUANTITY;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daterule.service.DateRuleSQL;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.trade.model.OptionTrade.SettlementType;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
import org.eclipse.tradista.security.equityoption.model.EquityOptionContractSpecification;

/********************************************************************************
 * Copyright (c) 2017 Olivier Asuncion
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

public class EquityOptionContractSpecificationSQL {

	public static final Table EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE = new Table(
			"EQUITY_OPTION_CONTRACT_SPECIFICATION");
	public static final Field ID_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField(ID);
	public static final Field NAME_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField(NAME);
	public static final Field STYLE_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField("STYLE");
	public static final Field QUANTITY_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField(QUANTITY);
	public static final Field SETTLEMENT_TYPE_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE
			.addField("SETTLEMENT_TYPE");
	public static final Field SETTLEMENT_DATE_OFFSET_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE
			.addField("SETTLEMENT_DATE_OFFSET");
	public static final Field MATURITY_DATES_DATE_RULE_ID_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE
			.addField("MATURITY_DATES_DATE_RULE_ID");
	public static final Field MULTIPLIER_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField(MULTIPLIER);
	public static final Field PREMIUM_CURRENCY_ID_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE
			.addField("PREMIUM_CURRENCY_ID");
	public static final Field EXCHANGE_ID_FIELD = EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE.addField(EXCHANGE_ID);

	public static long saveEquityOptionContractSpecification(EquityOptionContractSpecification eocs) {
		long equityOptionContractSpecificationId = 0;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveEquityOptionContractSpecification = (eocs.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE,
								NAME_FIELD, STYLE_FIELD, QUANTITY_FIELD, SETTLEMENT_TYPE_FIELD,
								SETTLEMENT_DATE_OFFSET_FIELD, MATURITY_DATES_DATE_RULE_ID_FIELD, MULTIPLIER_FIELD,
								PREMIUM_CURRENCY_ID_FIELD, EXCHANGE_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
								EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE, NAME_FIELD, STYLE_FIELD, QUANTITY_FIELD,
								SETTLEMENT_TYPE_FIELD, SETTLEMENT_DATE_OFFSET_FIELD, MATURITY_DATES_DATE_RULE_ID_FIELD,
								MULTIPLIER_FIELD, PREMIUM_CURRENCY_ID_FIELD, EXCHANGE_ID_FIELD)) {
			if (eocs.getId() != 0) {
				stmtSaveEquityOptionContractSpecification.setLong(10, eocs.getId());
			}
			stmtSaveEquityOptionContractSpecification.setString(1, eocs.getName());
			stmtSaveEquityOptionContractSpecification.setString(2, eocs.getStyle().name());
			stmtSaveEquityOptionContractSpecification.setBigDecimal(3, eocs.getQuantity());
			stmtSaveEquityOptionContractSpecification.setString(4, eocs.getSettlementType().name());
			stmtSaveEquityOptionContractSpecification.setShort(5, eocs.getSettlementDateOffset());
			stmtSaveEquityOptionContractSpecification.setLong(6, eocs.getMaturityDatesDateRule().getId());
			stmtSaveEquityOptionContractSpecification.setBigDecimal(7, eocs.getMultiplier());
			stmtSaveEquityOptionContractSpecification.setLong(8, eocs.getPremiumCurrency().getId());
			stmtSaveEquityOptionContractSpecification.setLong(9, eocs.getExchange().getId());

			stmtSaveEquityOptionContractSpecification.executeUpdate();

			if (eocs.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveEquityOptionContractSpecification.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						equityOptionContractSpecificationId = generatedKeys.getLong(1);
					} else {
						throw new SQLException(
								"Creation of equity option contract specification failed, no generated key obtained.");
					}
				}
			} else {
				equityOptionContractSpecificationId = eocs.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		eocs.setId(equityOptionContractSpecificationId);
		return equityOptionContractSpecificationId;
	}

	public static Set<EquityOptionContractSpecification> getAllEquityOptionContractSpecifications() {
		Set<EquityOptionContractSpecification> equityOptionContractSpecifications = null;

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllEquityOptionContractSpecifications = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE));
				ResultSet results = stmtGetAllEquityOptionContractSpecifications.executeQuery()) {
			while (results.next()) {
				if (equityOptionContractSpecifications == null) {
					equityOptionContractSpecifications = new HashSet<>();
				}
				equityOptionContractSpecifications.add(buildEquityOptionContractSpecification(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return equityOptionContractSpecifications;
	}

	public static EquityOptionContractSpecification getEquityOptionContractSpecificationById(long id) {
		EquityOptionContractSpecification equityOptionContractSpecification = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetEquityOptionContractSpecificationById = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetEquityOptionContractSpecificationById.setLong(1, id);
			try (ResultSet results = stmtGetEquityOptionContractSpecificationById.executeQuery()) {
				while (results.next()) {
					equityOptionContractSpecification = buildEquityOptionContractSpecification(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return equityOptionContractSpecification;
	}

	public static EquityOptionContractSpecification getEquityOptionContractSpecificationByName(String name) {
		EquityOptionContractSpecification equityOptionContractSpecification = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(EQUITY_OPTION_CONTRACT_SPECIFICATION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, NAME_FIELD);

		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetEquityOptionContractSpecificationByName = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetEquityOptionContractSpecificationByName.setString(1, name);
			try (ResultSet results = stmtGetEquityOptionContractSpecificationByName.executeQuery()) {
				while (results.next()) {
					equityOptionContractSpecification = buildEquityOptionContractSpecification(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return equityOptionContractSpecification;
	}

	private static EquityOptionContractSpecification buildEquityOptionContractSpecification(ResultSet results)
			throws SQLException {
		EquityOptionContractSpecification equityOptionContractSpecification = new EquityOptionContractSpecification(
				results.getString(NAME_FIELD.getName()));
		equityOptionContractSpecification.setId(results.getLong(ID_FIELD.getName()));
		equityOptionContractSpecification.setQuantity(results.getBigDecimal(QUANTITY_FIELD.getName()));
		equityOptionContractSpecification
				.setExchange(ExchangeSQL.getExchangeById(results.getLong(EXCHANGE_ID_FIELD.getName())));
		equityOptionContractSpecification
				.setStyle(VanillaOptionTrade.Style.valueOf(results.getString(STYLE_FIELD.getName())));
		equityOptionContractSpecification
				.setSettlementType(SettlementType.valueOf(results.getString(SETTLEMENT_TYPE_FIELD.getName())));
		equityOptionContractSpecification
				.setSettlementDateOffset(results.getShort(SETTLEMENT_DATE_OFFSET_FIELD.getName()));
		equityOptionContractSpecification.setMaturityDatesDateRule(
				DateRuleSQL.getDateRuleById(results.getLong(MATURITY_DATES_DATE_RULE_ID_FIELD.getName())));
		equityOptionContractSpecification.setMultiplier(results.getBigDecimal(MULTIPLIER_FIELD.getName()));
		equityOptionContractSpecification
				.setPremiumCurrency(CurrencySQL.getCurrencyById(results.getLong(PREMIUM_CURRENCY_ID_FIELD.getName())));
		return equityOptionContractSpecification;
	}

}