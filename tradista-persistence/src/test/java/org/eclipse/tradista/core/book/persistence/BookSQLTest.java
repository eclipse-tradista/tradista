package org.eclipse.tradista.core.book.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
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

class BookSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "BOOK.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testBookCRUDAndQueries() {
		LegalEntity po = new LegalEntity("PO_BOOK");
		po.setLongName("Processing Org Book");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);

		Book book = new Book("FX_BOOK", po);
		book.setDescription("FX trading book");
		long bookId = BookSQL.saveBook(book);
		assertTrue(bookId > 0);
		assertTrue(BookSQL.bookExists("FX_BOOK", poId));
		assertFalse(BookSQL.bookExists("UNKNOWN", poId));

		Book byId = BookSQL.getBookById(bookId);
		assertNotNull(byId);
		assertEquals("FX_BOOK", byId.getName());
		assertEquals("FX trading book", byId.getDescription());

		Book byName = BookSQL.getBookByName("FX_BOOK");
		assertNotNull(byName);
		assertEquals(bookId, byName.getId());

		Book byNameAndPo = BookSQL.getBookByNameAndPoId("FX_BOOK", poId);
		assertNotNull(byNameAndPo);
		assertEquals(bookId, byNameAndPo.getId());

		book.setDescription("Updated FX book");
		BookSQL.saveBook(book);
		assertEquals("Updated FX book", BookSQL.getBookById(bookId).getDescription());

		Set<Book> all = BookSQL.getAllBooks();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<Book> byPo = BookSQL.getBooksByPoId(poId);
		assertNotNull(byPo);
		assertEquals(1, byPo.size());
	}

}