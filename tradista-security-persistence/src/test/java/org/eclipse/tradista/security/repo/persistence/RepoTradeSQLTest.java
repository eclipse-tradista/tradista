package org.eclipse.tradista.security.repo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.Map;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.core.trade.persistence.TradeSQL;
import org.eclipse.tradista.security.gcrepo.model.GCRepoTrade;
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

class RepoTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "INDEX.sql", "BOOK.sql", "WORKFLOW.sql",
			"STATUS.sql", "TRADE.sql", "REPO_TRADE.sql", "PARTIAL_TERMINATION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Currency eur;
	private LegalEntity cpty;
	private Book book;
	private Index index;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PARTIAL_TERMINATION",
				"DELETE FROM REPO_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM INDEX",
				"DELETE FROM LEGAL_ENTITY", "DELETE FROM CURRENCY", "DELETE FROM WEEK_END", "DELETE FROM HOLIDAY",
				"DELETE FROM CALENDAR");
		Calendar cal = new Calendar("RT_CAL");
		cal.setName("RT Calendar");
		CalendarSQL.saveCalendar(cal);

		eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		LegalEntity po = new LegalEntity("PO_RT");
		po.setLongName("PO RT");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		cpty = new LegalEntity("CPTY_RT");
		cpty.setLongName("Cpty RT");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		book = new Book("BOOK_RT", po);
		BookSQL.saveBook(book);

		index = new Index("ESTR");
		index.setDescription("ESTR");
		IndexSQL.saveIndex(index);
	}

	private long insertRepoTrade(GCRepoTrade trade) throws Exception {
		long tradeId;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement stmtTrade = TradeSQL.getInsertStatement(con);
				PreparedStatement stmtRepo = RepoTradeSQL.getInsertStatement(con)) {
			TradeSQL.setPreparedStatementCommonFields(trade, stmtTrade);
			stmtTrade.executeUpdate();
			try (ResultSet keys = stmtTrade.getGeneratedKeys()) {
				assertTrue(keys.next());
				tradeId = keys.getLong(1);
			}
			trade.setId(tradeId);
			RepoTradeSQL.setPreparedStatementCommonFields(trade, stmtRepo);
			stmtRepo.executeUpdate();
		}
		return tradeId;
	}

	@Test
	void testSaveAndGetPartialTerminations() throws Exception {
		GCRepoTrade trade = GCRepoTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 1, 5))
				.settlementDate(LocalDate.of(2026, 1, 7)).amount(new BigDecimal("1000000")).currency(eur)
				.counterparty(cpty).book(book).repoRate(new BigDecimal("3.00")).marginRate(new BigDecimal("102.00"))
				.index(index).indexTenor(Tenor.ONE_MONTH).indexOffset(new BigDecimal("0.10"))
				.endDate(LocalDate.of(2026, 4, 7)).rightOfSubstitution(true).rightOfReuse(false)
				.crossCurrencyCollateral(false).terminableOnDemand(false).noticePeriod((short) 0).build();

		long tradeId = insertRepoTrade(trade);
		trade.addParTialTermination(LocalDate.of(2026, 2, 1), new BigDecimal("250000"));
		try (Connection con = TradistaDB.getConnection()) {
			RepoTradeSQL.savePartialTermination(con, trade);
		}

		Map<LocalDate, BigDecimal> pts = RepoTradeSQL.getPartialTerminations(tradeId);
		assertNotNull(pts);
		assertEquals(1, pts.size());
		assertEquals(0, new BigDecimal("250000").compareTo(pts.get(LocalDate.of(2026, 2, 1))));
	}

	@Test
	void testGetPartialTerminationsEmpty() {
		assertNull(RepoTradeSQL.getPartialTerminations(999999L));
	}

}