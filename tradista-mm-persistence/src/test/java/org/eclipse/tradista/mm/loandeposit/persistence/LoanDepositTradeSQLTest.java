package org.eclipse.tradista.mm.loandeposit.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
import org.eclipse.tradista.core.daycountconvention.persistence.DayCountConventionSQL;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.index.persistence.IndexSQL;
import org.eclipse.tradista.core.interestpayment.model.InterestPayment;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.mm.loandeposit.model.DepositTrade;
import org.eclipse.tradista.mm.loandeposit.model.LoanDepositTrade;
import org.eclipse.tradista.mm.loandeposit.model.LoanDepositTrade.InterestType;
import org.eclipse.tradista.mm.loandeposit.model.LoanTrade;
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

class LoanDepositTradeSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("CALENDAR.sql", "WEEK_END.sql", "HOLIDAY.sql",
			"CURRENCY.sql", "EXCHANGE.sql", "PRODUCT.sql", "LEGAL_ENTITY.sql", "BOOK.sql", "WORKFLOW.sql", "STATUS.sql",
			"TRADE.sql", "DAY_COUNT_CONVENTION.sql", "INDEX.sql", "LOAN_DEPOSIT_TRADE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private Currency usd;
	private LegalEntity cpty;
	private Book book;
	private DayCountConvention dcc;

	@BeforeEach
	void setUpReferenceData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM LOAN_DEPOSIT_TRADE",
				"DELETE FROM TRADE", "DELETE FROM DAY_COUNT_CONVENTION", "DELETE FROM INDEX", "DELETE FROM BOOK",
				"DELETE FROM LEGAL_ENTITY", "DELETE FROM CURRENCY");

		usd = new Currency("USD");
		usd.setName("US Dollar");
		usd.setId(CurrencySQL.saveCurrency(usd));

		LegalEntity po = new LegalEntity("PO_MM");
		po.setLongName("MM PO");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		cpty = new LegalEntity("CPTY_MM");
		cpty.setLongName("MM Cpty");
		cpty.setRole(LegalEntity.Role.COUNTERPARTY);
		cpty.setId(LegalEntitySQL.saveLegalEntity(cpty));

		book = new Book("BOOK_MM", po);
		book.setId(BookSQL.saveBook(book));

		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"INSERT INTO DAY_COUNT_CONVENTION(NAME) VALUES ('ACT/360')");
		dcc = DayCountConventionSQL.getAllDayCountConventions().iterator().next();
	}

	@Test
	void testSaveAndGetFixedLoanTrade() {
		LoanTrade loan = LoanTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 5, 5)).endDate(LocalDate.of(2026, 11, 5))
				.amount(new BigDecimal("1000000")).currency(usd).counterparty(cpty).book(book).dayCountConvention(dcc)
				.fixedRate(new BigDecimal("0.045")).paymentFrequency(Tenor.THREE_MONTHS).maturity(Tenor.SIX_MONTHS)
				.interestType(InterestType.SIMPLE).interestPayment(InterestPayment.END_OF_PERIOD).build();

		long loanId = LoanDepositTradeSQL.saveLoanDepositTrade(loan);
		assertTrue(loanId > 0);

		LoanDepositTrade loadedLoan = LoanDepositTradeSQL.getTradeById(loanId);
		assertNotNull(loadedLoan);
		assertTrue(loadedLoan instanceof LoanTrade);
		assertEquals(0, new BigDecimal("0.045").compareTo(loadedLoan.getFixedRate()));
		assertEquals(Tenor.THREE_MONTHS, loadedLoan.getPaymentFrequency());
	}

	@Test
	void testSaveAndGetFloatingDepositTrade() {
		Index index = new Index("SOFR");
		index.setDescription("Secured Overnight Financing Rate");
		index.setId(IndexSQL.saveIndex(index));

		DepositTrade deposit = DepositTrade.builder().buySell(false).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 5, 5)).endDate(LocalDate.of(2026, 11, 5))
				.amount(new BigDecimal("500000")).currency(usd).counterparty(cpty).book(book).dayCountConvention(dcc)
				.floatingRateIndex(index).floatingRateIndexTenor(Tenor.THREE_MONTHS).fixingPeriod(Tenor.THREE_MONTHS)
				.spread(new BigDecimal("0.0025")).paymentFrequency(Tenor.THREE_MONTHS).interestType(InterestType.SIMPLE)
				.interestPayment(InterestPayment.END_OF_PERIOD).interestFixing(InterestPayment.BEGINNING_OF_PERIOD)
				.build();

		long depositId = LoanDepositTradeSQL.saveLoanDepositTrade(deposit);
		assertTrue(depositId > 0);

		LoanDepositTrade loadedDeposit = LoanDepositTradeSQL.getTradeById(depositId);
		assertNotNull(loadedDeposit);
		assertTrue(loadedDeposit instanceof DepositTrade);
		assertEquals("SOFR", loadedDeposit.getFloatingRateIndex().getName());
		assertEquals(0, new BigDecimal("0.0025").compareTo(loadedDeposit.getSpread()));
	}

	@Test
	void testUpdateLoanTrade() {
		LoanTrade loan = LoanTrade.builder().buySell(true).tradeDate(LocalDate.of(2026, 5, 1))
				.settlementDate(LocalDate.of(2026, 5, 5)).endDate(LocalDate.of(2026, 11, 5))
				.amount(new BigDecimal("1000000")).currency(usd).counterparty(cpty).book(book).dayCountConvention(dcc)
				.fixedRate(new BigDecimal("0.045")).paymentFrequency(Tenor.THREE_MONTHS).maturity(Tenor.SIX_MONTHS)
				.interestType(InterestType.SIMPLE).interestPayment(InterestPayment.END_OF_PERIOD).build();

		long loanId = LoanDepositTradeSQL.saveLoanDepositTrade(loan);
		LoanDepositTrade loadedLoan = LoanDepositTradeSQL.getTradeById(loanId);
		loadedLoan.setFixedRate(new BigDecimal("0.05"));
		LoanDepositTradeSQL.saveLoanDepositTrade(loadedLoan);
		assertEquals(0, new BigDecimal("0.05").compareTo(LoanDepositTradeSQL.getTradeById(loanId).getFixedRate()));
	}

	@Test
	void testGetTradeByIdNotFound() {
		assertNull(LoanDepositTradeSQL.getTradeById(-1L));
	}

}