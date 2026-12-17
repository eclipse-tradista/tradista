package org.eclipse.tradista.security.gcrepo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.persistence.CalendarSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.security.gcrepo.model.GCBasket;
import org.eclipse.tradista.security.gcrepo.model.GCRepoTrade;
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

class GCRepoTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "LEGAL_ENTITY.sql", "PRODUCT.sql", "SECURITY.sql", "INDEX.sql", "BOND.sql",
			"EQUITY.sql", "GCBASKET.sql", "GCBASKET_SECURITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"TRADE.sql", "REPO_TRADE.sql", "PARTIAL_TERMINATION.sql", "GCREPO_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testGCRepoTradeCRUD() {
		Calendar cal = new Calendar("GCR_CAL");
		cal.setName("GCR Calendar");
		CalendarSQL.saveCalendar(cal);

		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setCalendar(cal);
		CurrencySQL.saveCurrency(eur);

		LegalEntity po = new LegalEntity("PO_GCR");
		po.setLongName("PO GCR");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		LegalEntity cpty = new LegalEntity("CPTY_GCR");
		cpty.setLongName("Cpty GCR");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		LegalEntitySQL.saveLegalEntity(cpty);

		Book book = new Book("BOOK_GCR", po);
		BookSQL.saveBook(book);

		GCBasket basket = new GCBasket();
		basket.setName("GCR_BASKET");
		GCBasketSQL.saveGCBasket(basket);

		GCRepoTrade trade = GCRepoTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 2, 1))
				.settlementDate(LocalDate.of(2026, 2, 3)).amount(new BigDecimal("500000")).currency(eur)
				.counterparty(cpty).book(book).repoRate(new BigDecimal("3.10")).marginRate(new BigDecimal("101.00"))
				.endDate(LocalDate.of(2026, 5, 3)).rightOfSubstitution(true).rightOfReuse(false)
				.crossCurrencyCollateral(false).terminableOnDemand(false).noticePeriod((short) 0).gcBasket(basket)
				.build();

		long tradeId = GCRepoTradeSQL.saveGCRepoTrade(trade);
		assertTrue(tradeId > 0);

		GCRepoTrade loaded = GCRepoTradeSQL.getTradeById(tradeId);
		assertNotNull(loaded);
		assertEquals("GCR_BASKET", loaded.getGcBasket().getName());
		assertEquals(0, new BigDecimal("3.10").compareTo(loaded.getRepoRate()));

		loaded.setRepoRate(new BigDecimal("3.25"));
		GCRepoTradeSQL.saveGCRepoTrade(loaded);

		GCRepoTrade updated = GCRepoTradeSQL.getTradeById(tradeId);
		assertEquals(0, new BigDecimal("3.25").compareTo(updated.getRepoRate()));
	}

}