package org.eclipse.tradista.security.common.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;

import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.persistence.util.TradistaDBUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.exchange.persistence.ExchangeSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.persistence.ProductSQL;
import org.eclipse.tradista.security.bond.model.Bond;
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

class SecuritySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Exchange exchange;
	private Currency eur;
	private LegalEntity issuer;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM SECURITY", "DELETE FROM PRODUCT",
				"DELETE FROM LEGAL_ENTITY", "DELETE FROM EXCHANGE", "DELETE FROM CURRENCY", "DELETE FROM WEEK_END",
				"DELETE FROM HOLIDAY", "DELETE FROM CALENDAR");
		Calendar cal = new Calendar("SEC_CAL");
		cal.setName("Security Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		exchange = new Exchange("XPAR");
		exchange.setName("Euronext Paris");
		exchange.setCalendar(cal);
		ExchangeSQL.saveExchange(exchange);

		issuer = new LegalEntity("ISSUER1");
		issuer.setLongName("Issuer One");
		issuer.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(issuer);
	}

	private long insertSecurity(Bond sec) throws Exception {
		long productId;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtProduct = TradistaDBUtil.buildInsertPreparedStatement(con,
						ProductSQL.PRODUCT_TABLE, ProductSQL.PRODUCT_FIELDS_FOR_INSERT);
				PreparedStatement stmtInsertSec = SecuritySQL.getInsertStatement(con)) {
			Instant now = Instant.now();
			stmtProduct.setTimestamp(1, Timestamp.from(now));
			stmtProduct.setTimestamp(2, Timestamp.from(now));
			stmtProduct.setLong(3, exchange.getId());
			stmtProduct.executeUpdate();
			try (ResultSet keys = stmtProduct.getGeneratedKeys()) {
				assertTrue(keys.next());
				productId = keys.getLong(1);
			}
			SecuritySQL.setPreparedStatementSecurityFields(sec, stmtInsertSec, productId);
			stmtInsertSec.executeUpdate();
		}
		return productId;
	}

	@Test
	void testInsertAndSetSecurityCommonFields() throws Exception {
		Bond sec = Bond.builder(exchange, "FR0000000001").build();
		sec.setIssuer(issuer);
		sec.setCurrency(eur);
		sec.setIssueDate(LocalDate.of(2025, 1, 15));
		sec.setIssuePrice(new BigDecimal("100.00"));

		long productId = insertSecurity(sec);

		Bond loaded = Bond.builder(exchange, "FR0000000001").id(productId).build();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSelect = con.prepareStatement("SELECT * FROM SECURITY WHERE PRODUCT_ID = ?")) {
			stmtSelect.setLong(1, productId);
			try (ResultSet rs = stmtSelect.executeQuery()) {
				assertTrue(rs.next());
				SecuritySQL.setSecurityCommonFields(loaded, rs);
			}
		}
		assertNotNull(loaded.getIssuer());
		assertEquals("ISSUER1", loaded.getIssuer().getShortName());
		assertEquals(LocalDate.of(2025, 1, 15), loaded.getIssueDate());
		assertEquals(0, new BigDecimal("100.00").compareTo(loaded.getIssuePrice()));
		assertEquals("EUR", loaded.getCurrency().getIsoCode());
	}

	@Test
	void testUpdateSecurityFields() throws Exception {
		Bond sec = Bond.builder(exchange, "FR0000000002").build();
		sec.setIssuer(issuer);
		sec.setCurrency(eur);
		sec.setIssueDate(LocalDate.of(2025, 1, 15));
		sec.setIssuePrice(new BigDecimal("100.00"));

		long productId = insertSecurity(sec);

		sec.setIssuePrice(new BigDecimal("101.50"));
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtUpdateSec = SecuritySQL.getUpdateStatement(con)) {
			SecuritySQL.setPreparedStatementSecurityFields(sec, stmtUpdateSec, productId);
			stmtUpdateSec.executeUpdate();
		}

		Bond reloaded = Bond.builder(exchange, "FR0000000002").id(productId).build();
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtSelect = con.prepareStatement("SELECT * FROM SECURITY WHERE PRODUCT_ID = ?")) {
			stmtSelect.setLong(1, productId);
			try (ResultSet rs = stmtSelect.executeQuery()) {
				assertTrue(rs.next());
				SecuritySQL.setSecurityCommonFields(reloaded, rs);
			}
		}
		assertEquals(0, new BigDecimal("101.50").compareTo(reloaded.getIssuePrice()));
	}

}