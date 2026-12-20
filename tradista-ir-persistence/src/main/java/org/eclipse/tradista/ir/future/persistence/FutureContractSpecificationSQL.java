package org.eclipse.tradista.ir.future.persistence;

import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.CURRENCY_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.EXCHANGE_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.NAME;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.REFERENCE_RATE_INDEX_ID;
import static org.eclipse.tradista.core.common.persistence.util.TradistaDBConstants.REFERENCE_RATE_INDEX_TENOR;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.util.Field;
import org.eclipse.tradista.core.common.persistence.util.Table;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.daterule.service.DateRuleSQL;
import org.eclipse.tradista.core.daycountconvention.persistence.DayCountConventionSQL;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.ir.future.model.FutureContractSpecification;

/********************************************************************************
 * Copyright (c) 2016 Olivier Asuncion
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

public class FutureContractSpecificationSQL {

	public static final Table FUTURE_CONTRACT_SPECIFICATION_TABLE = new Table("FUTURE_CONTRACT_SPECIFICATION");
	public static final Field ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE.addField(ID);
	public static final Field REFERENCE_RATE_INDEX_ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE
			.addField(REFERENCE_RATE_INDEX_ID);
	public static final Field REFERENCE_RATE_INDEX_TENOR_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE
			.addField(REFERENCE_RATE_INDEX_TENOR);
	public static final Field DAY_COUNT_CONVENTION_ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE
			.addField("DAY_COUNT_CONVENTION_ID");
	public static final Field NOTIONAL_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE.addField("NOTIONAL");
	public static final Field CURRENCY_ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE.addField(CURRENCY_ID);
	public static final Field NAME_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE.addField(NAME);
	public static final Field EXCHANGE_ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE.addField(EXCHANGE_ID);
	public static final Field MATURITY_DATES_DATE_RULE_ID_FIELD = FUTURE_CONTRACT_SPECIFICATION_TABLE
			.addField("MATURITY_DATES_DATE_RULE_ID");

	public static FutureContractSpecification getFutureContractSpecificationById(long id) {
		FutureContractSpecification spec = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(FUTURE_CONTRACT_SPECIFICATION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, ID_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFutureContractSpecificationById = con.prepareStatement(sqlQuery.toString())) {
			stmtGetFutureContractSpecificationById.setLong(1, id);
			try (ResultSet results = stmtGetFutureContractSpecificationById.executeQuery()) {
				while (results.next()) {
					spec = buildFutureContractSpecification(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return spec;
	}

	public static FutureContractSpecification getFutureContractSpecificationByName(String name) {
		FutureContractSpecification spec = null;
		StringBuilder sqlQuery = new StringBuilder(
				TradistaDBUtil.buildSelectQuery(FUTURE_CONTRACT_SPECIFICATION_TABLE));
		TradistaDBUtil.addParameterizedFilter(sqlQuery, NAME_FIELD);
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetFutureContractSpecificationByName = con
						.prepareStatement(sqlQuery.toString())) {
			stmtGetFutureContractSpecificationByName.setString(1, name);
			try (ResultSet results = stmtGetFutureContractSpecificationByName.executeQuery()) {
				while (results.next()) {
					spec = buildFutureContractSpecification(results);
				}
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return spec;
	}

	public static Set<FutureContractSpecification> getAllFutureContractSpecifications() {
		Set<FutureContractSpecification> specs = new TreeSet<>();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtGetAllFutureContractSpecifications = con
						.prepareStatement(TradistaDBUtil.buildSelectQuery(FUTURE_CONTRACT_SPECIFICATION_TABLE));
				ResultSet results = stmtGetAllFutureContractSpecifications.executeQuery()) {
			while (results.next()) {
				specs.add(buildFutureContractSpecification(results));
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		return specs;
	}

	public static long saveFutureContractSpecification(FutureContractSpecification fcs) {
		long fcsId = 0;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSaveFutureContractSpecification = (fcs.getId() == 0)
						? TradistaDBUtil.buildInsertPreparedStatement(con, FUTURE_CONTRACT_SPECIFICATION_TABLE,
								REFERENCE_RATE_INDEX_ID_FIELD, REFERENCE_RATE_INDEX_TENOR_FIELD,
								DAY_COUNT_CONVENTION_ID_FIELD, NOTIONAL_FIELD, CURRENCY_ID_FIELD, NAME_FIELD,
								EXCHANGE_ID_FIELD, MATURITY_DATES_DATE_RULE_ID_FIELD)
						: TradistaDBUtil.buildUpdatePreparedStatement(con, ID_FIELD,
								FUTURE_CONTRACT_SPECIFICATION_TABLE, REFERENCE_RATE_INDEX_ID_FIELD,
								REFERENCE_RATE_INDEX_TENOR_FIELD, DAY_COUNT_CONVENTION_ID_FIELD, NOTIONAL_FIELD,
								CURRENCY_ID_FIELD, NAME_FIELD, EXCHANGE_ID_FIELD, MATURITY_DATES_DATE_RULE_ID_FIELD)) {
			if (fcs.getId() != 0) {
				stmtSaveFutureContractSpecification.setLong(9, fcs.getId());
			}
			stmtSaveFutureContractSpecification.setLong(1, fcs.getReferenceRateIndex().getId());
			stmtSaveFutureContractSpecification.setString(2, fcs.getReferenceRateIndexTenor().name());
			stmtSaveFutureContractSpecification.setLong(3, fcs.getDayCountConvention().getId());
			stmtSaveFutureContractSpecification.setBigDecimal(4, fcs.getNotional());
			stmtSaveFutureContractSpecification.setLong(5, fcs.getCurrency().getId());
			stmtSaveFutureContractSpecification.setString(6, fcs.getName());
			stmtSaveFutureContractSpecification.setLong(7, fcs.getExchange().getId());
			stmtSaveFutureContractSpecification.setLong(8, fcs.getMaturityDatesDateRule().getId());
			stmtSaveFutureContractSpecification.executeUpdate();

			if (fcs.getId() == 0) {
				try (ResultSet generatedKeys = stmtSaveFutureContractSpecification.getGeneratedKeys()) {
					if (generatedKeys.next()) {
						fcsId = generatedKeys.getLong(1);
					} else {
						throw new SQLException(
								"Creating future contract specification failed, no generated key obtained.");
					}
				}
			} else {
				fcsId = fcs.getId();
			}
		} catch (SQLException sqle) {
			throw new TradistaTechnicalException(sqle);
		}
		fcs.setId(fcsId);
		return fcsId;
	}

	private static FutureContractSpecification buildFutureContractSpecification(ResultSet results) throws SQLException {
		FutureContractSpecification spec = new FutureContractSpecification(results.getString(NAME_FIELD.getName()));
		spec.setCurrency(CurrencySQL.getCurrencyById(results.getLong(CURRENCY_ID_FIELD.getName())));
		spec.setId(results.getLong(ID_FIELD.getName()));
		spec.setNotional(results.getBigDecimal(NOTIONAL_FIELD.getName()));
		spec.setReferenceRateIndex(IndexSQL.getIndexById(results.getLong(REFERENCE_RATE_INDEX_ID_FIELD.getName())));
		spec.setReferenceRateIndexTenor(Tenor.valueOf(results.getString(REFERENCE_RATE_INDEX_TENOR_FIELD.getName())));
		spec.setDayCountConvention(DayCountConventionSQL
				.getDayCountConventionById(results.getLong(DAY_COUNT_CONVENTION_ID_FIELD.getName())));
		spec.setExchange(ExchangeSQL.getExchangeById(results.getLong(EXCHANGE_ID_FIELD.getName())));
		spec.setMaturityDatesDateRule(
				DateRuleSQL.getDateRuleById(results.getLong(MATURITY_DATES_DATE_RULE_ID_FIELD.getName())));
		return spec;
	}

}