package org.eclipse.tradista.core.transfer.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.error.model.Error.Status;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.transfer.model.CashTransfer;
import org.eclipse.tradista.core.transfer.model.FixingError;
import org.eclipse.tradista.core.transfer.model.Transfer;
import org.eclipse.tradista.core.transfer.model.TransferPurpose;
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

class FixingErrorSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("ERROR.sql", "LEGAL_ENTITY.sql", "CALENDAR.sql", "CURRENCY.sql", "BOOK.sql", "EXCHANGE.sql",
					"PRODUCT.sql", "WORKFLOW.sql", "STATUS.sql", "TRADE.sql", "TRANSFER.sql", "FIXING_ERROR.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FIXING_ERROR", "DELETE FROM ERROR",
				"DELETE FROM TRANSFER", "DELETE FROM BOOK", "DELETE FROM CURRENCY", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSaveAndGetFixingErrors() throws Exception {
		CashTransfer cashTransfer = createAndInsertCashTransfer();
		FixingError err = createFixingError(cashTransfer);

		assertTrue(FixingErrorSQL.saveFixingErrors(List.of(err)));
		assertTrue(err.getId() > 0);

		try (MockedStatic<TransferSQL> mockedTransferSql = mockStatic(TransferSQL.class)) {
			mockedTransferSql.when(() -> TransferSQL.getTransferById(cashTransfer.getId())).thenReturn(cashTransfer);

			List<FixingError> list = FixingErrorSQL.getFixingErrors(cashTransfer.getId(), Status.UNSOLVED, null, null,
					null, null);
			assertNotNull(list);
			assertEquals(1, list.size());
		}
	}

	@Test
	void testSolveFixingError() throws Exception {
		CashTransfer cashTransfer = createAndInsertCashTransfer();
		FixingError err = createFixingError(cashTransfer);
		FixingErrorSQL.saveFixingErrors(List.of(err));

		FixingErrorSQL.solveFixingError(Set.of(cashTransfer.getId()), LocalDate.of(2026, 7, 2));

		try (MockedStatic<TransferSQL> mockedTransferSql = mockStatic(TransferSQL.class)) {
			mockedTransferSql.when(() -> TransferSQL.getTransferById(cashTransfer.getId())).thenReturn(cashTransfer);

			List<FixingError> solved = FixingErrorSQL.getFixingErrors(cashTransfer.getId(), Status.SOLVED, null, null,
					null, null);
			assertNotNull(solved);
			assertEquals(1, solved.size());
		}
	}

	@Test
	void testDeleteFixingErrors() throws Exception {
		CashTransfer cashTransfer = createAndInsertCashTransfer();
		FixingError err = createFixingError(cashTransfer);
		FixingErrorSQL.saveFixingErrors(List.of(err));

		FixingErrorSQL.deleteErrors(Set.of(err.getId()));
		assertNull(FixingErrorSQL.getFixingErrors(cashTransfer.getId(), null, null, null, null, null));
	}

	private CashTransfer createAndInsertCashTransfer() throws Exception {
		LegalEntity po = new LegalEntity("PO_FE");
		po.setLongName("PO FixingError");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		Book book = new Book("BOOK_FE", po);
		long bookId = BookSQL.saveBook(book);
		book.setId(bookId);

		Currency ccy = new Currency("EUR");
		ccy.setName("Euro");
		long ccyId = CurrencySQL.saveCurrency(ccy);
		ccy.setId(ccyId);

		Instant now = Instant.now();
		long transferId;
		try (Connection con = TradistaDB.getConnection();
				PreparedStatement insertStmt = TransferSQL.getInsertStatement(con)) {
			insertStmt.setString(1, Transfer.Type.CASH.name());
			insertStmt.setString(2, Transfer.Status.UNKNOWN.name());
			insertStmt.setString(3, Transfer.Direction.PAY.name());
			insertStmt.setNull(4, Types.DECIMAL);
			insertStmt.setString(5, TransferPurpose.FIXED_LEG_INTEREST_PAYMENT.name());
			insertStmt.setNull(6, Types.BIGINT);
			insertStmt.setLong(7, bookId);
			insertStmt.setTimestamp(8, Timestamp.from(now));
			insertStmt.setTimestamp(9, Timestamp.from(now));
			insertStmt.setNull(10, Types.TIMESTAMP);
			insertStmt.setDate(11, Date.valueOf(LocalDate.of(2026, 7, 1)));
			insertStmt.setLong(12, ccyId);
			insertStmt.setNull(13, Types.BIGINT);
			insertStmt.executeUpdate();
			try (ResultSet keys = insertStmt.getGeneratedKeys()) {
				assertTrue(keys.next());
				transferId = keys.getLong(1);
			}
		}

		return CashTransfer
				.builder(book, null, TransferPurpose.FIXED_LEG_INTEREST_PAYMENT, LocalDate.of(2026, 7, 1), ccy)
				.id(transferId).build();
	}

	private FixingError createFixingError(CashTransfer cashTransfer) {
		FixingError err = new FixingError();
		err.setCashTransfer(cashTransfer);
		err.setErrorDate(LocalDateTime.now());
		err.setErrorMessage("Missing fixing");
		err.setStatus(Status.UNSOLVED);
		return err;
	}

}