package org.eclipse.tradista.fx.fxoption.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;

import java.math.BigDecimal;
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
import org.eclipse.tradista.core.trade.model.OptionTrade;
import org.eclipse.tradista.core.trade.model.VanillaOptionTrade;
import org.eclipse.tradista.fx.fx.model.FXTrade;
import org.eclipse.tradista.fx.fx.service.FXTradeBusinessDelegate;
import org.eclipse.tradista.fx.fxoption.model.FXOptionTrade;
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

class FXOptionTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "WEEK_END.sql", "HOLIDAY.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "PRODUCT.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"TRADE.sql", "FXSPOT_TRADE.sql", "VANILLA_OPTION_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				MockedConstruction<FXTradeBusinessDelegate> mockedDelegate = mockConstruction(
						FXTradeBusinessDelegate.class);
				return () -> {
					mockedDelegate.close();
					mocked.close();
				};
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM VANILLA_OPTION_TRADE",
				"DELETE FROM FXSPOT_TRADE", "DELETE FROM TRADE", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY",
				"DELETE FROM CURRENCY");
	}

	private FXOptionTrade createSampleTrade() {
		Currency eur = new Currency("EUR");
		eur.setName("Euro");
		eur.setId(CurrencySQL.saveCurrency(eur));

		Currency usd = new Currency("USD");
		usd.setName("US Dollar");
		usd.setId(CurrencySQL.saveCurrency(usd));

		LegalEntity po = new LegalEntity("PO_FXOPT");
		po.setLongName("FXOpt PO");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		LegalEntity cpty = new LegalEntity("CPTY_FXOPT");
		cpty.setLongName("FXOpt Cpty");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		cpty.setId(LegalEntitySQL.saveLegalEntity(cpty));

		Book book = new Book("BOOK_FXOPT", po);
		book.setId(BookSQL.saveBook(book));

		FXTrade underlying = FXTrade.builder().buySell(true).currencyOne(eur).amountOne(new BigDecimal("100000"))
				.currency(usd).amount(new BigDecimal("110000")).counterparty(cpty).book(book).build();

		return FXOptionTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 5, 3)).maturityDate(LocalDate.of(2026, 11, 1))
				.style(VanillaOptionTrade.Style.EUROPEAN).type(OptionTrade.Type.CALL).strike(new BigDecimal("1.10"))
				.settlementType(OptionTrade.SettlementType.PHYSICAL).settlementDateOffset(2)
				.amount(new BigDecimal("2500")).currency(usd).counterparty(cpty).book(book).underlying(underlying)
				.build();
	}

	@Test
	void testSaveAndGetFXOptionTradeById() {
		long id = FXOptionTradeSQL.saveFXOptionTrade(createSampleTrade());
		assertTrue(id > 0);

		FXOptionTrade loaded = FXOptionTradeSQL.getTradeById(id);
		assertNotNull(loaded);
		assertEquals(VanillaOptionTrade.Style.EUROPEAN, loaded.getStyle());
		assertEquals(OptionTrade.Type.CALL, loaded.getType());
		assertEquals(0, new BigDecimal("1.10").compareTo(loaded.getStrike()));
		assertNotNull(loaded.getUnderlying());
		assertEquals("EUR", loaded.getUnderlying().getCurrencyOne().getIsoCode());
	}

	@Test
	void testUpdateFXOptionTrade() {
		long id = FXOptionTradeSQL.saveFXOptionTrade(createSampleTrade());
		FXOptionTrade loaded = FXOptionTradeSQL.getTradeById(id);
		loaded.setStrike(new BigDecimal("1.15"));
		FXOptionTradeSQL.saveFXOptionTrade(loaded);

		assertEquals(0, new BigDecimal("1.15").compareTo(FXOptionTradeSQL.getTradeById(id).getStrike()));
	}

	@Test
	void testGetFXOptionTradeByIdNotFound() {
		assertNull(FXOptionTradeSQL.getTradeById(-1L));
	}

}