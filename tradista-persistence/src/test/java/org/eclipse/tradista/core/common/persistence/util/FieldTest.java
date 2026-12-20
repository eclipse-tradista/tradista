package org.eclipse.tradista.core.common.persistence.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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

class FieldTest {

	@Test
	void testFieldCreatedByTableIsBoundAndImmutable() {
		Table book = new Table("BOOK");
		Field id = book.addField("ID");
		Field endDate = book.addField("END_DATE", "BOOK_END_DATE");

		assertSame(book, id.getTable());
		assertEquals("ID", id.getName());
		assertNull(id.getAlias());
		assertEquals("ID", id.getNameOrAlias());
		assertEquals("BOOK.ID", id.getFullName());
		assertEquals("BOOK.ID", id.getRepresentation());
		assertEquals("BOOK.ID ", id.toString());

		assertSame(book, endDate.getTable());
		assertEquals("END_DATE", endDate.getName());
		assertEquals("BOOK_END_DATE", endDate.getAlias());
		assertEquals("BOOK_END_DATE", endDate.getNameOrAlias());
		assertEquals("BOOK.END_DATE BOOK_END_DATE", endDate.toString());
	}

	@Test
	void testPackagePrivateConstructorValidationAndEquality() {
		Table t1 = new Table("TRADE");
		Table t2 = t1.as("UND_TRADE");

		assertThrows(IllegalArgumentException.class, () -> new Field(null, "ID", null));
		assertThrows(IllegalArgumentException.class, () -> new Field(t1, " ", null));

		Field f1 = new Field(t1, "ID", null);
		Field f1Same = new Field(t1, "ID", "ALIAS_IGNORED_IN_EQUALS");
		Field f2 = new Field(t2, "ID", null);

		assertEquals(f1, f1Same);
		assertEquals(f1.hashCode(), f1Same.hashCode());
		assertNotEquals(f1, f2);
	}

	@SuppressWarnings("deprecation")
	@Test
	void testDeprecatedSetTableRejectsRebinding() {
		Table book = new Table("BOOK");
		Field id = book.addField("ID");
		Table other = new Table("OTHER");

		assertThrows(IllegalStateException.class, () -> id.setTable(other));
	}

}