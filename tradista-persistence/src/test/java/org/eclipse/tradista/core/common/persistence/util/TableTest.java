package org.eclipse.tradista.core.common.persistence.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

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

class TableTest {

	@Test
	void testAddFieldRegistersFieldsAndPreventsDuplicates() {
		Table repo = new Table("REPO_TRADE");
		Field id = repo.addField("REPO_TRADE_ID");
		Field endDate = repo.addField("END_DATE", "REPO_END_DATE");

		assertEquals(2, repo.getFields().length);
		assertSame(id, repo.field("REPO_TRADE_ID"));
		assertSame(endDate, repo.field(endDate));

		assertThrows(IllegalArgumentException.class, () -> new Table(" "));
		assertThrows(IllegalArgumentException.class, () -> repo.addField(" "));
		assertThrows(IllegalArgumentException.class, () -> repo.addField("MARGIN_RATE", " "));
		assertThrows(IllegalArgumentException.class, () -> repo.addField("REPO_TRADE_ID"));
	}

	@Test
	void testAsClonesFieldsPreservesAliasesAndSealsTable() {
		Table base = new Table("REPO_TRADE");
		Field id = base.addField("ID");
		Field endDate = base.addField("END_DATE", "REPO_END_DATE");

		Table aliased = base.as("UND_REPO");

		assertEquals("REPO_TRADE", aliased.getName());
		assertEquals("UND_REPO", aliased.getAlias());
		assertEquals("UND_REPO", aliased.getReference());
		assertEquals("REPO_TRADE UND_REPO", aliased.getDeclaration());
		assertNotEquals(base, aliased);
		assertThrows(IllegalStateException.class, () -> aliased.addField("EXTRA"));

		// Base table fields remain bound to base table
		assertSame(base, id.getTable());
		assertSame(base, endDate.getTable());

		Field clonedId = aliased.field(id);
		assertNotSame(id, clonedId);
		assertSame(aliased, clonedId.getTable());
		assertEquals("ID", clonedId.getName());
		assertNull(clonedId.getAlias());
		assertEquals("UND_REPO.ID", clonedId.getFullName());

		Field clonedEndDate = aliased.field(endDate);
		assertNotSame(endDate, clonedEndDate);
		assertSame(aliased, clonedEndDate.getTable());
		assertEquals("END_DATE", clonedEndDate.getName());
		assertEquals("REPO_END_DATE", clonedEndDate.getAlias());
		assertEquals("UND_REPO.END_DATE REPO_END_DATE", clonedEndDate.toString());
	}

	@Test
	void testAsWithColumnAliasPrefix() {
		Table trade = new Table("TRADE");
		Field id = trade.addField("ID");
		trade.addField("BOOK_ID", "BOOK_ID");
		Field endDate = trade.addField("END_DATE", "REPO_END_DATE");

		Table undTrade = trade.as("UND_TRADE", "UND_");

		Field undId = undTrade.field(id);
		assertEquals("UND_ID", undId.getAlias());
		assertEquals("UND_ID", undId.getNameOrAlias());
		assertEquals("UND_TRADE.ID UND_ID", undId.toString());
		assertEquals("UND_TRADE.ID", undId.getRepresentation());

		Field undBookId = undTrade.field("BOOK_ID");
		assertEquals("UND_BOOK_ID", undBookId.getAlias());
		assertEquals("UND_TRADE.BOOK_ID UND_BOOK_ID", undBookId.toString());

		Field undEndDate = undTrade.field(endDate);
		assertEquals("UND_REPO_END_DATE", undEndDate.getAlias());
	}

	@Test
	void testFieldLookupValidation() {
		Table trade = new Table("TRADE");
		trade.addField("ID");
		Table undTrade = trade.as("UND_TRADE");

		Table book = new Table("BOOK");
		Field bookName = book.addField("NAME");

		assertThrows(IllegalArgumentException.class, () -> trade.as(" "));
		assertThrows(IllegalArgumentException.class, () -> trade.as("UND_TRADE", " "));
		assertThrows(IllegalArgumentException.class, () -> trade.as(" ", "UND_"));
		assertThrows(IllegalArgumentException.class, () -> undTrade.field((Field) null));
		assertThrows(IllegalArgumentException.class, () -> undTrade.field(" "));
		assertThrows(IllegalArgumentException.class, () -> undTrade.field("UNKNOWN_COL"));
		assertThrows(IllegalArgumentException.class, () -> undTrade.field(bookName));
	}

	@SuppressWarnings("deprecation")
	@Test
	void testDeprecatedConstructorCompatibility() {
		Field id = new Field("ID");
		Table legacy = new Table("BOOK", new Field[] { id });

		assertSame(legacy, id.getTable());
		assertSame(id, legacy.field("ID"));
		assertThrows(IllegalStateException.class, () -> legacy.addField("NAME"));
	}

}