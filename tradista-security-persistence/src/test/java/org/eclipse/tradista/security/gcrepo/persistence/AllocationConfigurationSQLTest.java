package org.eclipse.tradista.security.gcrepo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.security.repo.model.AllocationConfiguration;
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

class AllocationConfigurationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "BOOK.sql",
			"ALLOCATION_CONFIGURATION.sql", "ALLOCATION_CONFIGURATION_BOOK.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testAllocationConfigurationCRUD() {
		LegalEntity po = new LegalEntity("PO_AC");
		po.setLongName("Processing Org AC");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		Book book1 = new Book("BOOK_AC_1", po);
		BookSQL.saveBook(book1);
		Book book2 = new Book("BOOK_AC_2", po);
		BookSQL.saveBook(book2);

		AllocationConfiguration config = new AllocationConfiguration("ALLOC_CFG_1", po);
		config.setConsiderBasel3LiquidityRatios(true);
		config.setExcludeBondsPayingCoupons(false);
		config.setBooks(Set.of(book1));

		long id = AllocationConfigurationSQL.saveAllocationConfiguration(config);
		assertTrue(id > 0);

		AllocationConfiguration loaded = AllocationConfigurationSQL.getAllocationConfigurationById(id);
		assertNotNull(loaded);
		assertEquals("ALLOC_CFG_1", loaded.getName());
		assertTrue(loaded.isConsiderBasel3LiquidityRatios());
		assertEquals(1, loaded.getBooks().size());

		loaded.setExcludeBondsPayingCoupons(true);
		loaded.setBooks(Set.of(book1, book2));
		AllocationConfigurationSQL.saveAllocationConfiguration(loaded);

		AllocationConfiguration byName = AllocationConfigurationSQL
				.getAllocationConfigurationByNameAndPoId("ALLOC_CFG_1", po.getId());
		assertNotNull(byName);
		assertTrue(byName.isExcludeBondsPayingCoupons());
		assertEquals(2, byName.getBooks().size());

		Set<AllocationConfiguration> all = AllocationConfigurationSQL.getAllAllocationConfigurations();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<AllocationConfiguration> byPo = AllocationConfigurationSQL.getAllocationConfigurationsByPoId(po.getId());
		assertNotNull(byPo);
		assertEquals(1, byPo.size());
	}

}