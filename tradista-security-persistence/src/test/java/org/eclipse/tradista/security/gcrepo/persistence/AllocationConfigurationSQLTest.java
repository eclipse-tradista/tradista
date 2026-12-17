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
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.security.repo.model.AllocationConfiguration;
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

class AllocationConfigurationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "BOOK.sql",
			"ALLOCATION_CONFIGURATION.sql", "ALLOCATION_CONFIGURATION_BOOK.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;
	private Book book1;
	private Book book2;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM ALLOCATION_CONFIGURATION_BOOK",
				"DELETE FROM ALLOCATION_CONFIGURATION", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_AC");
		po.setLongName("Processing Org AC");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		book1 = new Book("BOOK_AC_1", po);
		BookSQL.saveBook(book1);
		book2 = new Book("BOOK_AC_2", po);
		BookSQL.saveBook(book2);
	}

	private AllocationConfiguration createSampleConfig(String name) {
		AllocationConfiguration config = new AllocationConfiguration(name, po);
		config.setConsiderBasel3LiquidityRatios(true);
		config.setExcludeBondsPayingCoupons(false);
		config.setBooks(Set.of(book1));
		return config;
	}

	@Test
	void testSaveAndGetById() {
		long id = AllocationConfigurationSQL.saveAllocationConfiguration(createSampleConfig("ALLOC_CFG_1"));
		assertTrue(id > 0);

		AllocationConfiguration loaded = AllocationConfigurationSQL.getAllocationConfigurationById(id);
		assertNotNull(loaded);
		assertEquals("ALLOC_CFG_1", loaded.getName());
		assertTrue(loaded.isConsiderBasel3LiquidityRatios());
		assertEquals(1, loaded.getBooks().size());
	}

	@Test
	void testUpdateAndGetByNameAndPoId() {
		long id = AllocationConfigurationSQL.saveAllocationConfiguration(createSampleConfig("ALLOC_CFG_UPD"));

		AllocationConfiguration loaded = AllocationConfigurationSQL.getAllocationConfigurationById(id);
		loaded.setExcludeBondsPayingCoupons(true);
		loaded.setBooks(Set.of(book1, book2));
		AllocationConfigurationSQL.saveAllocationConfiguration(loaded);

		AllocationConfiguration byName = AllocationConfigurationSQL
				.getAllocationConfigurationByNameAndPoId("ALLOC_CFG_UPD", po.getId());
		assertNotNull(byName);
		assertTrue(byName.isExcludeBondsPayingCoupons());
		assertEquals(2, byName.getBooks().size());
	}

	@Test
	void testGetAllAndByPoId() {
		AllocationConfigurationSQL.saveAllocationConfiguration(createSampleConfig("ALLOC_CFG_ALL"));

		Set<AllocationConfiguration> all = AllocationConfigurationSQL.getAllAllocationConfigurations();
		assertNotNull(all);
		assertEquals(1, all.size());

		Set<AllocationConfiguration> byPo = AllocationConfigurationSQL.getAllocationConfigurationsByPoId(po.getId());
		assertNotNull(byPo);
		assertEquals(1, byPo.size());
	}

}